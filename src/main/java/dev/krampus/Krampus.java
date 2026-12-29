package dev.krampus;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.ints.IntList;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Krampus extends Monster {
	private static final EntityDataAccessor<Integer> ATTACK = SynchedEntityData.defineId(Krampus.class, EntityDataSerializers.INT);
	private static final double ARENA = 24;
	private static final int ICE_RADIUS = 16;

	/** Client only: tickCount at which the current animation began. */
	public int animationStart;

	private final ServerBossEvent bossBar = new ServerBossEvent(Mth.createInsecureUUID(this.random),
			Component.translatable("entity.krampus.krampus"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_6);
	private final TempBlocks temp = new TempBlocks();
	private final List<Bolt> bolts = new ArrayList<>();
	private final List<Mark> marks = new ArrayList<>();
	private final List<BlockPos> cage = new ArrayList<>();
	private BlockPos arena;
	private ServerPlayer caged;
	private int timer;
	private int cooldown = 60;
	private int phase = 1;
	private int emptyTicks;
	private Attack last = Attack.IDLE;

	private static final class Bolt {
		Vec3 pos;
		final Vec3 velocity;
		int life = 40;

		Bolt(Vec3 pos, Vec3 velocity) {
			this.pos = pos;
			this.velocity = velocity;
		}
	}

	/** A warning circle that turns into an icicle or a salute blast. */
	private static final class Mark {
		final Vec3 pos;
		final boolean icicle;
		int delay;

		Mark(Vec3 pos, boolean icicle, int delay) {
			this.pos = pos;
			this.icicle = icicle;
			this.delay = delay;
		}
	}

	public Krampus(EntityType<? extends Krampus> type, Level level) {
		super(type, level);
		this.xpReward = 500;
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder attributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 600)
				.add(Attributes.ATTACK_DAMAGE, 9)
				.add(Attributes.ARMOR, 8)
				.add(Attributes.MOVEMENT_SPEED, 0.27)
				.add(Attributes.FOLLOW_RANGE, 48)
				.add(Attributes.STEP_HEIGHT, 1.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
		this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 24));
		this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(ATTACK, 0);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
		super.onSyncedDataUpdated(data);
		if (ATTACK.equals(data)) {
			this.animationStart = this.tickCount;
		}
	}

	public Attack attack() {
		return Attack.values()[this.entityData.get(ATTACK)];
	}

	private void setAttack(Attack attack) {
		this.entityData.set(ATTACK, attack.ordinal());
		this.timer = 0;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public boolean canFreeze() {
		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		Entity direct = source.getDirectEntity();
		boolean burningProjectile = direct != null && direct != source.getEntity() && direct.isOnFire();
		if (source.is(DamageTypeTags.IS_FIRE) || burningProjectile) {
			amount *= 2;
			level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2, getZ(), 20, 0.5, 0.8, 0.5, 0.05);
		}
		return super.hurtServer(level, source, amount);
	}

	// ---------------------------------------------------------------- main loop

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (arena == null) {
			arena = blockPosition();
		}
		bossBar.setProgress(getHealth() / getMaxHealth());

		List<ServerPlayer> players = fighters(level);
		if (players.isEmpty()) {
			if (++emptyTicks == 200) {
				resetFight(level);
			}
			return;
		}
		emptyTicks = 0;

		if (distanceToSqr(Vec3.atBottomCenterOf(arena)) > 40 * 40) {
			teleportTo(arena.getX() + 0.5, arena.getY(), arena.getZ() + 0.5);
		}

		tickBolts(level, players);
		tickMarks(level, players);
		checkPhase(level, players);

		if (attack() == Attack.IDLE) {
			if (--cooldown <= 0 && onGround()) {
				start(level, players, pick());
			}
			return;
		}

		timer++;
		tickAttack(level, players);
		if (attack() != Attack.IDLE && timer >= attack().duration) {
			finishAttack(level);
		}
	}

	private List<ServerPlayer> fighters(ServerLevel level) {
		Vec3 center = Vec3.atBottomCenterOf(arena);
		return level.players().stream()
				.filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceToSqr(center) < ARENA * ARENA)
				.map(p -> (ServerPlayer) p)
				.toList();
	}

	private void checkPhase(ServerLevel level, List<ServerPlayer> players) {
		float ratio = getHealth() / getMaxHealth();
		int now = ratio > 0.66F ? 1 : ratio > 0.33F ? 2 : 3;
		if (now <= phase) {
			return;
		}
		phase = now;
		players.forEach(p -> p.sendSystemMessage(Component.literal(now == 2
				? "Krampus calls the blizzard!"
				: "Midnight strikes! The arena turns to ice!")));
		playSound(level, SoundEvents.RAVAGER_ROAR, 2.0F, 0.6F);
		if (now == 3) {
			bossBar.setColor(BossEvent.BossBarColor.RED);
			freezeFloor(level);
			finishAttack(level);
			start(level, players, Attack.SALUTE);
		}
	}

	private Attack pick() {
		List<Attack> pool = new ArrayList<>(List.of(Attack.WHIRLWIND, Attack.GIFTS, Attack.ICICLES, Attack.DANCE, Attack.SNOWBALL));
		if (phase >= 2) {
			pool.addAll(List.of(Attack.BLIZZARD, Attack.CAGE, Attack.FREEZE, Attack.DANCE));
		}
		if (phase == 3) {
			pool.add(Attack.SALUTE);
		}
		pool.removeIf(a -> a == last);
		return pool.get(random.nextInt(pool.size()));
	}

	private void start(ServerLevel level, List<ServerPlayer> players, Attack attack) {
		last = attack;
		setAttack(attack);
		getNavigation().stop();
		ServerPlayer target = players.get(random.nextInt(players.size()));
		switch (attack) {
			case WHIRLWIND -> playSound(level, SoundEvents.SNOW_GOLEM_SHOOT, 2.0F, 0.5F);
			case BLIZZARD -> {
				playSound(level, SoundEvents.RAVAGER_ROAR, 2.0F, 1.2F);
				players.stream().filter(p -> p.distanceToSqr(this) < 16 * 16)
						.forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0)));
			}
			case DANCE -> playSound(level, SoundEvents.EVOKER_PREPARE_SUMMON, 2.0F, 1.0F);
			case CAGE -> buildCage(level, target);
			case FREEZE -> startTimeFreeze(level);
			default -> { }
		}
	}

	private void finishAttack(ServerLevel level) {
		if (attack() == Attack.CAGE) {
			openCage(level);
		}
		if (attack() == Attack.FREEZE) {
			temp.restore(level, Blocks.CAMPFIRE);
		}
		setAttack(Attack.IDLE);
		cooldown = 70 - phase * 12;
	}

	private void tickAttack(ServerLevel level, List<ServerPlayer> players) {
		switch (attack()) {
			case WHIRLWIND -> whirlwind(level);
			case GIFTS -> {
				if (timer == 20) scatterGifts(level);
			}
			case BLIZZARD -> blizzard(level, players);
			case ICICLES -> {
				if (timer % 15 == 1 && timer < 50) {
					for (ServerPlayer p : players) {
						mark(p.position(), true, 30);
						mark(randomSpot(10), true, 30);
					}
				}
			}
			case DANCE -> {
				if (timer == 30) summonElves(level);
			}
			case CAGE -> cageTick(level);
			case SNOWBALL -> {
				if (timer < 25) face(players.getFirst().position());
				if (timer == 25) rollSnowball(level);
			}
			case FREEZE -> timeFreeze(level, players);
			case SALUTE -> salute(level, players);
			default -> { }
		}
		if (attack() != Attack.BLIZZARD && attack() != Attack.CAGE && attack() != Attack.FREEZE) {
			getNavigation().stop();
		}
	}

	// ---------------------------------------------------------------- attacks

	/** Three spiral arms of low snowballs: jump over them. */
	private void whirlwind(ServerLevel level) {
		if (timer < 20 || timer % 3 != 0) return;
		for (int arm = 0; arm < 3; arm++) {
			double angle = timer * 0.09 + arm * Math.PI * 2 / 3;
			Vec3 dir = new Vec3(Math.cos(angle), 0, Math.sin(angle));
			bolts.add(new Bolt(position().add(dir).add(0, 0.35, 0), dir.scale(0.4)));
		}
		playSound(level, SoundEvents.SNOW_GOLEM_SHOOT, 0.6F, 1.0F);
	}

	private void tickBolts(ServerLevel level, List<ServerPlayer> players) {
		bolts.removeIf(bolt -> {
			bolt.pos = bolt.pos.add(bolt.velocity);
			level.sendParticles(ParticleTypes.ITEM_SNOWBALL, bolt.pos.x, bolt.pos.y, bolt.pos.z, 4, 0.08, 0.08, 0.08, 0);
			level.sendParticles(ParticleTypes.SNOWFLAKE, bolt.pos.x, bolt.pos.y, bolt.pos.z, 1, 0, 0, 0, 0);
			for (ServerPlayer p : players) {
				if (p.getBoundingBox().inflate(0.25, 0.05, 0.25).contains(bolt.pos)) {
					p.hurtServer(level, damageSources().mobAttack(this), 5);
					p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 0));
					return true;
				}
			}
			return --bolt.life <= 0;
		});
	}

	private void scatterGifts(ServerLevel level) {
		int count = 3 + phase;
		for (int i = 0; i < count; i++) {
			Vec3 spot = randomSpot(8);
			Gift gift = KrampusMod.GIFT.create(level, EntitySpawnReason.MOB_SUMMONED);
			if (gift == null) continue;
			// One of each colour first, then random
			gift.setColor(i < 3 ? i : random.nextInt(3));
			gift.snapTo(spot.x, spot.y, spot.z, random.nextFloat() * 360, 0);
			level.addFreshEntity(gift);
		}
	}

	private void blizzard(ServerLevel level, List<ServerPlayer> players) {
		level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 3, getZ(), 120, 8, 3, 8, 0.15);
		ServerPlayer target = players.stream()
				.min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElseThrow();
		int step = timer % 30;
		if (step < 15) {
			face(target.position()); // wind-up
		} else if (step < 25) {
			Vec3 dir = Vec3.directionFromRotation(0, getYRot());
			setDeltaMovement(dir.x * 0.9, getDeltaMovement().y, dir.z * 0.9);
			for (ServerPlayer p : players) {
				if (p.getBoundingBox().intersects(getBoundingBox().inflate(0.4))) {
					p.hurtServer(level, damageSources().mobAttack(this), 10);
				}
			}
		}
	}

	private void summonElves(ServerLevel level) {
		int count = switch (phase) {
			case 1 -> 1 + random.nextInt(2);
			case 2 -> 3 + random.nextInt(2);
			default -> 4 + random.nextInt(3);
		};
		int alive = level.getEntitiesOfClass(Elf.class, getBoundingBox().inflate(ARENA)).size();
		for (int i = 0; i < Math.min(count, 8 - alive); i++) {
			Elf elf = KrampusMod.ELF.create(level, EntitySpawnReason.MOB_SUMMONED);
			if (elf == null) continue;
			double angle = Math.PI * 2 * i / count;
			elf.snapTo(getX() + Math.cos(angle) * 3, getY(), getZ() + Math.sin(angle) * 3, 0, 0);
			level.addFreshEntity(elf);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, elf.getX(), elf.getY() + 0.5, elf.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
		}
	}

	private void buildCage(ServerLevel level, ServerPlayer target) {
		BlockPos feet = target.blockPosition();
		caged = target;
		cage.clear();
		target.teleportTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
		for (BlockPos pos : List.of(feet.north(), feet.south(), feet.east(), feet.west(),
				feet.north().above(), feet.south().above(), feet.east().above(), feet.west().above(), feet.above(2))) {
			if (temp.place(level, pos, Blocks.BLUE_ICE.defaultBlockState())) {
				cage.add(pos);
			}
		}
		playSound(level, SoundEvents.GLASS_PLACE, 2.0F, 0.5F);
		target.sendSystemMessage(Component.literal("You are frozen in! Friends, break the ice!"));
	}

	private void cageTick(ServerLevel level) {
		if (caged == null || !caged.isAlive()) {
			finishAttack(level);
			return;
		}
		long broken = cage.stream().filter(pos -> !level.getBlockState(pos).is(Blocks.BLUE_ICE)).count();
		if (broken >= 2) {
			openCage(level);
			setAttack(Attack.STAGGER); // reward for the rescue
			playSound(level, SoundEvents.GLASS_BREAK, 2.0F, 0.8F);
			return;
		}
		face(caged.position());
		if (timer < 110) {
			getNavigation().moveTo(caged, 0.5);
			level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 3.6, getZ(), 1 + timer / 20, 0.4, 0.3, 0.4, 0.01);
		} else if (timer == 120) {
			level.sendParticles(ParticleTypes.EXPLOSION, caged.getX(), caged.getY() + 1, caged.getZ(), 4, 0.5, 0.5, 0.5, 0);
			caged.hurtServer(level, damageSources().mobAttack(this), 16);
			playSound(level, SoundEvents.ANVIL_LAND, 2.0F, 0.5F);
		}
	}

	private void openCage(ServerLevel level) {
		temp.restore(level, Blocks.BLUE_ICE);
		cage.clear();
		caged = null;
	}

	private void rollSnowball(ServerLevel level) {
		GiantSnowball ball = KrampusMod.SNOWBALL.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (ball == null) return;
		Vec3 dir = Vec3.directionFromRotation(0, getYRot());
		ball.snapTo(getX() + dir.x * 2, getY(), getZ() + dir.z * 2, getYRot(), 0);
		ball.launch(this, dir.scale(0.55));
		level.addFreshEntity(ball);
	}

	private void startTimeFreeze(ServerLevel level) {
		addEffect(new MobEffectInstance(MobEffects.SPEED, Attack.FREEZE.duration, 2));
		for (BlockPos offset : List.of(arena.offset(8, 0, 0), arena.offset(-8, 0, 0), arena.offset(0, 0, 8), arena.offset(0, 0, -8))) {
			temp.place(level, offset, Blocks.CAMPFIRE.defaultBlockState());
		}
		playSound(level, SoundEvents.ELDER_GUARDIAN_CURSE, 2.0F, 1.4F);
	}

	private void timeFreeze(ServerLevel level, List<ServerPlayer> players) {
		if (getTarget() != null) {
			getNavigation().moveTo(getTarget(), 1.0);
		}
		for (ServerPlayer p : players) {
			boolean warm = BlockPos.betweenClosedStream(p.blockPosition().offset(-1, -1, -1), p.blockPosition().offset(1, 0, 1))
					.anyMatch(pos -> level.getBlockState(pos).is(Blocks.CAMPFIRE) || level.getBlockState(pos).is(Blocks.MAGMA_BLOCK));
			if (warm) {
				p.removeEffect(MobEffects.SLOWNESS);
				level.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 0.2, p.getZ(), 2, 0.3, 0.1, 0.3, 0.01);
			} else {
				p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 10, 3));
			}
		}
	}

	/** Twelve chimes: each one throws fireworks and marks every player. */
	private void salute(ServerLevel level, List<ServerPlayer> players) {
		if (timer % 10 != 0 || timer > 120) return;
		playSound(level, SoundEvents.ANVIL_LAND, 1.5F, 1.6F);
		for (ServerPlayer p : players) {
			mark(p.position(), false, 20);
		}
		Vec3 spot = randomSpot(12);
		ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
		int color = random.nextBoolean() ? 0xFF3344 : 0x66DDFF;
		rocket.set(DataComponents.FIREWORKS, new Fireworks(2, List.of(new FireworkExplosion(
				FireworkExplosion.Shape.LARGE_BALL, IntList.of(color, 0xFFDD55), IntList.of(), true, true))));
		level.addFreshEntity(new FireworkRocketEntity(level, spot.x, spot.y + 1, spot.z, rocket));
	}

	// ---------------------------------------------------------------- helpers

	private void mark(Vec3 pos, boolean icicle, int delay) {
		marks.add(new Mark(pos, icicle, delay));
	}

	private void tickMarks(ServerLevel level, List<ServerPlayer> players) {
		marks.removeIf(m -> {
			ParticleOptions dust = new DustParticleOptions(m.icicle ? 0x66CCFF : 0xFF3333, 1.4F);
			for (int i = 0; i < 12; i++) {
				double a = i * Math.PI / 6;
				level.sendParticles(dust, m.pos.x + Math.cos(a), m.pos.y + 0.1, m.pos.z + Math.sin(a), 1, 0, 0, 0, 0);
			}
			if (--m.delay > 0) return false;
			if (m.icicle) {
				Icicle icicle = KrampusMod.ICICLE.create(level, EntitySpawnReason.MOB_SUMMONED);
				if (icicle != null) {
					icicle.snapTo(m.pos.x, m.pos.y + 10, m.pos.z, 0, 0);
					icicle.setup(this, m.pos.y);
					level.addFreshEntity(icicle);
				}
			} else {
				level.sendParticles(ParticleTypes.EXPLOSION, m.pos.x, m.pos.y + 0.5, m.pos.z, 3, 0.5, 0.3, 0.5, 0);
				playSound(level, SoundEvents.GENERIC_EXPLODE.value(), 0.8F, 1.3F);
				players.stream().filter(p -> p.position().distanceToSqr(m.pos) < 2.25)
						.forEach(p -> p.hurtServer(level, damageSources().mobAttack(this), 7));
			}
			return true;
		});
	}

	private Vec3 randomSpot(double radius) {
		return new Vec3(arena.getX() + 0.5 + (random.nextDouble() * 2 - 1) * radius, getY(),
				arena.getZ() + 0.5 + (random.nextDouble() * 2 - 1) * radius);
	}

	private void face(Vec3 target) {
		float yaw = (float) (Mth.atan2(target.z - getZ(), target.x - getX()) * Mth.RAD_TO_DEG) - 90;
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	private void playSound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, getX(), getY(), getZ(), sound, SoundSource.HOSTILE, volume, pitch);
	}

	private void freezeFloor(ServerLevel level) {
		for (int dx = -ICE_RADIUS; dx <= ICE_RADIUS; dx++) {
			for (int dz = -ICE_RADIUS; dz <= ICE_RADIUS; dz++) {
				if (dx * dx + dz * dz > ICE_RADIUS * ICE_RADIUS) continue;
				for (int dy = 1; dy >= -3; dy--) {
					BlockPos pos = arena.offset(dx, dy, dz);
					if (level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) {
						temp.swap(level, pos, Blocks.PACKED_ICE.defaultBlockState());
						break;
					}
				}
			}
		}
	}

	// ---------------------------------------------------------------- reset, death, saving

	private void cleanUp(ServerLevel level) {
		bolts.clear();
		marks.clear();
		cage.clear();
		caged = null;
		temp.restore(level, null);
		level.getEntitiesOfClass(Elf.class, getBoundingBox().inflate(48)).forEach(Entity::discard);
		level.getEntitiesOfClass(Gift.class, getBoundingBox().inflate(48)).forEach(Entity::discard);
	}

	private void resetFight(ServerLevel level) {
		cleanUp(level);
		setHealth(getMaxHealth());
		phase = 1;
		bossBar.setColor(BossEvent.BossBarColor.BLUE);
		setAttack(Attack.IDLE);
	}

	@Override
	public void remove(Entity.RemovalReason reason) {
		// Covers death and /kill, but not chunk unloading
		if (reason.shouldDestroy() && level() instanceof ServerLevel level) {
			cleanUp(level);
		}
		super.remove(reason);
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean playerKill) {
		super.dropCustomDeathLoot(level, source, playerKill);
		spawnAtLocation(level, new ItemStack(Items.NETHER_STAR));
		spawnAtLocation(level, new ItemStack(Items.DIAMOND, 12));
		spawnAtLocation(level, new ItemStack(Items.FIREWORK_ROCKET, 32));
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		bossBar.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		bossBar.removePlayer(player);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("phase", phase);
		if (arena != null) output.store("arena", BlockPos.CODEC, arena);
		temp.save(output);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		phase = input.getInt("phase").orElse(1);
		arena = input.read("arena", BlockPos.CODEC).orElse(null);
		temp.load(input);
		if (phase == 3) bossBar.setColor(BossEvent.BossBarColor.RED);
	}
}
