package com.am.tides.item;

import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Hitscan firearm. Damage and range come from the gun type. Right-click to fire. */
public class GunItem extends Item {
	private final float damage;
	private final double range;
	private final int cooldown;
	private final double spread;
	private final int pellets;

	public GunItem(Properties properties, float damage, double range, int cooldown, double spread, int pellets) {
		super(properties);
		this.damage = damage;
		this.range = range;
		this.cooldown = cooldown;
		this.spread = spread;
		this.pellets = pellets;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.SUCCESS;

		player.getCooldowns().addCooldown(stack, cooldown);
		Vec3 start = player.getEyePosition();
		Vec3 look = player.getLookAngle();

		for (int i = 0; i < pellets; i++) {
			Vec3 dir = new Vec3(
				look.x + (serverLevel.getRandom().nextDouble() - 0.5) * 2 * spread,
				look.y + (serverLevel.getRandom().nextDouble() - 0.5) * 2 * spread,
				look.z + (serverLevel.getRandom().nextDouble() - 0.5) * 2 * spread).normalize();
			shoot(serverLevel, player, start, dir);
		}

		float pitch = pellets > 1 ? 0.6F : (range > 100 ? 0.45F : 1.1F);
		serverLevel.playSound(null, player.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.6F, pitch);
		Vec3 muzzle = start.add(look.scale(1.0));
		serverLevel.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y - 0.1, muzzle.z, 4, 0.03, 0.03, 0.03, 0.01);
		return InteractionResult.SUCCESS;
	}

	private void shoot(ServerLevel level, Player player, Vec3 start, Vec3 dir) {
		Vec3 end = start.add(dir.scale(range));

		BlockHitResult blockHit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 stop = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : end;

		Predicate<Entity> valid = e -> e != player && e.isAlive() && e.isPickable();
		AABB search = player.getBoundingBox().expandTowards(dir.scale(range)).inflate(1.0);
		EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(player, start, stop, search, valid, range * range);

		if (entityHit != null) {
			stop = entityHit.getLocation();
			entityHit.getEntity().hurtServer(level, level.damageSources().playerAttack(player), damage);
			level.sendParticles(ParticleTypes.CRIT, stop.x, stop.y, stop.z, 6, 0.1, 0.1, 0.1, 0.2);
		}

		// tracer
		double dist = start.distanceTo(stop);
		int steps = (int) Math.min(80, Math.ceil(dist / 2.0));
		for (int s = 1; s <= steps; s++) {
			Vec3 p = start.lerp(stop, (double) s / steps);
			level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		}
	}
}
