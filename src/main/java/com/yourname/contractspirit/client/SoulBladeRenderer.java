package com.yourname.contractspirit.client;

import com.yourname.contractspirit.ContractSpirit;
import com.yourname.contractspirit.combat.SoulAppearance;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import mods.flammpfeil.slashblade.event.client.RenderOverrideEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class SoulBladeRenderer {
   private SoulBladeRenderer() {
   }

   @SubscribeEvent
   public static void onRenderOverride(RenderOverrideEvent event) {
      try {
         PolarBladeOrnaments.render(event);
      } catch (RuntimeException t) {
         ContractSpirit.LOGGER.warn("[contract_spirit] polar ornament render failed: {}", t.toString());
      }

      try {
         ItemStack stack = event.getStack();
         SoulAppearance.Spec spec = SoulAppearance.specOf(stack);
         if (spec == null) {
            return;
         }

         ResourceLocation rl = SoulTextureFactory.textureFor(spec, event.getOriginalTexture());
         if (rl == null) {
            return;
         }

         WavefrontObject remapped = SoulModelRemap.modelFor(spec.variant);
         if (remapped != null) {
            event.setModel(remapped);
         }

         event.setTexture(rl);
      } catch (Throwable t) {
         ContractSpirit.LOGGER.warn("[contract_spirit] soul blade render override failed: {}", t.toString());
      }

   }

   @SubscribeEvent
   public static void onClientTick(TickEvent.ClientTickEvent event) {
      if (event.phase == Phase.END) {
         try {
            SoulTextureFactory.tick();
         } catch (Throwable t) {
            ContractSpirit.LOGGER.warn("[contract_spirit] soul blade texture tick failed: {}", t.toString());
         }

      }
   }

   @SubscribeEvent
   public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
      SoulTextureFactory.clear();
      SoulModelRemap.clear();
      PolarBladeOrnaments.clear();
   }
}
