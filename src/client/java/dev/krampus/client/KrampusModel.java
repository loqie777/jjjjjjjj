package dev.krampus.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Animations are code-driven; every pose is added on top of the rest pose. */
public class KrampusModel extends EntityModel<KrampusState> {
	private final ModelPart all, torso, head, tongue, tail, sack;
	private final ModelPart rightArm, leftArm, rightForearm, leftForearm, rightLeg, leftLeg;

	public KrampusModel(ModelPart root) {
		super(root);
		all = root.getChild("all");
		torso = all.getChild("torso");
		head = torso.getChild("head");
		tongue = head.getChild("tongue");
		tail = torso.getChild("tail");
		sack = torso.getChild("sack");
		rightArm = torso.getChild("right_arm");
		leftArm = torso.getChild("left_arm");
		rightForearm = rightArm.getChild("right_forearm");
		leftForearm = leftArm.getChild("left_forearm");
		rightLeg = all.getChild("right_leg");
		leftLeg = all.getChild("left_leg");
	}

	@Override
	public void setupAnim(KrampusState state) {
		super.setupAnim(state); // resets to the rest pose
		float age = state.ageInTicks;
		float t = state.attackTime;

		head.yRot += state.yRot * Mth.DEG_TO_RAD;
		head.xRot += state.xRot * Mth.DEG_TO_RAD - 0.17F;

		// Breathing, tongue and tail
		float breath = Mth.sin(age * 0.08F);
		torso.xRot += breath * 0.03F;
		rightArm.zRot += breath * 0.05F;
		leftArm.zRot -= breath * 0.05F;
		tongue.xRot += Mth.sin(age * 0.25F) * 0.2F;
		tail.zRot += Mth.sin(age * 0.12F) * 0.4F;

		// Heavy goat walk
		float swing = state.walkAnimationPos * 0.5F;
		float amount = Math.min(state.walkAnimationSpeed, 1.0F);
		rightLeg.xRot += Mth.cos(swing) * 0.9F * amount;
		leftLeg.xRot -= Mth.cos(swing) * 0.9F * amount;
		rightArm.xRot -= Mth.cos(swing) * 0.6F * amount;
		leftArm.xRot += Mth.cos(swing) * 0.6F * amount;
		torso.zRot += Mth.sin(swing) * 0.08F * amount;

		float in = Mth.clamp(t / 12.0F, 0.0F, 1.0F); // ease into the pose
		switch (state.attack) {
			case IDLE -> { }
			case WHIRLWIND -> {
				float spin = Math.max(0, t - 15);
				all.yRot += spin * 0.55F;
				rightArm.zRot += 1.5F * in;
				leftArm.zRot -= 1.5F * in;
				torso.xRot += 0.15F * in;
			}
			case GIFTS -> {
				float throwing = Mth.clamp((t - 15) / 8.0F, 0, 1);
				torso.yRot += Mth.sin(t * 0.25F) * 0.4F;
				rightArm.xRot += -2.6F * in + 2.0F * throwing;
				rightArm.zRot += throwing * 1.2F;
				rightForearm.xRot -= 0.8F * in * (1 - throwing);
				sack.zRot += Mth.sin(t * 0.8F) * 0.15F;
			}
			case BLIZZARD -> {
				float step = t % 30;
				if (step < 15) { // roar, arms wide
					head.xRot -= 0.6F;
					rightArm.zRot += 2.0F;
					leftArm.zRot -= 2.0F;
				} else { // lowered horns, charge
					torso.xRot += 0.7F;
					head.xRot -= 0.2F;
					rightArm.xRot += 1.0F;
					leftArm.xRot += 1.0F;
				}
			}
			case ICICLES, FREEZE -> {
				rightArm.xRot -= 2.8F * in;
				leftArm.xRot -= 2.8F * in;
				rightForearm.zRot += Mth.sin(age * 0.9F) * 0.2F;
				leftForearm.zRot -= Mth.sin(age * 0.9F) * 0.2F;
				head.xRot -= 0.4F * in;
			}
			case DANCE -> {
				all.yRot += Mth.sin(t * 0.25F) * 0.7F;
				all.y -= Math.abs(Mth.sin(t * 0.35F)) * 3;
				rightArm.xRot -= (1.5F + Mth.sin(t * 0.5F)) * in;
				leftArm.xRot -= (1.5F - Mth.sin(t * 0.5F)) * in;
			}
			case CAGE -> {
				float slam = Mth.clamp((t - 114) / 6.0F, 0, 1);
				if (t < 20) { // pointing at the victim
					rightArm.xRot -= 1.5F * in;
				} else {
					rightArm.xRot += -3.0F * Mth.clamp((t - 60) / 40.0F, 0, 1) + 2.4F * slam;
					leftArm.xRot += -3.0F * Mth.clamp((t - 60) / 40.0F, 0, 1) + 2.4F * slam;
					torso.xRot += 0.6F * slam;
				}
			}
			case SNOWBALL -> {
				float push = Mth.clamp((t - 20) / 6.0F, 0, 1);
				float rest = 1 - Mth.clamp((t - 50) / 20.0F, 0, 1);
				torso.xRot += (0.3F * in + 0.4F * push) * rest;
				rightArm.xRot += (-0.6F * in - 1.0F * push) * rest;
				leftArm.xRot += (-0.6F * in - 1.0F * push) * rest;
			}
			case SALUTE -> {
				head.xRot -= 0.7F * in;
				rightArm.zRot += (2.4F + Mth.sin(t * 0.6F) * 0.3F) * in;
				leftArm.zRot -= (2.4F + Mth.sin(t * 0.6F) * 0.3F) * in;
			}
			case STAGGER -> {
				torso.xRot += 0.7F * in;
				head.zRot += Mth.sin(t * 0.5F) * 0.4F;
				rightArm.xRot += 0.5F * in;
				leftArm.xRot += 0.5F * in;
			}
		}
	}
}
