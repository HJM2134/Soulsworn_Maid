package com.yourname.contractspirit.network;

import com.yourname.contractspirit.client.UnionClientLock;
import com.yourname.contractspirit.combat.UnionHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public class PacketUnion {
   public static final byte REQUEST = 0;
   public static final byte STATE_LOCKED = 1;
   public static final byte STATE_UNLOCKED = 2;
   private final byte state;

   public PacketUnion(byte state) {
      this.state = state;
   }

   public static void encode(PacketUnion msg, FriendlyByteBuf buf) {
      buf.writeByte(msg.state);
   }

   public static PacketUnion decode(FriendlyByteBuf buf) {
      return new PacketUnion(buf.readByte());
   }

   public static void handle(PacketUnion msg, Supplier<NetworkEvent.Context> ctx) {
      ((NetworkEvent.Context)ctx.get()).enqueueWork(() -> {
         if (msg.state == 0) {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player != null) {
               UnionHandler.request(player);
            }
         } else {
            boolean locked = msg.state == 1;
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> UnionClientLock.set(locked));
         }

      });
      ((NetworkEvent.Context)ctx.get()).setPacketHandled(true);
   }

   public static void sendToServer() {
      PacketHandler.CHANNEL.sendToServer(new PacketUnion((byte)0));
   }
}
