package com.yourname.contractspirit.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class SpiritEmberItem extends Item {
   public SpiritEmberItem(Item.Properties properties) {
      super(properties);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("item.contract_spirit.spirit_ember.tooltip.1").withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable("item.contract_spirit.spirit_ember.tooltip.2").withStyle(ChatFormatting.DARK_AQUA));
      super.appendHoverText(stack, level, tooltip, flag);
   }
}
