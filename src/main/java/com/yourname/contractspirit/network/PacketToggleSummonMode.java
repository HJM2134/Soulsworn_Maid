package com.yourname.contractspirit.network;

import com.yourname.contractspirit.maid.MaidEntityManager;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class PacketToggleSummonMode {
   public PacketToggleSummonMode() {
   }

   public static void encode(PacketToggleSummonMode msg, FriendlyByteBuf buf) {
   }

   public static PacketToggleSummonMode decode(FriendlyByteBuf buf) {
      return new PacketToggleSummonMode();
   }

   public static void handle(PacketToggleSummonMode msg, Supplier<NetworkEvent.Context> ctx) {
      ((NetworkEvent.Context)ctx.get()).enqueueWork(() -> {
         ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
         if (player != null) {
            MaidEntityManager.cycleSummonMode(player);
         }

      });
      ((NetworkEvent.Context)ctx.get()).setPacketHandled(true);
   }

   public static void sendToServer() {
      PacketHandler.CHANNEL.sendToServer(new PacketToggleSummonMode());
   }
}
