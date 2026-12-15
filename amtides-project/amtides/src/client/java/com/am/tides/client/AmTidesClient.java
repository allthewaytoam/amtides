package com.am.tides.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;

public class AmTidesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		TideClientSettings.load();
		// Open the settings menu with:  /tidesettings
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
			dispatcher.register(ClientCommands.literal("tidesettings").executes(ctx -> {
				Minecraft mc = Minecraft.getInstance();
				mc.execute(() -> mc.setScreen(new TideSettingsScreen()));
				return 1;
			})));
	}
}
