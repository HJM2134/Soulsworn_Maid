package com.yourname.contractspirit.item;

import com.yourname.contractspirit.combat.EmotionDynamics;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Msg;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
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

public class EmotionFixItem extends Item {
   private final Kind kind;
   public static final String FIX_KEY = "emotion_fix";

   public EmotionFixItem(Kind kind, Item.Properties properties) {
      super(properties);
      this.kind = kind;
   }

   public static List<String> kinds(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && stack.getTag() != null) {
         CompoundTag root = stack.getTag().getCompound("ContractTetra");
         ListTag list = root.getList("emotion_fix", 8);
         ArrayList<String> out = new ArrayList();

         for(int i = 0; i < list.size(); ++i) {
            out.add(list.getString(i));
         }

         return out;
      } else {
         return List.of();
      }
   }

   public static boolean has(ItemStack stack, Kind kind) {
      return kinds(stack).contains(kind.id);
   }

   public static double rateFactor(ItemStack stack, int idx, int delta) {
      if (stack != null && !stack.isEmpty() && stack.getTag() != null) {
         CompoundTag root = stack.getTag().getCompound("ContractTetra");
         ListTag list = root.getList("emotion_fix", 8);
         if (list.isEmpty()) {
            return (double)1.0F;
         } else {
            double m = (double)1.0F;
            boolean up = delta > 0;

            for(int i = 0; i < list.size(); ++i) {
               String k = list.getString(i);
               if (EmotionFixItem.Kind.BOND_KNOT.id.equals(k)) {
                  if (idx == 1 || idx == 3) {
                     m *= up ? (double)1.25F : (double)0.25F;
                  }
               } else if (EmotionFixItem.Kind.REJECT_CHAIN.id.equals(k)) {
                  if (idx == 4) {
                     m *= up ? (double)1.25F : (double)0.25F;
                  } else if (idx == 1 || idx == 3) {
                     m *= up ? (double)0.5F : (double)1.25F;
                  }
               } else if (EmotionFixItem.Kind.CALM_CHARM.id.equals(k)) {
                  if (idx == 5) {
                     m *= up ? (double)0.5F : (double)1.25F;
                  }
               } else if (EmotionFixItem.Kind.MEMORY_SHARD.id.equals(k)) {
                  if (idx == 1 && up) {
                     m *= 1.2;
                  }
               } else if (EmotionFixItem.Kind.OBSESSION_NAIL.id.equals(k) && idx == 2) {
                  m *= up ? 1.1 : (double)0.25F;
               }
            }

            return m;
         }
      } else {
         return (double)1.0F;
      }
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack item = player.getItemInHand(hand);
      if (level.isClientSide) {
         return InteractionResultHolder.success(item);
      } else if (player instanceof ServerPlayer) {
         ServerPlayer sp = (ServerPlayer)player;
         ItemStack target = this.findTarget(sp, hand);
         if (target.isEmpty()) {
            Msg.important(sp, "message.contract_spirit.emotion_fix_no_target");
            return InteractionResultHolder.fail(item);
         } else {
            CompoundTag root = target.getOrCreateTag().getCompound("ContractTetra");
            ListTag list = root.getList("emotion_fix", 8);
            if (list.contains(StringTag.valueOf(this.kind.id))) {
               Msg.important(sp, "message.contract_spirit.emotion_fix_already", Component.translatable("item.contract_spirit." + this.kind.id));
               return InteractionResultHolder.success(item);
            } else if (list.size() >= 2) {
               Msg.important(sp, "message.contract_spirit.emotion_fix_full");
               return InteractionResultHolder.success(item);
            } else {
               list.add(StringTag.valueOf(this.kind.id));
               root.put("emotion_fix", list);
               item.shrink(1);
               Msg.important(sp, "message.contract_spirit.emotion_fix_applied", Component.translatable("item.contract_spirit." + this.kind.id));
               sp.level().playSound((Player)null, sp.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6F, 1.2F);
               sp.serverLevel().sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + (double)1.0F, sp.getZ(), 18, (double)0.5F, 0.6, (double)0.5F, 0.4);
               return InteractionResultHolder.success(item);
            }
         }
      } else {
         return InteractionResultHolder.consume(item);
      }
   }

   private ItemStack findTarget(ServerPlayer player, InteractionHand used) {
      ItemStack off = player.getOffhandItem();
      if (ItemCompat.isContractBlade(off)) {
         return off;
      } else if (used == InteractionHand.OFF_HAND && ItemCompat.isContractBlade(player.getMainHandItem())) {
         return player.getMainHandItem();
      } else {
         ItemStack best = ItemStack.EMPTY;
         int bestScore = -1;

         for(ItemStack s : player.getInventory().items) {
            if (ItemCompat.isContractBlade(s)) {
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
      tooltip.add(Component.translatable("item.contract_spirit." + this.kind.id + ".tooltip.1").withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable("item.contract_spirit." + this.kind.id + ".tooltip.2").withStyle(ChatFormatting.DARK_AQUA));
      super.appendHoverText(stack, level, tooltip, flag);
   }

   public static enum Kind {
      BOND_KNOT("bond_knot"),
      REJECT_CHAIN("reject_chain"),
      CALM_CHARM("calm_charm"),
      MEMORY_SHARD("memory_shard"),
      OBSESSION_NAIL("obsession_nail");

      public final String id;

      private Kind(String id) {
         this.id = id;
      }

      public static Kind byId(String id) {
         for(Kind k : values()) {
            if (k.id.equals(id)) {
               return k;
            }
         }

         return null;
      }
   }
}
