package com.yourname.contractspirit.network;

import com.yourname.contractspirit.combat.LiberationHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class PacketLiberate {
   public PacketLiberate() {
   }

   public static void encode(PacketLiberate msg, FriendlyByteBuf buf) {
   }

   public static PacketLiberate decode(FriendlyByteBuf buf) {
      return new PacketLiberate();
   }

   public static void handle(PacketLiberate msg, Supplier<NetworkEvent.Context> ctx) {
      ((NetworkEvent.Context)ctx.get()).enqueueWork(() -> {
         ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
         if (player != null) {
            LiberationHandler.activate(player);
         }

      });
      ((NetworkEvent.Context)ctx.get()).setPacketHandled(true);
   }

   public static void sendToServer() {
      PacketHandler.CHANNEL.sendToServer(new PacketLiberate());
   }
}
