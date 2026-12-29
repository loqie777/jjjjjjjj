package dev.krampus.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import dev.krampus.Krampus;
import dev.krampus.KrampusMod;

public class KrampusRenderer extends MobRenderer<Krampus, KrampusState, KrampusModel> {
	private static final Identifier TEXTURE = KrampusMod.id("textures/entity/krampus.png");

	public KrampusRenderer(EntityRendererProvider.Context context) {
		super(context, new KrampusModel(context.bakeLayer(KrampusClient.KRAMPUS)), 0.9F);
	}

	@Override
	public KrampusState createRenderState() {
		return new KrampusState();
	}

	@Override
	public void extractRenderState(Krampus entity, KrampusState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.attack = entity.attack();
		state.attackTime = state.ageInTicks - entity.animationStart;
	}

	@Override
	public Identifier getTextureLocation(KrampusState state) {
		return TEXTURE;
	}
}
