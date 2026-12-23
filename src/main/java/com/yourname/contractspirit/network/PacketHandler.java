package com.yourname.contractspirit.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class PacketHandler {
   private static final String PROTOCOL = "2";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath("contract_spirit", "main"), () -> "2", "2"::equals, "2"::equals);

   private PacketHandler() {
   }

   public static void register() {
      int id = 0;
      CHANNEL.messageBuilder(PacketToggleSummonMode.class, id++).encoder(PacketToggleSummonMode::encode).decoder(PacketToggleSummonMode::decode).consumerMainThread(PacketToggleSummonMode::handle).add();
      CHANNEL.messageBuilder(PacketLiberate.class, id++).encoder(PacketLiberate::encode).decoder(PacketLiberate::decode).consumerMainThread(PacketLiberate::handle).add();
      CHANNEL.messageBuilder(PacketTwinSwitch.class, id++).encoder(PacketTwinSwitch::encode).decoder(PacketTwinSwitch::decode).consumerMainThread(PacketTwinSwitch::handle).add();
      CHANNEL.messageBuilder(PacketUnion.class, id++).encoder(PacketUnion::encode).decoder(PacketUnion::decode).consumerMainThread(PacketUnion::handle).add();
      CHANNEL.messageBuilder(PacketArts.class, id++).encoder(PacketArts::encode).decoder(PacketArts::decode).consumerMainThread(PacketArts::handle).add();
      CHANNEL.messageBuilder(PacketForgeAction.class, id++).encoder(PacketForgeAction::encode).decoder(PacketForgeAction::decode).consumerMainThread(PacketForgeAction::handle).add();
   }
}
