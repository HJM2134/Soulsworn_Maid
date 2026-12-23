package com.yourname.contractspirit.combat.special;

import com.yourname.contractspirit.compat.ItemCompat;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class SpecialEnchantTooltipHandler {
   private SpecialEnchantTooltipHandler() {
   }

   @SubscribeEvent
   public static void onItemTooltip(ItemTooltipEvent event) {
      ItemStack stack = event.getItemStack();
      if (stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         if (SpecialEnchantHandler.hasAny(stack)) {
            List<Component> tip = event.getToolTip();
            tip.add(Component.translatable("tooltip.contract_spirit.special_header").withStyle(ChatFormatting.DARK_RED));
            if (!SpecialEnchantHandler.effective(stack)) {
               tip.add(Component.translatable("tooltip.contract_spirit.special.effective_off").withStyle(ChatFormatting.DARK_GRAY));
            }

            long now = 0L;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
               now = mc.level.getGameTime();
            }

            for(String id : SpecialEnchantHandler.IDS) {
               if (SpecialEnchantHandler.has(stack, id)) {
                  tip.add(Component.translatable("enchantment.contract_spirit." + id).withStyle(ChatFormatting.RED).append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY)).append(Component.translatable("tooltip.contract_spirit.special." + id + ".desc").withStyle(ChatFormatting.GRAY)));
                  if (SpecialEnchantHandler.isPurified(stack, id)) {
                     tip.add(Component.literal("  ").append(Component.translatable("tooltip.contract_spirit.special_purified").withStyle(ChatFormatting.GREEN)));
                  } else if ("jing_yuan".equals(id)) {
                     long remaining = SpecialEnchantHandler.jingYuanShieldReadyAt(stack) - now;
                     if (remaining <= 0L) {
                        tip.add(Component.literal("  ").append(Component.translatable("tooltip.contract_spirit.special.jing_yuan.shield_ready").withStyle(ChatFormatting.AQUA)));
                     } else if (SpecialEnchantHandler.effective(stack)) {
                        long secs = (remaining + 19L) / 20L;
                        tip.add(Component.literal("  ").append(Component.translatable("tooltip.contract_spirit.special.jing_yuan.shield_cd", new Object[]{secs}).withStyle(ChatFormatting.GRAY)));
                     }
                  }
               }
            }

         }
      }
   }
}
