package com.yourname.contractspirit.capability;

import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;

public final class CapabilityEvents {
   private CapabilityEvents() {
   }

   public static void registerCapabilities(RegisterCapabilitiesEvent event) {
      event.register(IContractWeapon.class);
   }
}
