package com.yourname.contractspirit.network;

import com.yourname.contractspirit.block.SpiritBookMenu;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record PacketForgeAction(int action, int param) {
   public static void encode(PacketForgeAction msg, FriendlyByteBuf buf) {
      buf.writeVarInt(msg.action);
      buf.writeVarInt(msg.param);
   }

   public static PacketForgeAction decode(FriendlyByteBuf buf) {
      return new PacketForgeAction(buf.readVarInt(), buf.readVarInt());
   }

   public static void handle(PacketForgeAction msg, Supplier<NetworkEvent.Context> ctx) {
      NetworkEvent.Context context = ctx.get();
      ServerPlayer player = context.getSender();
      if (player != null && player.isAlive() && !player.isSpectator() && player.containerMenu instanceof SpiritBookMenu menu) {
         menu.handleAction(player, msg.action, msg.param);
      }

      context.setPacketHandled(true);
   }

   public static void sendToServer(int action, int param) {
      PacketHandler.CHANNEL.sendToServer(new PacketForgeAction(action, param));
   }
}
