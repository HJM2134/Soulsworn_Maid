package com.yourname.contractspirit.keybind;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;

public final class MaidSummonKeybind {
   public static final KeyMapping TOGGLE_SUMMON = new KeyMapping("key.contract_spirit.toggle_summon", 71, "key.categories.contract_spirit");
   public static final KeyMapping LIBERATE = new KeyMapping("key.contract_spirit.liberate", 86, "key.categories.contract_spirit");
   public static final KeyMapping TWIN_SWITCH = new KeyMapping("key.contract_spirit.twin_switch", 88, "key.categories.contract_spirit");
   public static final KeyMapping UNION = new KeyMapping("key.contract_spirit.union", 82, "key.categories.contract_spirit");
   public static final KeyMapping ARTS = new KeyMapping("key.contract_spirit.arts", 90, "key.categories.contract_spirit");

   private MaidSummonKeybind() {
   }

   public static void register(IEventBus modBus) {
      modBus.addListener(MaidSummonKeybind::onRegister);
   }

   private static void onRegister(RegisterKeyMappingsEvent event) {
      event.register(TOGGLE_SUMMON);
      event.register(LIBERATE);
      event.register(TWIN_SWITCH);
      event.register(UNION);
      event.register(ARTS);
   }
}
