package com.am.tides.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ocean tides, swell, tidal surges and whirlpools. Runs on the server.
 * Oceans always have a tide current; DEEP oceans get far stronger tides, regular
 * surges, and whirlpools.
 */
public final class TideSystem {
	private record Whirl(BlockPos center, long expiresAt) {}

	private static final Map<ServerLevel, List<Whirl>> WHIRLS = new WeakHashMap<>();

	private static final long TIDE_PERIOD = 6000L;   // 5 min flood/ebb cycle
	private static final long SURGE_PERIOD = 2400L;  // big surge every 2 min
	private static final long SURGE_LENGTH = 240L;   // lasts 12 s
	private static final double WHIRL_RADIUS = 16.0;

	private TideSystem() {}

	public static void tick(ServerLevel level) {
		if (level.players().isEmpty()) return;
		long time = level.getGameTime();
		List<Whirl> whirls = WHIRLS.computeIfAbsent(level, l -> new ArrayList<>());
		whirls.removeIf(w -> w.expiresAt() < time);

		for (ServerPlayer player : level.players()) {
			BlockPos feet = player.blockPosition();
			boolean ocean = level.getBiome(feet).is(BiomeTags.IS_OCEAN);
			if (!ocean) continue;
			boolean deep = level.getBiome(feet).is(BiomeTags.IS_DEEP_OCEAN);

			if (deep && time % 40 == 0 && whirls.size() < 6 && level.getRandom().nextInt(5) == 0) {
				trySpawnWhirl(level, player, whirls, time);
			}
			applyTide(level, player, deep, time);
		}

		for (Whirl w : whirls) tickWhirl(level, w, time);
	}

	// ---------------------------------------------------------------- tides

	private static void applyTide(ServerLevel level, ServerPlayer player, boolean deep, long time) {
		double tide = Math.sin(2 * Math.PI * (time % TIDE_PERIOD) / TIDE_PERIOD);   // -1 ebb .. +1 flood
		double heading = 2 * Math.PI * (time % 24000L) / 24000.0;                   // current slowly turns
		double surgePos = (double) (time % SURGE_PERIOD) / SURGE_LENGTH;
		double surge = surgePos < 1.0 ? Math.sin(Math.PI * surgePos) : 0.0;         // 0..1..0 bell

		double base = deep ? 0.020 : 0.006;
		double strength = base * (0.4 + Math.abs(tide)) * (1.0 + (deep ? 3.0 * surge : 0.0));
		double dirX = Math.cos(heading) * Math.signum(tide == 0 ? 1 : tide);
		double dirZ = Math.sin(heading) * Math.signum(tide == 0 ? 1 : tide);

		AABB box = player.getBoundingBox().inflate(32.0, 8.0, 32.0);
		for (Entity e : level.getEntitiesOfClass(Entity.class, box)) {
			if (e.isSpectator() || !e.isInWater()) continue;
			if (e instanceof Player p && p.getAbilities().flying) continue;

			// swell: gentle rise and fall travelling across the surface
			double swell = Math.sin(time * 0.12 + e.getX() * 0.22 + e.getZ() * 0.17) * (deep ? 0.016 : 0.007);
			shove(e, dirX * strength, swell, dirZ * strength);
		}

		// visible surge front rolling past the player
		if (deep && surge > 0.05 && time % 2 == 0) {
			double front = -24.0 + 48.0 * Math.min(1.0, surgePos);
			double sy = level.getSeaLevel() + 0.2;
			for (double k = -22; k <= 22; k += 2.5) {
				double x = player.getX() + dirX * front - dirZ * k;
				double z = player.getZ() + dirZ * front + dirX * k;
				level.sendParticles(ParticleTypes.SPLASH, x, sy, z, 3, 0.8, 0.2, 0.8, 0.1);
				level.sendParticles(ParticleTypes.CLOUD, x, sy + 0.4, z, 1, 0.5, 0.1, 0.5, 0.01);
			}
		}
	}

	// ----------------------------------------------------------- whirlpools

