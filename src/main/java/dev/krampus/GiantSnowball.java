package dev.krampus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class GiantSnowball extends Prop {
	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(GiantSnowball.class, EntityDataSerializers.FLOAT);
	private Vec3 velocity = Vec3.ZERO;
	private Krampus owner;

	public GiantSnowball(EntityType<? extends GiantSnowball> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(SIZE, 1.0F);
	}

	public float size() {
		return entityData.get(SIZE);
	}

	void launch(Krampus owner, Vec3 velocity) {
		this.owner = owner;
		this.velocity = velocity;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) return;
		if (owner == null || !owner.isAlive()) {
			discard();
			return;
		}
		Vec3 next = position().add(velocity);
		double r = size() / 2;
		// The bottom layer is skipped so that the floor never counts as a wall
		AABB front = new AABB(next.x - r, next.y + 0.3, next.z - r, next.x + r, next.y + size(), next.z + r);
		boolean grief = level.getGameRules().get(GameRules.MOB_GRIEFING);
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(front.minX, front.minY, front.minZ),
				BlockPos.containing(front.maxX, front.maxY, front.maxZ))) {
			BlockState state = level.getBlockState(pos);
			if (state.isAir()) continue;
			float hardness = state.getDestroySpeed(level, pos);
			if (hardness >= 0 && hardness <= 0.3F) {
				if (grief) level.destroyBlock(pos, false); // soft blocks are eaten
			} else if (!state.getCollisionShape(level, pos).isEmpty()) {
				burst(level);
				return;
			}
		}
		setPos(next);
		entityData.set(SIZE, Math.min(3.0F, size() + 0.05F));
		level.sendParticles(ParticleTypes.ITEM_SNOWBALL, getX(), getY() + 0.2, getZ(), 6, r / 2, 0.1, r / 2, 0);
		for (Player p : level.getEntitiesOfClass(Player.class, front.minmax(front.move(0, -0.3, 0)))) {
			p.hurtServer(level, level.damageSources().mobAttack(owner), 6 + size() * 2);
		}
		if (tickCount > 90) burst(level);
	}

	private void burst(ServerLevel level) {
		discard();
		level.explode(this, getX(), getY() + size() / 2, getZ(), size(), Level.ExplosionInteraction.NONE);
		level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1, getZ(), 120, 1.5, 1, 1.5, 0.1);
	}
}
