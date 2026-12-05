package com.miniracer.registry;

import com.miniracer.MiniRacerMod;
import com.miniracer.entity.KartEntity;
import com.miniracer.entity.PitbikeEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    private ModEntities() {}

    public static final EntityType<KartEntity> KART = register("kart",
            EntityType.Builder.<KartEntity>of(KartEntity::new, MobCategory.MISC)
                    .sized(1.45f, 0.72f)
                    .clientTrackingRange(12)
                    .updateInterval(1));

    public static final EntityType<PitbikeEntity> PITBIKE = register("pitbike",
            EntityType.Builder.<PitbikeEntity>of(PitbikeEntity::new, MobCategory.MISC)
                    .sized(0.88f, 1.08f)
                    .clientTrackingRange(12)
                    .updateInterval(1));

    private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        Identifier id = MiniRacerMod.id(name);
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, id, builder.build(key));
    }

    public static void init() {}
}
