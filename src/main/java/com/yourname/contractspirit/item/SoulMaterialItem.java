package com.yourname.contractspirit.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public class SoulMaterialItem extends Item {
   public SoulMaterialItem(Item.Properties properties) {
      super(properties);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable(baseKey(stack) + ".tooltip.1").withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable(baseKey(stack) + ".tooltip.2").withStyle(ChatFormatting.DARK_AQUA));
      super.appendHoverText(stack, level, tooltip, flag);
   }

   private static String baseKey(ItemStack stack) {
      ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
      String var10000 = key == null ? "contract_spirit.unknown" : key.getNamespace() + "." + key.getPath();
      return "item." + var10000;
   }
}
