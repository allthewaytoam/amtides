package com.am.tides.client.mixin;

import com.am.tides.client.TideClientSettings;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogMixin {
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void amtides$mist(Camera camera, int renderDistanceInChunks, DeltaTracker deltaTracker,
	                          float darkenWorldAmount, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
		double d = TideClientSettings.fogDensity;
		if (d <= 0.01) return;
		if (camera.getFluidInCamera() != FogType.NONE) return;   // leave water / lava / snow fog alone

		FogData fog = cir.getReturnValue();
		float max = renderDistanceInChunks * 16.0F;
		// density 1.0 -> ~14 block visibility, fog starts right at the camera
		float end = (float) (14.0 + (max - 14.0) * Math.pow(1.0 - d, 2.0));
		float start = (float) (end * (1.0 - d) * 0.5);

		fog.environmentalStart = Math.min(fog.environmentalStart, start);
		fog.environmentalEnd = Math.min(fog.environmentalEnd, end);
	}
}
