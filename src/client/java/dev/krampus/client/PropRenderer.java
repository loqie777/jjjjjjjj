package dev.krampus.client;

import java.util.function.Function;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import dev.krampus.KrampusMod;
import dev.krampus.Prop;

/** One renderer for the gift, snowball and icicle. */
public class PropRenderer<T extends Prop> extends EntityRenderer<T, PropRenderer.State> {
	public static class State extends EntityRenderState {
		Identifier texture;
		float scale = 1;
	}

	private static class Model extends EntityModel<State> {
		Model(ModelPart root) {
			super(root);
		}
	}

	private final Model model;
	private final Function<T, String> texture;
	private final Function<T, Float> scale;

	PropRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer,
			Function<T, String> texture, Function<T, Float> scale) {
		super(context);
		this.model = new Model(context.bakeLayer(layer));
		this.texture = texture;
		this.scale = scale;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(T entity, State state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.texture = KrampusMod.id("textures/entity/" + texture.apply(entity) + ".png");
		state.scale = scale.apply(entity);
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.scale(state.scale, state.scale, state.scale);
		// Model space is upside down with the ground at y = 24 pixels
		pose.scale(-1.0F, -1.0F, 1.0F);
		pose.translate(0.0F, -1.5F, 0.0F);
		collector.submitModel(model, state, pose, model.renderType(state.texture),
				state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}
}
