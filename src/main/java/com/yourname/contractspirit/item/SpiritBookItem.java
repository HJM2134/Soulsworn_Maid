package com.yourname.contractspirit.item;

import com.yourname.contractspirit.block.SpiritBookMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 契灵书：手持右键只读翻阅契约刀的状态与记忆点；摆到栖灵书台上才能使用完整功能。
 */
public class SpiritBookItem extends Item {
   public SpiritBookItem(Properties properties) {
      super(properties);
   }

   @Override
   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.isClientSide) {
         level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.1F);
         SpiritBookMenu.openRead((ServerPlayer)player);
      }
      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
   }
}
