package com.yourname.contractspirit.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.yourname.contractspirit.block.ModBlocks;
import com.yourname.contractspirit.combat.NamingSystem;
import com.yourname.contractspirit.combat.StoryDirector;
import com.yourname.contractspirit.combat.StoryJournal;
import com.yourname.contractspirit.combat.commands.BondNamingRitual;
import com.yourname.contractspirit.compat.ItemCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class ContractSpiritCommands {
   private ContractSpiritCommands() {
   }

   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
      dispatcher.register(Commands.literal("contractspirit")
         .then(Commands.literal("skip").executes((ctx) -> {
            ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
            StoryDirector.skip(player);
            return 1;
         }))
         .then(Commands.literal("story").executes((ctx) -> {
            ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
            ItemStack held = player.getMainHandItem();
            ((CommandSourceStack)ctx.getSource()).sendSystemMessage(Component.translatable("message.contract_spirit.command_story", new Object[]{StoryJournal.progressLine(held)}).withStyle(ChatFormatting.GRAY));
            return 1;
         }))
         .then(Commands.literal("name").then(Commands.argument("称呼", StringArgumentType.greedyString()).executes((ctx) -> {
            ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
            ItemStack held = player.getMainHandItem();
            String name = StringArgumentType.getString(ctx, "称呼");
            return NamingSystem.rename(player, held, name) ? 1 : 0;
         })))
         .then(Commands.literal("bond").executes((ctx) -> {
            ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
            CommandSourceStack src = (CommandSourceStack)ctx.getSource();
            ItemStack held = player.getMainHandItem();
            if (!held.isEmpty() && ItemCompat.isContractBlade(held)) {
               BlockPos forge = findForge(player);
               if (forge == null) {
                  src.sendSystemMessage(Component.translatable("message.contract_spirit.bond_rite_no_forge").withStyle(ChatFormatting.GRAY));
                  return 0;
               } else {
                  return BondNamingRitual.startRitual(player, held, forge) ? 1 : 0;
               }
            } else {
               src.sendSystemMessage(Component.translatable("message.contract_spirit.bond_rite_no_blade").withStyle(ChatFormatting.GRAY));
               return 0;
            }
         })));
   }

   private static BlockPos findForge(ServerPlayer player) {
      BlockPos origin = player.blockPosition();
      BlockPos min = origin.offset(-8, -4, -8);
      BlockPos max = origin.offset(8, 4, 8);
      BlockPos best = null;
      double bestSq = Double.MAX_VALUE;

      for(BlockPos pos : BlockPos.betweenClosed(min, max)) {
         if (player.level().getBlockState(pos).is((Block)ModBlocks.SPIRIT_LECTERN.get())) {
            double sq = pos.distSqr(origin);
            if (sq < bestSq) {
               bestSq = sq;
               best = pos.immutable();
            }
         }
      }

      return best;
   }
}
