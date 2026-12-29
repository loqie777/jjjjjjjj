package dev.krampus.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import dev.krampus.Attack;

public class KrampusState extends LivingEntityRenderState {
	public Attack attack = Attack.IDLE;
	/** Ticks since the current attack began. */
	public float attackTime;
}