	private static void trySpawnWhirl(ServerLevel level, ServerPlayer player, List<Whirl> whirls, long time) {
		double angle = level.getRandom().nextDouble() * Math.PI * 2;
		double dist = 24 + level.getRandom().nextDouble() * 24;
		int x = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
		int z = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
		BlockPos pos = new BlockPos(x, level.getSeaLevel() - 1, z);

		if (!level.hasChunkAt(pos)) return;
		if (!isWater(level, pos) || !isWater(level, pos.below(10)) || !level.getBlockState(pos.above()).isAir()) return;
		if (!level.getBiome(pos).is(BiomeTags.IS_DEEP_OCEAN)) return;
		for (Whirl w : whirls) {
			if (w.center().distSqr(pos) < 48 * 48) return;
		}
		whirls.add(new Whirl(pos, time + 1200 + level.getRandom().nextInt(1200)));
	}

	private static void tickWhirl(ServerLevel level, Whirl w, long time) {
		BlockPos c = w.center();
		double cx = c.getX() + 0.5, cz = c.getZ() + 0.5;
		double surfaceY = level.getSeaLevel() + 0.2;

		// pull everything nearby
		AABB box = new AABB(cx - WHIRL_RADIUS, level.getSeaLevel() - 16, cz - WHIRL_RADIUS,
			cx + WHIRL_RADIUS, level.getSeaLevel() + 4, cz + WHIRL_RADIUS);
		for (Entity e : level.getEntitiesOfClass(Entity.class, box)) {
			if (e.isSpectator()) continue;
			if (e instanceof Player p && p.getAbilities().flying) continue;
			double dx = e.getX() - cx, dz = e.getZ() - cz;
			double dist = Math.sqrt(dx * dx + dz * dz);
			if (dist > WHIRL_RADIUS || !e.isInWater()) continue;
			double f = 1.0 - dist / WHIRL_RADIUS;                // stronger toward the centre
			double nx = dx / Math.max(dist, 0.5), nz = dz / Math.max(dist, 0.5);
			double tangentX = -nz, tangentZ = nx;                 // spin counter-clockwise
			double spin = 0.11 * f, inward = 0.06 * f;
			double down = dist < 6 ? -0.07 * (1 - dist / 6) : 0;
			shove(e, tangentX * spin - nx * inward, down, tangentZ * spin - nz * inward);
		}

		// visuals: spiral arms + sucking centre
		if (time % 2 == 0) {
			int arms = 3;
			for (int a = 0; a < arms; a++) {
				for (int i = 0; i < 9; i++) {
					double r = 2.5 + i * 1.5;
					double ang = time * 0.22 + a * (2 * Math.PI / arms) + i * 0.55;
					double px = cx + Math.cos(ang) * r, pz = cz + Math.sin(ang) * r;
					level.sendParticles(ParticleTypes.SPLASH, px, surfaceY, pz, 1, 0.1, 0.0, 0.1, 0.0);
					if (i % 3 == 0) level.sendParticles(ParticleTypes.BUBBLE, px, surfaceY - 0.3, pz, 1, 0.1, 0.1, 0.1, 0.0);
				}
			}
			level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, cx, surfaceY - 1.5, cz, 6, 0.8, 0.5, 0.8, 0.05);
			level.sendParticles(ParticleTypes.CLOUD, cx, surfaceY + 0.2, cz, 2, 0.8, 0.1, 0.8, 0.02);
		}
	}

	// -------------------------------------------------------------- helpers

	private static boolean isWater(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).getFluidState().is(Fluids.WATER);
	}

	private static void shove(Entity e, double x, double y, double z) {
		Vec3 m = e.getDeltaMovement();
		Vec3 n = m.add(x, y, z);
		double h = Math.sqrt(n.x * n.x + n.z * n.z);
		if (h > 0.9) n = new Vec3(n.x * 0.9 / h, n.y, n.z * 0.9 / h);   // cap speed
		e.setDeltaMovement(n);
		e.hurtMarked = true;   // sync velocity to the client
	}
}
