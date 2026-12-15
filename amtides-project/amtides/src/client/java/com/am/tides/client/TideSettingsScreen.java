package com.am.tides.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class TideSettingsScreen extends Screen {
	public TideSettingsScreen() {
		super(Component.literal("Whispering Tides - Settings"));
	}

	private static Component label(double v) {
		return Component.literal("Mist density: " + Math.round(v * 100) + "%");
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int y = this.height / 2 - 10;

		addRenderableWidget(new AbstractSliderButton(cx - 100, y, 200, 20, label(TideClientSettings.fogDensity), TideClientSettings.fogDensity) {
			@Override
			protected void updateMessage() {
				setMessage(label(this.value));
			}

			@Override
			protected void applyValue() {
				TideClientSettings.setFogDensity(this.value);
			}
		});

		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
			.bounds(cx - 100, y + 30, 200, 20).build());
	}

	@Override
	public void onClose() {
		TideClientSettings.save();
		super.onClose();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, "Whispering Tides", this.width / 2, this.height / 2 - 50, 0xFFFFFFFF);
		graphics.centeredText(this.font, "0% = no mist. 100% = thick fog everywhere.", this.width / 2, this.height / 2 - 34, 0xFFAAAAAA);
	}
}
