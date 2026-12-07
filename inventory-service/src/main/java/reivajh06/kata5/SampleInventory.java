package reivajh06.kata5;

import reivajh06.kata5.domain.Inventory;
import reivajh06.kata5.domain.model.Component;
import reivajh06.kata5.domain.model.ComponentType;
import reivajh06.kata5.domain.model.Dimension;

import java.util.Arrays;
import java.util.List;

import static reivajh06.kata5.domain.model.ComponentType.*;

public class SampleInventory {

	public static Inventory create() {
		Component asusB650 = component("ROG STRIX B650-A", "ASUS", MOTHERBOARD, 229.99, new Dimension(244, 305, 1.2));
		Component msiZ790 = component("MAG Z790 TOMAHAWK", "MSI", MOTHERBOARD, 259.99, new Dimension(244, 305, 1.3));
		Component gigabyteB650i = component("B650I AORUS ULTRA", "Gigabyte", MOTHERBOARD, 289.99, new Dimension(170, 170, 0.8));

		Component ddr5 = component("Vengeance 32GB DDR5-6000", "Corsair", RAM, 119.99, new Dimension(35, 133, 0.1));
		Component ddr4 = component("Fury Beast 16GB DDR4-3200", "Kingston", RAM, 44.99, new Dimension(34, 133, 0.05),
				asusB650, msiZ790, gigabyteB650i);

		Component ryzen7800x3d = component("Ryzen 7 7800X3D", "AMD", CPU, 449.99, new Dimension(40, 40, 0.05),
				msiZ790, ddr4);
		Component ryzen9950x = component("Ryzen 9 9950X", "AMD", CPU, 649.99, new Dimension(40, 40, 0.05),
				msiZ790, ddr4);
		Component corei7 = component("Core i7-14700K", "Intel", CPU, 409.99, new Dimension(45, 37.5, 0.05),
				asusB650, gigabyteB650i);
		Component corei9 = component("Core i9-14900K", "Intel", CPU, 589.99, new Dimension(45, 37.5, 0.05),
				asusB650, gigabyteB650i);

		Component smallCase = component("NR200P", "Cooler Master", PC_CASE, 99.99, new Dimension(185, 292, 6.0),
				asusB650, msiZ790);
		Component bigCase = component("Lancool 216", "Lian Li", PC_CASE, 99.99, new Dimension(235, 491, 8.2));

		Component rtx4090 = component("GeForce RTX 4090 Gaming OC", "Gigabyte", GRAPHICS_CARD, 1799.99, new Dimension(150, 340, 2.1),
				smallCase);
		Component rx7800xt = component("Radeon RX 7800 XT", "Sapphire", GRAPHICS_CARD, 499.99, new Dimension(120, 280, 1.3));
		Component rtx4060 = component("GeForce RTX 4060 Ventus 2X", "MSI", GRAPHICS_CARD, 299.99, new Dimension(120, 199, 0.7));

		Component psu850 = component("RM850x", "Corsair", POWER_SUPPLY, 139.99, new Dimension(150, 160, 1.7));
		Component psu550 = component("Pure Power 12 M 550W", "be quiet!", POWER_SUPPLY, 74.99, new Dimension(150, 150, 1.5),
				rtx4090, rx7800xt, corei9);
		Component sfxPsu = component("SF750", "Corsair", POWER_SUPPLY, 169.99, new Dimension(125, 100, 0.9),
				rtx4090);

		Component nhd15 = component("NH-D15", "Noctua", COOLING_SYSTEM, 109.99, new Dimension(150, 165, 1.3),
				smallCase);
		Component aio280 = component("Liquid Freezer III 280", "Arctic", COOLING_SYSTEM, 99.99, new Dimension(138, 317, 1.6));
		Component aio360 = component("Kraken 360", "NZXT", COOLING_SYSTEM, 179.99, new Dimension(121, 394, 1.8),
				smallCase);

		Component ssd = component("990 PRO 2TB", "Samsung", STORAGE, 169.99, new Dimension(22, 80, 0.01));
		Component hdd = component("Barracuda 4TB", "Seagate", STORAGE, 79.99, new Dimension(102, 147, 0.5),
				smallCase);

		Component mouse = component("G Pro X Superlight", "Logitech", PERIPHERAL, 129.99, new Dimension(63, 125, 0.06));

		Inventory inventory = new Inventory();
		inventory.addComponents(List.of(
				ryzen7800x3d, ryzen9950x, corei7, corei9,
				asusB650, msiZ790, gigabyteB650i,
				ddr5, ddr4,
				rtx4090, rx7800xt, rtx4060,
				ssd, hdd,
				psu850, psu550, sfxPsu,
				nhd15, aio280, aio360,
				smallCase, bigCase,
				mouse
		));
		return inventory;
	}

	private static Component component(String name, String brand, ComponentType type, double price,
									   Dimension dimension, Component... incompatibleWith) {
		return new Component(name, brand, type, price, dimension,
				Arrays.stream(incompatibleWith).map(Component::name).toList());
	}
}
