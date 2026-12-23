package com.yourname.contractspirit.item;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.combat.EmotionEnchantHandler;
import com.yourname.contractspirit.combat.EternalBond;
import com.yourname.contractspirit.util.Advancements;
import com.yourname.contractspirit.util.Msg;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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

public class LoveTokenItem extends Item {
   public LoveTokenItem(Item.Properties properties) {
      super(properties);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack token = player.getItemInHand(hand);
      if (level.isClientSide) {
         return InteractionResultHolder.success(token);
      } else if (player instanceof ServerPlayer) {
         ServerPlayer sp = (ServerPlayer)player;
         if (EternalBond.bonded(sp)) {
            Msg.important(sp, "message.contract_spirit.love_token_already");
            return InteractionResultHolder.fail(token);
         } else {
            ItemStack blade = findBlade(sp);
            IContractWeapon cw = blade == null ? null : (IContractWeapon)ContractWeaponProvider.get(blade).resolve().orElse(null);
            if (cw != null && cw.hasInjectedSpirit() && EmotionEnchantHandler.lvl(blade, "love") >= 5) {
               EternalBond.markBond(sp, cw);
               token.shrink(1);
               Msg.important(sp, "message.contract_spirit.love_token_bound");
               Advancements.award(sp, "love_token");
               ServerLevel server = sp.serverLevel();
               server.sendParticles(ParticleTypes.HEART, sp.getX(), sp.getY() + 1.2, sp.getZ(), 24, (double)0.5F, (double)0.5F, (double)0.5F, 0.02);
               server.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + (double)1.0F, sp.getZ(), 16, 0.4, 0.6, 0.4, 0.03);
               server.playSound((Player)null, sp.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 1.1F);
               server.playSound((Player)null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.4F);
               return InteractionResultHolder.success(token);
            } else {
               Msg.important(sp, "message.contract_spirit.love_token_need");
               return InteractionResultHolder.fail(token);
            }
         }
      } else {
         return InteractionResultHolder.consume(token);
      }
   }

   private static ItemStack findBlade(ServerPlayer sp) {
      ItemStack main = sp.getMainHandItem();
      if (qualifies(main)) {
         return main;
      } else {
         ItemStack off = sp.getOffhandItem();
         if (qualifies(off)) {
            return off;
         } else {
            ItemStack best = null;
            int bestScore = -1;

            for(ItemStack s : sp.getInventory().items) {
               if (qualifies(s)) {
                  int score = EmotionEnchantHandler.lvl(s, "love") * 10 + s.getCount();
                  if (score > bestScore) {
                     bestScore = score;
                     best = s;
                  }
               }
            }

            return best;
         }
      }
   }

   private static boolean qualifies(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         return cw != null && cw.hasInjectedSpirit() && EmotionEnchantHandler.lvl(stack, "love") >= 5;
      } else {
         return false;
      }
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("tooltip.contract_spirit.love_token").withStyle(ChatFormatting.LIGHT_PURPLE));
   }
}
