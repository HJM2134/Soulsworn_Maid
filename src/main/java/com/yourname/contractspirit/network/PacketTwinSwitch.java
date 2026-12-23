package com.yourname.contractspirit.network;

import com.yourname.contractspirit.combat.TwinBladeHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class PacketTwinSwitch {
   public PacketTwinSwitch() {
   }

   public static void encode(PacketTwinSwitch msg, FriendlyByteBuf buf) {
   }

   public static PacketTwinSwitch decode(FriendlyByteBuf buf) {
      return new PacketTwinSwitch();
   }

   public static void handle(PacketTwinSwitch msg, Supplier<NetworkEvent.Context> ctx) {
      ((NetworkEvent.Context)ctx.get()).enqueueWork(() -> {
         ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
         if (player != null) {
            TwinBladeHandler.switchSlot(player);
         }

      });
      ((NetworkEvent.Context)ctx.get()).setPacketHandled(true);
   }

   public static void sendToServer() {
      PacketHandler.CHANNEL.sendToServer(new PacketTwinSwitch());
   }
}
