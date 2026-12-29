package dev.krampus;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

public class KrampusMod implements ModInitializer {
	public static final String ID = "krampus";

	public static final EntityType<Krampus> KRAMPUS = register("krampus",
			EntityType.Builder.<Krampus>of(Krampus::new, MobCategory.MONSTER).sized(1.5F, 3.3F).clientTrackingRange(10));
	public static final EntityType<Elf> ELF = register("elf",
			EntityType.Builder.<Elf>of(Elf::new, MobCategory.MONSTER).sized(0.6F, 1.3F));
	public static final EntityType<Gift> GIFT = register("gift",
			EntityType.Builder.<Gift>of(Gift::new, MobCategory.MISC).sized(0.8F, 0.9F));
	public static final EntityType<GiantSnowball> SNOWBALL = register("giant_snowball",
			EntityType.Builder.<GiantSnowball>of(GiantSnowball::new, MobCategory.MISC).sized(1.0F, 1.0F).updateInterval(1));
	public static final EntityType<Icicle> ICICLE = register("icicle",
			EntityType.Builder.<Icicle>of(Icicle::new, MobCategory.MISC).sized(0.5F, 1.8F).updateInterval(1));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	@Override
	public void onInitialize() {
		FabricDefaultAttributeRegistry.register(KRAMPUS, Krampus.attributes());
		FabricDefaultAttributeRegistry.register(ELF, Elf.attributes());
	}
}
