package com.yourname.contractspirit.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
   public static final DeferredRegister<EntityType<?>> ENTITY_TYPES;
   public static final RegistryObject<EntityType<HatredBossEntity>> HATRED_BOSS;

   private ModEntities() {
   }

   public static void register(IEventBus modBus) {
      ENTITY_TYPES.register(modBus);
      modBus.addListener(ModEntities::onAttributes);
   }

   private static void onAttributes(EntityAttributeCreationEvent event) {
      event.put((EntityType)HATRED_BOSS.get(), HatredBossEntity.createAttributes().build());
   }

   static {
      ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "contract_spirit");
      HATRED_BOSS = ENTITY_TYPES.register("hatred_boss", () -> Builder.of(HatredBossEntity::new, MobCategory.MONSTER).sized(0.8F, 2.25F).clientTrackingRange(10).updateInterval(2).build("contract_spirit:hatred_boss"));
   }
}
