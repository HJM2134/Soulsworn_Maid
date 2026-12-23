package com.yourname.contractspirit.item;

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

public class RitualScrollItem extends Item {
   public static final String READ_KEY = "cti_ritual_read";
   private final Scroll scroll;

   public RitualScrollItem(Scroll scroll, Item.Properties properties) {
      super(properties);
      this.scroll = scroll;
   }

   public Scroll scroll() {
      return this.scroll;
   }

   public static int readMask(Player player) {
      return player == null ? 0 : player.getPersistentData().getInt("cti_ritual_read");
   }

   public static boolean hasReadAll(Player player) {
      return (readMask(player) & 7) == 7;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide) {
         return InteractionResultHolder.success(stack);
      } else if (player instanceof ServerPlayer) {
         ServerPlayer sp = (ServerPlayer)player;
         int mask = readMask(sp);
         if ((mask & this.scroll.bit) != 0) {
            Msg.important(sp, "message.contract_spirit.scroll_already");
            return InteractionResultHolder.success(stack);
         } else {
            sp.getPersistentData().putInt("cti_ritual_read", mask | this.scroll.bit);
            Msg.important(sp, "message.contract_spirit.scroll_read." + this.scroll.key, Integer.bitCount(mask | this.scroll.bit));
            sp.level().playSound((Player)null, sp.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.7F, 1.35F);
            sp.serverLevel().sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + (double)1.0F, sp.getZ(), 18, 0.6, 0.7, 0.6, 0.6);
            return InteractionResultHolder.success(stack);
         }
      } else {
         return InteractionResultHolder.consume(stack);
      }
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("item.contract_spirit." + this.scrollItemKey() + ".tooltip.1").withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable("item.contract_spirit." + this.scrollItemKey() + ".tooltip.2").withStyle(ChatFormatting.DARK_AQUA));
      super.appendHoverText(stack, level, tooltip, flag);
   }

   private String scrollItemKey() {
      return "ritual_scroll_" + this.scroll.key;
   }

   public static enum Scroll {
      SOUL("soul", 1),
      HEART("heart", 2),
      OATH("oath", 4);

      public final String key;
      public final int bit;

      private Scroll(String key, int bit) {
         this.key = key;
         this.bit = bit;
      }
   }
}
