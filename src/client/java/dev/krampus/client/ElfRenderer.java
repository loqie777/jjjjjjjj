package dev.krampus.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import dev.krampus.Elf;
import dev.krampus.KrampusMod;

public class ElfRenderer extends MobRenderer<Elf, LivingEntityRenderState, ElfRenderer.Model> {
	private static final Identifier TEXTURE = KrampusMod.id("textures/entity/elf.png");

	public ElfRenderer(EntityRendererProvider.Context context) {
		super(context, new Model(context.bakeLayer(KrampusClient.ELF)), 0.35F);
	}

	@Override
	public LivingEntityRenderState createRenderState() {
		return new LivingEntityRenderState();
	}

	@Override
	public Identifier getTextureLocation(LivingEntityRenderState state) {
		return TEXTURE;
	}

	public static class Model extends EntityModel<LivingEntityRenderState> {
		private final ModelPart head, rightArm, leftArm, rightLeg, leftLeg;

		Model(ModelPart root) {
			super(root);
			head = root.getChild("head");
			rightArm = root.getChild("right_arm");
			leftArm = root.getChild("left_arm");
			rightLeg = root.getChild("right_leg");
			leftLeg = root.getChild("left_leg");
		}

		@Override
		public void setupAnim(LivingEntityRenderState state) {
			super.setupAnim(state);
			head.yRot = state.yRot * Mth.DEG_TO_RAD;
			head.zRot = Mth.sin(state.ageInTicks * 0.3F) * 0.15F;
			float step = Mth.cos(state.walkAnimationPos * 0.7F) * 1.3F * state.walkAnimationSpeed;
			rightLeg.xRot = step;
			leftLeg.xRot = -step;
			rightArm.xRot = -1.4F - step * 0.3F; // grabbing hands
			leftArm.xRot = -1.4F + step * 0.3F;
		}
	}
}
