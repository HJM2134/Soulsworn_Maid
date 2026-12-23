package com.yourname.contractspirit.combat.commands;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.combat.EmotionDynamics;
import com.yourname.contractspirit.combat.EternalBond;
import com.yourname.contractspirit.combat.ExtremeBladeHandler;
import com.yourname.contractspirit.combat.NamingSystem;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Advancements;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class BondNamingRitual {
   public static final String K_BOND = "bond_blade";
   public static final String K_WARMTH = "bond_warmth";
   public static final String K_LAST = "bond_last_seen";
   public static final String K_LAST_SHARE = "bond_last_share";
   public static final float OUTGOING = 1.08F;
   public static final float INCOMING = 0.9F;
   public static final int WARMTH_MAX = 100;
   public static final long LONELY_TICKS = 72000L;
   public static final long SHARE_COOLDOWN = 1200L;
   public static final int RITE_TICKS = 80;
   private static final Map<UUID, int[]> RITE = new HashMap();

   private BondNamingRitual() {
   }

   private static CompoundTag tetra(ItemStack stack, boolean create) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag tag = stack.getTag();
         if (tag == null) {
            if (!create) {
               return null;
            }

            tag = stack.getOrCreateTag();
         }

         if (!tag.contains("ContractTetra", 10)) {
            if (!create) {
               return null;
            }

            tag.put("ContractTetra", new CompoundTag());
         }

         return tag.getCompound("ContractTetra");
      } else {
         return null;
      }
   }

   private static boolean inRite(ItemStack stack, long now) {
      CompoundTag t = tetra(stack, false);
      return t != null && t.getLong("bond_rite_until") > now;
   }

   private static void beginRite(ItemStack stack, long until) {
      CompoundTag t = tetra(stack, true);
      if (t != null) {
         t.putLong("bond_rite_until", until);
      }
   }

   private static void clearRite(ItemStack stack) {
      CompoundTag t = tetra(stack, false);
      if (t != null) {
         t.remove("bond_rite_until");
      }
   }

   public static boolean isBondBlade(ItemStack stack) {
      CompoundTag t = tetra(stack, false);
      return t != null && t.getBoolean("bond_blade");
   }

   public static int warmth(ItemStack stack) {
      CompoundTag t = tetra(stack, false);
      return t == null ? 0 : Math.max(0, Math.min(100, t.getInt("bond_warmth")));
   }

   public static boolean eligible(ServerPlayer sp, ItemStack stack) {
      if (sp != null && stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         return cw != null && SpiritPresence.hasMaidInside(cw) && cw.getSpiritLevel() > 0
            && ExtremeBladeHandler.formOf(stack).isEmpty()
            && !ExtremeBladeHandler.normalTarget(stack).isEmpty();
      } else {
         return false;
      }
   }

   private static String blockReason(ServerPlayer sp, ItemStack stack, IContractWeapon cw) {
      if (cw == null || !SpiritPresence.hasMaidInside(cw)) {
         return "message.contract_spirit.forge.no_spirit";
      } else if (!ExtremeBladeHandler.formOf(stack).isEmpty()) {
         return "message.contract_spirit.bond_rite_already_form";
      } else {
         return "message.contract_spirit.bond_rite_need_v";
      }
   }

   public static boolean isInRitual(ServerPlayer sp) {
      return sp != null && RITE.containsKey(sp.getUUID());
   }

   public static boolean startRitual(ServerPlayer sp, ItemStack stack, BlockPos forgePos) {
      if (sp != null && stack != null && !stack.isEmpty() && forgePos != null) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         if (cw == null) {
            return false;
         } else {
            long now = sp.level().getGameTime();
            if (!isInRitual(sp) && !inRite(stack, now)) {
               if (!eligible(sp, stack)) {
                  Msg.action(sp, blockReason(sp, stack, cw));
                  return true;
               } else if (!nearForge(sp, forgePos)) {
                  return false;
               } else {
                  RITE.put(sp.getUUID(), new int[]{80, -1, forgePos.getX(), forgePos.getY(), forgePos.getZ()});
                  beginRite(stack, now + 100L);
                  sp.level().playSound((Player)null, forgePos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.6F, 1.2F);
                  Msg.important(sp, "message.contract_spirit.bond_rite_start", NamingSystem.displayComponent(stack));
                  return true;
               }
            } else {
               Msg.action(sp, "message.contract_spirit.bond_rite_busy");
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static boolean nearForge(ServerPlayer sp, BlockPos pos) {
      return Math.abs(sp.getX() - ((double)pos.getX() + (double)0.5F)) <= (double)8.0F && Math.abs(sp.getY() - (double)pos.getY()) <= (double)4.0F && Math.abs(sp.getZ() - ((double)pos.getZ() + (double)0.5F)) <= (double)8.0F;
   }

   public static void tickRitual(ServerPlayer sp) {
      if (sp != null) {
         int[] r = (int[])RITE.get(sp.getUUID());
         if (r != null) {
            ItemStack stack = sp.getMainHandItem();
            IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
            long now = sp.level().getGameTime();
            boolean holding = cw != null && ItemCompat.isContractBlade(stack) && inRite(stack, now);
            if (holding && nearForge(sp, new BlockPos(r[2], r[3], r[4]))) {
               int remaining = r[0]--;
               if (remaining <= 0) {
                  RITE.remove(sp.getUUID());
                  if (!eligible(sp, stack)) {
                     clearRite(stack);
                     Msg.action(sp, "message.contract_spirit.bond_rite_interrupted");
                  } else {
                     completeRitual(sp, stack, cw);
                  }
               } else {
                  int elapsed = 80 - remaining;
                  int stage = Math.min(3, elapsed / 20);
                  if (stage != r[1]) {
                     r[1] = stage;
                     stageFx(sp, stack, stage, elapsed);
                     sp.level().playSound((Player)null, sp.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.7F, 0.9F + (float)stage * 0.15F);
                     String var10000;
                     switch (stage) {
                        case 0 -> var10000 = "message.contract_spirit.bond_rite_stage1";
                        case 1 -> var10000 = "message.contract_spirit.bond_rite_stage2";
                        case 2 -> var10000 = "message.contract_spirit.bond_rite_stage3";
                        default -> var10000 = "message.contract_spirit.bond_rite_stage4";
                     }

                     String key = var10000;
                     Msg.action(sp, key, NamingSystem.displayComponent(stack));
                  }

                  if (now % 5L == 0L) {
                     Vec3 p = sp.position().add((double)0.0F, (double)1.0F, (double)0.0F);
                     sp.serverLevel().sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 6, 0.9, 0.6, 0.9, 0.01);
                     sp.serverLevel().sendParticles(ParticleTypes.HEART, p.x, p.y + 0.4, p.z, 1, 0.4, 0.3, 0.4, 0.01);
                  }

               }
            } else {
               interrupt(sp, stack, now);
            }
         }
      }
   }

   private static void stageFx(ServerPlayer sp, ItemStack stack, int stage, int elapsed) {
      ServerLevel level = sp.serverLevel();
      Vec3 p = sp.position().add((double)0.0F, 1.1, (double)0.0F);
      switch (stage) {
         case 0:
            Vec3 hand = sp.position().add(sp.getLookAngle().scale(0.6)).add((double)0.0F, (double)1.0F, (double)0.0F);
            level.sendParticles(ParticleTypes.HEART, hand.x, hand.y, hand.z, 8, (double)0.25F, (double)0.25F, (double)0.25F, 0.02);
            level.sendParticles(ParticleTypes.END_ROD, hand.x, hand.y, hand.z, 8, 0.2, 0.3, 0.2, 0.02);
            break;
         case 1:
            for(int i = 0; i < 16; ++i) {
               double ang = (double)i * Math.PI / (double)8.0F;
               level.sendParticles(ParticleTypes.ENCHANT, p.x + Math.cos(ang) * 1.1, p.y + 0.2, p.z + Math.sin(ang) * 1.1, 1, 0.05, 0.2, 0.05, 0.02);
            }
            break;
         case 2:
            double radius = Math.max(0.8, 2.2 - (double)(elapsed - 40) * 0.05);

            for(int i = 0; i < 12; ++i) {
               double ang = (double)i * Math.PI / (double)6.0F;
               level.sendParticles(ParticleTypes.END_ROD, p.x + Math.cos(ang) * radius, p.y + 0.3, p.z + Math.sin(ang) * radius, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
            }
            break;
         default:
            level.sendParticles(ParticleTypes.FLASH, p.x, p.y, p.z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.x, p.y, p.z, 24, 0.6, 0.8, 0.6, 0.3);
      }

   }

   private static void completeRitual(ServerPlayer sp, ItemStack stack, IContractWeapon cw) {
      long now = sp.level().getGameTime();
      clearRite(stack);
      CompoundTag t = tetra(stack, true);
      if (t != null) {
         String form = ExtremeBladeHandler.polarByNaming(sp, stack);
         if (!form.isEmpty()) {
            NamingSystem.update(sp, stack, true);
         }

         boolean bond = cw.isEternalBond();
         if (bond) {
            t.putBoolean("bond_blade", true);
            t.putInt("bond_warmth", Math.max(60, Math.min(100, t.getInt("bond_warmth"))));
            t.putLong("bond_last_seen", now);
            t.putLong("bond_last_share", 0L);
         }

         String disp = NamingSystem.display(stack);
         if (!disp.isEmpty()) {
            NamingSystem.applyHoverName(stack, disp);
         }

         ServerLevel level = sp.serverLevel();
         Vec3 p = sp.position().add((double)0.0F, (double)1.0F, (double)0.0F);
         level.sendParticles(ParticleTypes.FLASH, p.x, p.y, p.z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
         level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.x, p.y, p.z, 40, 0.8, (double)1.0F, 0.8, 0.35);
         level.playSound((Player)null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.1F);
         if (bond) {
            level.sendParticles(ParticleTypes.HEART, p.x, p.y, p.z, 16, 0.7, 0.6, 0.7, 0.05);
            level.playSound((Player)null, sp.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 1.0F);
            Advancements.award(sp, "bond_blade");
            Msg.important(sp, "message.contract_spirit.bond_rite_done_msg", NamingSystem.displayComponent(stack));
         } else if (form.isEmpty()) {
            Msg.action(sp, "message.contract_spirit.bond_rite_need_v");
         }

         Msg.sync(sp);
      }
   }

   public static void interrupt(ServerPlayer sp, ItemStack stack, long now) {
      if (sp != null) {
         RITE.remove(sp.getUUID());
         clearRite(stack);
         Msg.action(sp, "message.contract_spirit.bond_rite_interrupted");
      }
   }

   public static void onLogout(ServerPlayer sp) {
      if (sp != null) {
         RITE.remove(sp.getUUID());
         clearRite(sp.getMainHandItem());
      }

   }

   public static float outgoingMult(ItemStack stack) {
      if (!isBondBlade(stack)) {
         return 1.0F;
      } else {
         float m = 1.08F;
         int w = warmth(stack);
         if (w < 30) {
            m *= 0.94F;
         } else if (w >= 80) {
            m *= 1.05F;
         }

         if (NamingSystem.tier(stack) >= 3) {
            m *= 1.05F;
         }

         return m;
      }
   }

   public static float incomingMult(ItemStack stack) {
      if (!isBondBlade(stack)) {
         return 1.0F;
      } else {
         float m = 0.9F;
         int w = warmth(stack);
         if (w < 30) {
            m *= 1.06F;
         } else if (w >= 80) {
            m *= 0.94F;
         }

         return m;
      }
   }

   public static float shareAmount(IContractWeapon cw) {
      return cw != null && cw.isEternalBond() ? Math.max(1.0F, (float)cw.getSpiritLevel() * 0.5F) : 0.0F;
   }

   public static boolean shareReady(ItemStack stack, long now) {
      CompoundTag t = tetra(stack, false);
      long last = t == null ? 0L : t.getLong("bond_last_share");
      return last <= 0L || now - last > 1200L;
   }

   public static void markShare(ItemStack stack, long now) {
      CompoundTag t = tetra(stack, true);
      if (t != null) {
         t.putLong("bond_last_share", now);
      }

   }

   public static void tickBond(ServerPlayer sp, ItemStack stack, IContractWeapon cw, long now) {
      if (sp != null && isBondBlade(stack)) {
         CompoundTag t = tetra(stack, false);
         if (t != null) {
            long last = t.getLong("bond_last_seen");
            if (last <= 0L) {
               t.putLong("bond_last_seen", now);
            } else {
               long gap = now - last;
               if (gap > 72000L) {
                  int decay = (int)Math.min(100L, gap / 72000L);
                  t.putInt("bond_warmth", Math.max(0, t.getInt("bond_warmth") - decay));
               }

               t.putLong("bond_last_seen", now);
               if (now % 80L == 0L) {
                  boolean present = cw != null && SpiritPresence.hasMaidInside(cw);
                  if (present && t.getInt("bond_warmth") < 100) {
                     t.putInt("bond_warmth", Math.min(100, t.getInt("bond_warmth") + 2));
                  }

                  int w = t.getInt("bond_warmth");
                  if (present && w >= 80) {
                     float heal = 1.0F + (float)(cw.getSpiritLevel() - 1) * 0.25F;
                     sp.heal(heal);
                  } else if (present && w >= 30) {
                     sp.heal(0.5F);
                  }
               }

            }
         }
      }
   }

   public static void appendHoverText(ItemStack stack, List<Component> tooltip) {
      if (isBondBlade(stack)) {
         int tier = Math.max(0, Math.min(NamingSystem.TIER_KEYS.length - 1, NamingSystem.tier(stack)));
         tooltip.add(Component.translatable("tooltip.contract_spirit.bond_blade"));
         String var10001 = NamingSystem.TIER_KEYS[tier];
         tooltip.add(Component.translatable("tooltip.contract_spirit.bond_blade." + var10001));
         tooltip.add(Component.translatable("tooltip.contract_spirit.bond_blade_warmth", new Object[]{warmth(stack)}));
      }
   }
}
