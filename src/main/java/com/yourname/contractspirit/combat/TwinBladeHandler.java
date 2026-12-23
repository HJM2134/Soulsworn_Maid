package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.block.ModBlocks;
import com.yourname.contractspirit.compat.ContractTooltipHandler;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Advancements;
import com.yourname.contractspirit.util.Msg;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class TwinBladeHandler {
   public static final String TWIN_KEY = "item.contract_spirit.twin_blade";
   public static final String K_SLOT = "cti_twin_slot";
   public static final String K_A = "cti_twin_a";
   public static final String K_B = "cti_twin_b";
   private static final String ROOT = "ContractTetra";
   private static final String K_ENCH = "Enchantments";
   private static final String SOUL_FORGE_ID = "contract_tetra_integ:soul_forge";

   private TwinBladeHandler() {
   }

   public static boolean isTwin(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         if (!"slashblade:slashblade".equals(ItemCompat.id(stack))) {
            return false;
         } else {
            CompoundTag tag = stack.getTag();
            return tag != null && tag.contains("bladeState", 10) ? "item.contract_spirit.twin_blade".equals(tag.getCompound("bladeState").getString("translationKey")) : false;
         }
      } else {
         return false;
      }
   }

   public static ItemStack findTwin(ServerPlayer player) {
      if (isTwin(player.getMainHandItem())) {
         return player.getMainHandItem();
      } else if (isTwin(player.getOffhandItem())) {
         return player.getOffhandItem();
      } else {
         for(ItemStack s : player.getInventory().items) {
            if (isTwin(s)) {
               return s;
            }
         }

         return ItemStack.EMPTY;
      }
   }

   private static int slotOf(CompoundTag tag) {
      return Math.max(0, Math.min(1, tag.getInt("cti_twin_slot")));
   }

   private static void save(ItemStack stack, int slot) {
      CompoundTag tag = stack.getOrCreateTag();
      CompoundTag snap = new CompoundTag();
      snap.put("ct", tag.getCompound("ContractTetra").copy());
      if (tag.contains("Enchantments", 9)) {
         snap.put("ench", tag.getList("Enchantments", 10).copy());
      }

      tag.put(slot == 0 ? "cti_twin_a" : "cti_twin_b", snap);
   }

   public static void switchSlot(ServerPlayer player) {
      if (player != null) {
         ItemStack twin = findTwin(player);
         if (twin.isEmpty()) {
            Msg.action(player, "message.contract_spirit.twin_need");
         } else {
            CompoundTag tag = twin.getOrCreateTag();
            int cur = slotOf(tag);
            int other = 1 - cur;
            save(twin, cur);
            CompoundTag otherSnap = tag.getCompound(other == 0 ? "cti_twin_a" : "cti_twin_b");
            if (otherSnap.contains("ct", 10) && otherSnap.getCompound("ct").getInt("spirit") >= 1) {
               tag.put("ContractTetra", otherSnap.getCompound("ct").copy());
               if (otherSnap.contains("ench", 9)) {
                  tag.put("Enchantments", otherSnap.getList("ench", 10).copy());
               } else {
                  tag.remove("Enchantments");
               }

               tag.putInt("cti_twin_slot", other);
               int lvl = tag.getCompound("ContractTetra").getInt("spirit");
               Msg.important(player, "message.contract_spirit.twin_switched", other + 1, lvl);
               Level var8 = player.level();
               if (var8 instanceof ServerLevel) {
                  ServerLevel sl = (ServerLevel)var8;
                  sl.playSound((Player)null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.4F);
                  sl.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + (double)1.0F, player.getZ(), 20, (double)0.5F, 0.6, (double)0.5F, 0.2);
               }

               Msg.sync(player);
            } else {
               Msg.important(player, "message.contract_spirit.twin_other_empty");
            }
         }
      }
   }

   private static boolean nearForge(ServerLevel level, BlockPos pos) {
      Block forge = (Block)ForgeRegistries.BLOCKS.getValue(new ResourceLocation("contract_tetra_integ:soul_forge"));
      if (forge == null) {
         return false;
      } else {
         for(BlockPos p : BlockPos.betweenClosed(pos.offset(-6, -3, -6), pos.offset(6, 3, 6))) {
            Block b = level.getBlockState(p).getBlock();
            if (b == forge || b == ModBlocks.SPIRIT_LECTERN.get()) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean tryAwakenSecond(ServerPlayer player, ItemStack twin, ItemStack core) {
      if (EternalBond.bonded(player)) {
         Msg.important(player, "message.contract_spirit.love_token_no_second");
         return true;
      } else {
         CompoundTag tag = twin.getOrCreateTag();
         int cur = slotOf(tag);
         if (tag.getCompound("ContractTetra").getInt("spirit") < 1) {
            return false;
         } else {
            int other = 1 - cur;
            CompoundTag otherSnap = tag.getCompound(other == 0 ? "cti_twin_a" : "cti_twin_b");
            if (otherSnap.contains("ct", 10) && otherSnap.getCompound("ct").getInt("spirit") >= 1) {
               Msg.important(player, "message.contract_spirit.twin_second_exists");
               return true;
            } else {
               long day = player.level().getDayTime() % 24000L;
               if (day >= 13000L && day <= 23000L) {
                  Level var10 = player.level();
                  if (var10 instanceof ServerLevel) {
                     ServerLevel sl = (ServerLevel)var10;
                     if (nearForge(sl, player.blockPosition())) {
                        save(twin, cur);
                        CompoundTag snap = new CompoundTag();
                        CompoundTag newCt = new CompoundTag();
                        newCt.putInt("spirit", 1);
                        snap.put("ct", newCt);
                        tag.put(other == 0 ? "cti_twin_a" : "cti_twin_b", snap);
                        if (!core.isEmpty()) {
                           core.shrink(1);
                        }

                        Msg.important(player, "message.contract_spirit.twin_second_awakened");
                        Advancements.award(player, "twin_blade");
                        Level var13 = player.level();
                        if (var13 instanceof ServerLevel) {
                           ServerLevel sl2 = (ServerLevel)var13;
                           sl2.playSound((Player)null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7F, 1.5F);
                           sl2.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + (double)1.0F, player.getZ(), 30, 0.6, 0.8, 0.6, 0.05);
                           sl2.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + (double)1.0F, player.getZ(), 20, (double)0.5F, 0.7, (double)0.5F, 0.05);
                        }

                        Msg.sync(player);
                        return true;
                     }
                  }

                  Msg.important(player, "message.contract_spirit.twin_need_forge");
                  return true;
               } else {
                  Msg.important(player, "message.contract_spirit.twin_need_night");
                  return true;
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTooltip(ItemTooltipEvent event) {
      ItemStack stack = event.getItemStack();
      if (isTwin(stack)) {
         CompoundTag tag = stack.getTag();
         if (tag != null) {
            int cur = slotOf(tag);
            int live = tag.getCompound("ContractTetra").getInt("spirit");
            int a = tag.getCompound("cti_twin_a").getCompound("ct").getInt("spirit");
            int b = tag.getCompound("cti_twin_b").getCompound("ct").getInt("spirit");
            if (cur == 0 && live > a) {
               a = live;
            }

            if (cur == 1 && live > b) {
               b = live;
            }

            if (!ContractTooltipHandler.detailRequested()) {
               event.getToolTip().add(Component.translatable("tooltip.contract_spirit.twin_compact", new Object[]{a > 0 ? "Lv." + a : "—", b > 0 ? "Lv." + b : "—"}).withStyle(ChatFormatting.LIGHT_PURPLE));
            } else {
               event.getToolTip().add(Component.translatable("tooltip.contract_spirit.twin_header").withStyle(ChatFormatting.LIGHT_PURPLE));
               event.getToolTip().add(Component.translatable("tooltip.contract_spirit.twin_slot_a", new Object[]{a > 0 ? "Lv." + a : "—"}).withStyle(cur == 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
               event.getToolTip().add(Component.translatable("tooltip.contract_spirit.twin_slot_b", new Object[]{b > 0 ? "Lv." + b : "—"}).withStyle(cur == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
               event.getToolTip().add(Component.translatable("tooltip.contract_spirit.twin_hint").withStyle(ChatFormatting.DARK_GRAY));
            }
         }
      }
   }
}
