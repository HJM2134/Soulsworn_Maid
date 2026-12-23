package com.yourname.contractspirit.sound;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
   public static final DeferredRegister<SoundEvent> REGISTRY;
   public static final RegistryObject<SoundEvent> UNION_START;
   public static final RegistryObject<SoundEvent> UNION_HEARTBEAT;
   public static final RegistryObject<SoundEvent> UNION_END;
   public static final RegistryObject<SoundEvent> AMBIENT_HUM;
   public static final RegistryObject<SoundEvent> BLADE_DRAW;
   public static final RegistryObject<SoundEvent> LIBERATION_RISE;
   public static final RegistryObject<SoundEvent> IMPRINT_CHIME;
   public static final RegistryObject<SoundEvent> GUARDIAN_GUARD;
   public static final RegistryObject<SoundEvent> FORM_BLADE;
   public static final RegistryObject<SoundEvent> FORM_MOON;
   public static final RegistryObject<SoundEvent> FORM_SOUL;

   private ModSounds() {
   }

   private static RegistryObject<SoundEvent> reg(String name) {
      return REGISTRY.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("contract_spirit", name)));
   }

   static {
      REGISTRY = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "contract_spirit");
      UNION_START = reg("union_start");
      UNION_HEARTBEAT = reg("union_heartbeat");
      UNION_END = reg("union_end");
      AMBIENT_HUM = reg("ambient_hum");
      BLADE_DRAW = reg("blade_draw");
      LIBERATION_RISE = reg("liberation_rise");
      IMPRINT_CHIME = reg("imprint_chime");
      GUARDIAN_GUARD = reg("guardian_guard");
      FORM_BLADE = reg("form_blade");
      FORM_MOON = reg("form_moon");
      FORM_SOUL = reg("form_soul");
   }
}
