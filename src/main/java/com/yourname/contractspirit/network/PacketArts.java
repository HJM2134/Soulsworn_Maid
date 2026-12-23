package com.yourname.contractspirit.network;

import com.yourname.contractspirit.combat.BladeArtsHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record PacketArts(Action action) {
   public static void encode(PacketArts msg, FriendlyByteBuf buf) {
      buf.writeEnum(msg.action);
   }

   public static PacketArts decode(FriendlyByteBuf buf) {
      return new PacketArts((Action)buf.readEnum(Action.class));
   }

   public static void handle(PacketArts msg, Supplier<NetworkEvent.Context> ctx) {
      ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
      if (player != null && player.isAlive() && !player.isSpectator() && msg.action == PacketArts.Action.ART) {
         BladeArtsHandler.cast(player);
      }

      ((NetworkEvent.Context)ctx.get()).setPacketHandled(true);
   }

   public static void sendToServer(Action action) {
      PacketHandler.CHANNEL.sendToServer(new PacketArts(action));
   }

   public static enum Action {
      ART;

      private Action() {
      }
   }
}
