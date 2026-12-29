package dev.krampus;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class Gift extends Prop {
	public static final int RED = 0;
	public static final int GREEN = 1;
	public static final int BLUE = 2;
	private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(Gift.class, EntityDataSerializers.INT);

	public Gift(EntityType<? extends Gift> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(COLOR, RED);
	}

	public int color() {
		return entityData.get(COLOR);
	}

	public void setColor(int color) {
		entityData.set(COLOR, color);
	}

	@Override
	public boolean isPickable() {
		return true;
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		if (level() instanceof ServerLevel level) open(level, player);
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (!(source.getEntity() instanceof Player player)) return false;
		open(level, player);
		return true;
	}

	private void open(ServerLevel level, Player player) {
		if (isRemoved()) return;
		switch (color()) {
			case GREEN -> {
				player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
				player.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1));
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.8, getZ(), 25, 0.5, 0.5, 0.5, 0);
				discard();
			}
			case BLUE -> burstFrost(level);
			default -> explode(level);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) return;
		if (color() == RED) {
			if (tickCount % 10 == 0) {
				level.playSound(null, getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.HOSTILE, 1.0F, 1.5F);
			}
			level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.1, getZ(), 1, 0.05, 0.05, 0.05, 0);
			if (tickCount >= 60) explode(level);
		} else if (color() == BLUE) {
			boolean stepped = tickCount > 20 && level.getNearestPlayer(this, 2.0) != null;
			if (stepped || tickCount >= 100) burstFrost(level);
		} else if (tickCount >= 200) {
			discard();
		}
	}

	private void explode(ServerLevel level) {
		discard();
		level.explode(this, getX(), getY() + 0.5, getZ(), 2.5F, Level.ExplosionInteraction.NONE);
	}

	private void burstFrost(ServerLevel level) {
		discard();
		level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.5, getZ(), 150, 2, 0.5, 2, 0.05);
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.5F, 1.4F);
		for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(4))) {
			p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2));
			p.setTicksFrozen(p.getTicksRequiredToFreeze() + 80); // frost overlay
		}
	}
}
