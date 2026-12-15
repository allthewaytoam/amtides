package com.am.tides;

import com.am.tides.gameplay.TideSystem;
import com.am.tides.item.GunItem;
import com.am.tides.item.KnifeItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AmTides implements ModInitializer {
	public static final String MOD_ID = "amtides";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	// name, damage, range (blocks), cooldown (ticks), spread, pellets
	public static final Item KNIFE = register("knife", new KnifeItem(props("knife").stacksTo(1)));
	public static final Item PISTOL = register("pistol", new GunItem(props("pistol").stacksTo(1), 6.0F, 45, 8, 0.012, 1));
	public static final Item SHOTGUN = register("shotgun", new GunItem(props("shotgun").stacksTo(1), 3.5F, 18, 30, 0.10, 8));
	public static final Item SNIPER = register("sniper", new GunItem(props("sniper").stacksTo(1), 26.0F, 160, 45, 0.0, 1));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static Item.Properties props(String name) {
		return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)));
	}

	public static Item register(String name, Item item) {
		return Registry.register(BuiltInRegistries.ITEM, ResourceKey.create(Registries.ITEM, id(name)), item);
	}

	@Override
	public void onInitialize() {
		ModArmor.init();

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(entries -> {
			entries.accept(KNIFE);
			entries.accept(PISTOL);
			entries.accept(SHOTGUN);
			entries.accept(SNIPER);
			entries.accept(ModArmor.HELMET);
			entries.accept(ModArmor.CHESTPLATE);
			entries.accept(ModArmor.LEGGINGS);
			entries.accept(ModArmor.BOOTS);
		});

		// Knife melee: heavy stab, replaces the vanilla hit
		AttackEntityCallback.EVENT.register((player, level, hand, target, hitResult) -> {
			ItemStack held = player.getItemInHand(hand);
			if (!held.is(KNIFE)) return InteractionResult.PASS;
			if (level instanceof ServerLevel serverLevel && target instanceof LivingEntity) {
				target.hurtServer(serverLevel, serverLevel.damageSources().playerAttack(player), KnifeItem.MELEE_DAMAGE);
			}
			return InteractionResult.SUCCESS;
		});

		ServerTickEvents.END_LEVEL_TICK.register(TideSystem::tick);
		LOGGER.info("Whispering Tides loaded");
	}
}
