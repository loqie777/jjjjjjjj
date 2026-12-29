package dev.krampus;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class Icicle extends Prop {
	private Krampus owner;
	private double floor;

	public Icicle(EntityType<? extends Icicle> type, Level level) {
		super(type, level);
	}

	void setup(Krampus owner, double floor) {
		this.owner = owner;
		this.floor = floor;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) return;
		if (owner == null) {
			discard();
			return;
		}
		setPos(getX(), Math.max(floor, getY() - 1.0), getZ());
		boolean hit = false;
		for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.6, 0, 0.6))) {
			p.hurtServer(level, level.damageSources().mobAttack(owner), 8);
			hit = true;
		}
		if (hit || getY() <= floor) {
			level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.3, getZ(), 25, 0.4, 0.3, 0.4, 0.05);
			level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.0F, 1.0F);
			discard();
		}
	}
}
