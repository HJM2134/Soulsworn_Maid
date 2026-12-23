package com.yourname.contractspirit.keybind;

import com.yourname.contractspirit.network.PacketArts;
import com.yourname.contractspirit.network.PacketLiberate;
import com.yourname.contractspirit.network.PacketToggleSummonMode;
import com.yourname.contractspirit.network.PacketTwinSwitch;
import com.yourname.contractspirit.network.PacketUnion;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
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
public final class MaidSummonKeyHandler {
   private MaidSummonKeyHandler() {
   }

   @SubscribeEvent
   public static void onClientTick(TickEvent.ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.screen == null) {
            while(MaidSummonKeybind.TOGGLE_SUMMON.consumeClick()) {
               PacketToggleSummonMode.sendToServer();
            }

            while(MaidSummonKeybind.LIBERATE.consumeClick()) {
               PacketLiberate.sendToServer();
            }

            while(MaidSummonKeybind.TWIN_SWITCH.consumeClick()) {
               PacketTwinSwitch.sendToServer();
            }

            while(MaidSummonKeybind.UNION.consumeClick()) {
               PacketUnion.sendToServer();
            }

            while(MaidSummonKeybind.ARTS.consumeClick()) {
               PacketArts.sendToServer(PacketArts.Action.ART);
            }

         }
      }
   }
}
