package com.am.tides;

import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/** Black Suit: stronger than netherite (netherite = 3/8/6/3, toughness 3, durability x37). */
public class ModArmor {
	public static final ResourceKey<EquipmentAsset> ASSET =
		ResourceKey.create(EquipmentAssets.ROOT_ID, AmTides.id("black_suit"));

	public static final ArmorMaterial MATERIAL = new ArmorMaterial(
		50,
		Map.of(ArmorType.HELMET, 4, ArmorType.CHESTPLATE, 10, ArmorType.LEGGINGS, 8, ArmorType.BOOTS, 4),
		25,
		SoundEvents.ARMOR_EQUIP_NETHERITE,
		5.0F,
		0.2F,
		ItemTags.REPAIRS_NETHERITE_ARMOR,
		ASSET
	);

	public static final Item HELMET = AmTides.register("black_glasses",
		new Item(AmTides.props("black_glasses").humanoidArmor(MATERIAL, ArmorType.HELMET)));
	public static final Item CHESTPLATE = AmTides.register("black_coat",
		new Item(AmTides.props("black_coat").humanoidArmor(MATERIAL, ArmorType.CHESTPLATE)));
	public static final Item LEGGINGS = AmTides.register("black_pants",
		new Item(AmTides.props("black_pants").humanoidArmor(MATERIAL, ArmorType.LEGGINGS)));
	public static final Item BOOTS = AmTides.register("black_shoes",
		new Item(AmTides.props("black_shoes").humanoidArmor(MATERIAL, ArmorType.BOOTS)));

	public static void init() {}
}
