package dev.krampus;

/** Every attack with its length in ticks (20 ticks = 1 second). */
public enum Attack {
	IDLE(0), WHIRLWIND(100), GIFTS(40), BLIZZARD(100), ICICLES(60), DANCE(50),
	CAGE(130), SNOWBALL(100), FREEZE(100), SALUTE(140), STAGGER(50);

	public final int duration;

	Attack(int duration) {
		this.duration = duration;
	}
}
