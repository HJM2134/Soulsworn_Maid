package com.yourname.contractspirit.item;

import com.yourname.contractspirit.combat.EmotionDynamics;
import com.yourname.contractspirit.util.Msg;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class EmotionLockItem extends Item {
   public EmotionLockItem(Item.Properties properties) {
      super(properties);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stone = player.getItemInHand(hand);
      if (level.isClientSide) {
         return InteractionResultHolder.success(stone);
      } else if (player instanceof ServerPlayer) {
         ServerPlayer sp = (ServerPlayer)player;
         ItemStack target = this.findTarget(sp, hand);
         if (target.isEmpty()) {
            Msg.important(sp, "message.contract_spirit.emotion_lock_no_target");
            return InteractionResultHolder.fail(stone);
         } else {
            boolean pinned = EmotionDynamics.isPinned(target);
            if (sp.isShiftKeyDown()) {
               if (!pinned) {
                  Msg.important(sp, "message.contract_spirit.emotion_unlock_none");
                  return InteractionResultHolder.success(stone);
               } else {
                  EmotionDynamics.setPinned(target, false);
                  Msg.important(sp, "message.contract_spirit.emotion_unlocked");
                  sp.level().playSound((Player)null, sp.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.6F, 1.2F);
                  return InteractionResultHolder.success(stone);
               }
            } else if (pinned) {
               Msg.important(sp, "message.contract_spirit.emotion_lock_already");
               return InteractionResultHolder.success(stone);
            } else {
               EmotionDynamics.setPinned(target, true);
               stone.shrink(1);
               Msg.important(sp, "message.contract_spirit.emotion_locked");
               sp.level().playSound((Player)null, sp.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.7F, 1.1F);
               sp.serverLevel().sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + (double)1.0F, sp.getZ(), 24, (double)0.5F, 0.6, (double)0.5F, 0.4);
               return InteractionResultHolder.success(stone);
            }
         }
      } else {
         return InteractionResultHolder.consume(stone);
      }
   }

   private ItemStack findTarget(ServerPlayer player, InteractionHand used) {
      ItemStack off = player.getOffhandItem();
      if (EmotionDynamics.isBlade(off)) {
         return off;
      } else if (used == InteractionHand.OFF_HAND && EmotionDynamics.isBlade(player.getMainHandItem())) {
         return player.getMainHandItem();
      } else {
         ItemStack best = ItemStack.EMPTY;
         int bestScore = -1;

         for(ItemStack s : player.getInventory().items) {
            if (EmotionDynamics.isBlade(s)) {
               int score = EmotionDynamics.totalProgress(s);
               if (score > bestScore) {
                  best = s;
                  bestScore = score;
               }
            }
         }

         return best;
      }
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("item.contract_spirit.emotion_lock.tooltip.1").withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable("item.contract_spirit.emotion_lock.tooltip.2").withStyle(ChatFormatting.DARK_AQUA));
      super.appendHoverText(stack, level, tooltip, flag);
   }
}
