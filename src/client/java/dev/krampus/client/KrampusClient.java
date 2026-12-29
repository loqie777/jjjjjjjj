package dev.krampus.client;

import java.util.function.Supplier;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRenderers;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

import dev.krampus.KrampusMod;

public class KrampusClient implements ClientModInitializer {
	static final ModelLayerLocation KRAMPUS = layer("krampus", KrampusMesh::create);
	static final ModelLayerLocation ELF = layer("elf", ElfMesh::create);
	static final ModelLayerLocation GIFT = layer("gift", GiftMesh::create);
	static final ModelLayerLocation SNOWBALL = layer("giant_snowball", SnowballMesh::create);
	static final ModelLayerLocation ICICLE = layer("icicle", IcicleMesh::create);

	private static ModelLayerLocation layer(String name, Supplier<LayerDefinition> mesh) {
		ModelLayerLocation location = new ModelLayerLocation(KrampusMod.id(name), "main");
		ModelLayerRegistry.registerModelLayer(location, mesh::get);
		return location;
	}

	@Override
	public void onInitializeClient() {
		EntityRenderers.register(KrampusMod.KRAMPUS, KrampusRenderer::new);
		EntityRenderers.register(KrampusMod.ELF, ElfRenderer::new);
		EntityRenderers.register(KrampusMod.GIFT, c -> new PropRenderer<>(c, GIFT,
				gift -> "gift_" + new String[] {"red", "green", "blue"}[gift.color()], gift -> 1.0F));
		EntityRenderers.register(KrampusMod.SNOWBALL, c -> new PropRenderer<>(c, SNOWBALL,
				ball -> "giant_snowball", ball -> ball.size()));
		EntityRenderers.register(KrampusMod.ICICLE, c -> new PropRenderer<>(c, ICICLE,
				icicle -> "icicle", icicle -> 1.0F));
	}
}
