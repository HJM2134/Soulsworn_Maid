package com.yourname.contractspirit.capability;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class CapabilityAttachEvents {
   private static final ResourceLocation KEY = ResourceLocation.fromNamespaceAndPath("contract_spirit", "contract_weapon");

   private CapabilityAttachEvents() {
   }

   @SubscribeEvent
   public static void onAttachCapabilities(AttachCapabilitiesEvent<ItemStack> event) {
      ItemStack stack = (ItemStack)event.getObject();
      if (stack != null) {
         if (!event.getCapabilities().containsKey(KEY)) {
            ContractWeaponProvider provider = new ContractWeaponProvider(stack);
            event.addCapability(KEY, provider);
            Objects.requireNonNull(provider);
            event.addListener(provider::invalidate);
         }
      }
   }
}
