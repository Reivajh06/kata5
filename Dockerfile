# One image per service: docker build --build-arg MODULE=inventory-service .
# Built from the repo root so Maven's reactor can also build the shared components-service module.
FROM maven:3.9-eclipse-temurin-21 AS build
ARG MODULE
WORKDIR /src
COPY . .
RUN mvn -q -B -pl ${MODULE} -am package dependency:copy-dependencies -DincludeScope=runtime \
    && mkdir /out \
    && cp ${MODULE}/target/${MODULE}-*.jar /out/app.jar \
    && cp -r ${MODULE}/target/dependency /out/lib

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /out .
CMD ["java", "-cp", "app.jar:lib/*", "reivajh06.kata5.Main"]
