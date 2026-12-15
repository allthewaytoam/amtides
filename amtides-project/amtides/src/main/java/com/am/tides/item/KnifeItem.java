package com.am.tides.item;

import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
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

/** Left-click = melee stab (handled in AmTides). Right-click = throw at your target. */
public class KnifeItem extends Item {
	public static final float MELEE_DAMAGE = 8.0F;
	public static final float THROW_DAMAGE = 10.0F;
	public static final double THROW_RANGE = 28.0;

	public KnifeItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.SUCCESS;

		player.getCooldowns().addCooldown(stack, 12);
		Vec3 start = player.getEyePosition();
		Vec3 dir = player.getLookAngle();
		Vec3 end = start.add(dir.scale(THROW_RANGE));

		BlockHitResult blockHit = serverLevel.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 stop = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : end;

		Predicate<Entity> valid = e -> e != player && e.isAlive() && e.isPickable();
		AABB search = player.getBoundingBox().expandTowards(dir.scale(THROW_RANGE)).inflate(1.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, start, stop, search, valid, THROW_RANGE * THROW_RANGE);
		if (hit != null) {
			stop = hit.getLocation();
			hit.getEntity().hurtServer(serverLevel, serverLevel.damageSources().playerAttack(player), THROW_DAMAGE);
		}

		double dist = start.distanceTo(stop);
		int steps = (int) Math.min(50, Math.ceil(dist * 1.5));
		for (int s = 1; s <= steps; s++) {
			Vec3 p = start.lerp(stop, (double) s / steps);
			serverLevel.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		}
		serverLevel.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.4F);

		if (!player.getAbilities().instabuild) {
			// the knife flies to the target and drops there so you can pick it up again
			ItemStack thrown = stack.copyWithCount(1);
			stack.shrink(1);
			Vec3 drop = stop.subtract(dir.scale(0.3));
			serverLevel.addFreshEntity(new ItemEntity(serverLevel, drop.x, drop.y, drop.z, thrown));
		}
		return InteractionResult.SUCCESS;
	}
}
