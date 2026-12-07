#!/usr/bin/env bash
# Kata 5 verification through NGINX, with the stack running (docker compose up -d --build):
#   1. both routes are spread over >= 2 replicas of their own group, and every replica answers the same
#   2. after stopping an inventory replica, its route keeps answering and the builder route is unaffected
#   3. a brand new inventory replica starts receiving requests, without touching NGINX
# Usage: ./scripts/verify.sh        Options (env): PUBLIC_PORT, REQUESTS, TIMEOUT
set -euo pipefail
cd "$(dirname "$0")/.."

BASE="http://localhost:${PUBLIC_PORT:-8082}"
REQUESTS=${REQUESTS:-12}
TIMEOUT=${TIMEOUT:-60} # max seconds for Consul + DNS to reflect a replica change

pass() { echo "PASS  $*"; }
fail() { echo "FAIL  $*"; exit 1; }

# Prints "<replica> <body checksum>" for each request to a route ("NONE" when no replica answered)
hit() {
	local route=$1 out node
	for _ in $(seq "$REQUESTS"); do
		if [ "$route" = inventory ]; then
			out=$(curl -s -m 5 -i "$BASE/api/inventory/catalog" || true)
		else
			out=$(curl -s -m 5 -i -X POST -H 'Content-Type: application/json' --data "$BUILD" "$BASE/api/evaluate" || true)
		fi
		node=$(printf '%s' "$out" | grep -i '^x-node:' | awk '{print $2}' | tr -d '\r' || true)
		echo "${node:-NONE} $(printf '%s' "$out" | sed '1,/^\r$/d' | cksum | cut -d' ' -f1)"
	done
}

# check <route> <min replicas>: every request answered by the route's own group, same body from all of them
check() {
	local route=$1 min=$2 results nodes
	results=$(hit "$route")
	echo "$results" | awk '{print $1}' | sort | uniq -c | sed 's/^/      /'
	nodes=$(echo "$results" | awk '{print $1}' | sort -u)
	grep -q NONE <<<"$nodes" && fail "$route: some requests got no answer"
	grep -qv "^$route-" <<<"$nodes" && fail "$route: answered by a replica of another group"
	[ "$(wc -l <<<"$nodes")" -ge "$min" ] || fail "$route: expected >= $min replicas, got $(wc -l <<<"$nodes")"
	[ "$(echo "$results" | awk '{print $2}' | sort -u | wc -l)" -eq 1 ] || fail "$route: replicas gave different answers"
	pass "$route: $(wc -l <<<"$nodes") replicas, all requests answered, same result on every replica"
	SEEN=$nodes
}

# wait_until <description> <command>: retries the command until it succeeds or TIMEOUT expires
wait_until() {
	local what=$1 start=$SECONDS
	shift
	until "$@"; do
		[ $((SECONDS - start)) -lt "$TIMEOUT" ] || fail "$what not seen after ${TIMEOUT}s"
	done
	echo "      $what after $((SECONDS - start))s"
}

curl -s -m 5 -o /dev/null "$BASE/" || fail "nothing answers on $BASE: start the stack with 'docker compose up -d --build'"
BUILD=$(curl -s "$BASE/api/inventory/catalog" | tr -d '\n') # the whole catalog as the build to evaluate

echo "== 1. Distribution ($REQUESTS requests per route)"
check inventory 2
INITIAL=$SEEN
check builder 2

echo "== 2. Stopping an inventory replica"
VICTIM=$(docker compose ps -q inventory | head -1)
VICTIM_NODE="inventory-$(docker inspect -f '{{.Config.Hostname}}' "$VICTIM")"
docker stop "$VICTIM" >/dev/null
echo "      stopped $VICTIM_NODE"
victim_gone() { ! hit inventory | grep -q -e "^$VICTIM_NODE " -e '^NONE '; }
wait_until "traffic moved off $VICTIM_NODE" victim_gone
check inventory 1
check builder 2

echo "== 3. Adding a new inventory replica"
docker rm "$VICTIM" >/dev/null # so scaling creates a fresh container instead of restarting the old one
docker compose up -d --no-recreate --scale inventory="$(echo "$INITIAL" | wc -l)" inventory 2>/dev/null
new_replica_serving() { hit inventory | awk '{print $1}' | grep -v NONE | grep -qvxF "$INITIAL"; }
wait_until "new replica receiving requests" new_replica_serving
check inventory 2

echo "== All checks passed"
