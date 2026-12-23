package com.yourname.contractspirit.combat.arts;

import com.yourname.contractspirit.combat.GluttonyHandler;
import com.yourname.contractspirit.combat.UnionHandler;
import com.yourname.contractspirit.enchantment.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class ArtDurability {
   private ArtDurability() {
   }

   public static boolean repair(ItemStack stack, int amount) {
      if (stack != null && !stack.isEmpty() && amount > 0 && stack.isDamageableItem()) {
         int dmg = stack.getDamageValue();
         if (dmg <= 0) {
            return false;
         } else {
            stack.setDamageValue(Math.max(0, dmg - amount));
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean wear(ItemStack stack, int amount) {
      if (stack != null && !stack.isEmpty() && amount > 0 && stack.isDamageableItem()) {
         int dmg = stack.getDamageValue();
         int cap = stack.getMaxDamage() - 1;
         if (dmg >= cap) {
            return false;
         } else {
            stack.setDamageValue(Math.min(cap, dmg + amount));
            return true;
         }
      } else {
         return false;
      }
   }

   public static void onKill(ServerPlayer p, ItemStack stack, String form) {
      if (stack != null && !stack.isEmpty() && stack.isDamageableItem()) {
         int soul = UnionHandler.proudSoul(stack);
         if ("obsession".equals(form)) {
            int n = 1 + (p.getHealth() < p.getMaxHealth() * 0.4F ? 1 : 0);
            if (repair(stack, n)) {
               if (soul >= 1) {
                  UnionHandler.takeProudSoul(stack, 1);
               } else {
                  ArtFx.selfHurt(p, 0.5F);
               }
            }
         } else if ("slain".equals(form) && repair(stack, 1) && soul >= 2) {
            UnionHandler.takeProudSoul(stack, 2);
         }

      }
   }

   public static int maintain(ServerPlayer p, ItemStack stack, String form, boolean inCombat) {
      if (stack != null && !stack.isEmpty() && stack.isDamageableItem()) {
         long now = ArtState.now(p);
         CompoundTag d = p.getPersistentData();
         boolean holding = stack == p.getMainHandItem();
         double prog = ArtState.sbRatio(stack, form);
         if (form != null && !form.isEmpty()) {
            switch (form) {
               case "loyalty":
               {
                  double taken = d.getDouble("cti_art_dur_dmg");
                  d.putDouble("cti_art_dur_dmg", (double)0.0F);
                  int delta = 0;
                  if (holding && taken > (double)0.0F) {
                     delta += 1 + Math.min(3, (int)Math.round(taken / (double)10.0F));
                  }

                  if (now < d.getLong("cti_art_loy_until")) {
                     ++delta;
                  }

                  if (delta == 0 && holding && !inCombat) {
                     delta = 1;
                  }

                  return delta;
               }
               case "love":
               {
                  int delta = 0;
                  if (p.isSleeping()) {
                     delta = 2;
                  } else if (holding) {
                     delta = 1;
                  }

                  if (prog < (double)0.5F) {
                     delta /= 2;
                  }

                  return delta;
               }
               case "yearning":
               {
                  int delta = 0;
                  if (ArtState.nearMemory(p, stack)) {
                     delta = 2;
                  }

                  if (now < d.getLong("cti_art_year_hit_until")) {
                     ++delta;
                  }

                  return delta;
               }
               case "fear":
                  if (inCombat) {
                     return 0;
                  }

                  return 1 + (now < d.getLong("cti_art_fear_window_until") ? 1 : 0);
               case "dread":
                  if (inCombat) {
                     return p.getRandom().nextFloat() < 0.3F ? -1 : 0;
                  }

                  int light = p.level().getMaxLocalRawBrightness(p.blockPosition());
                  return light >= 8 && p.getRandom().nextFloat() < 0.6F ? 1 : 0;
               case "obsession":
               {
                  int delta = 0;
                  if (d.getInt("cti_art_soulguard") > 0 && now < d.getLong("cti_art_soulguard_expire")) {
                     delta = 1;
                  }

                  if (p.getHealth() < p.getMaxHealth() * 0.35F) {
                     --delta;
                  }

                  return delta;
               }
               case "joy":
               {
                  int delta = 0;
                  if (!inCombat && holding && p.getHealth() > p.getMaxHealth() * 0.6F && p.getFoodData().getFoodLevel() >= 12) {
                     delta = 1;
                  }

                  if (delta > 0 && prog < (double)0.5F && p.getRandom().nextBoolean()) {
                     delta = 0;
                  }

                  return delta;
               }
               case "twin":
                  boolean spare = ArtState.hasSpare(stack);
                  if (holding && spare) {
                     return 1;
                  } else {
                     if (!holding && !inCombat) {
                        return 1;
                     }

                     return 0;
                  }
               case "gluttony":
                  return ModEnchantments.level(ModEnchantments.HUNGER, stack) > 0 ? -1 : 0;
               case "mad":
                  boolean wild = prog > 0.6;
                  int span = wild ? 5 : 3;
                  return p.getRandom().nextInt(span) - (wild ? 2 : 1);
               case "supreme":
               {
                  int soul = UnionHandler.proudSoul(stack);
                  if (soul <= 0) {
                     return 0;
                  }

                  int delta = ArtEffects.domainActive(p, now) ? 4 : (inCombat ? 1 : 2);
                  if (delta > 0 && stack.getDamageValue() > stack.getMaxDamage() / 2 && soul >= 12) {
                     UnionHandler.takeProudSoul(stack, 10);
                     delta += 2;
                  }

                  return delta;
               }
               case "slain":
                  boolean night = !ArtState.isDay(p);
                  if (!night && !(p.getHealth() < p.getMaxHealth() * 0.4F)) {
                     return 0;
                  }

                  return p.getRandom().nextFloat() < 0.5F ? -1 : 0;
               default:
                  return 0;
            }
         } else {
            return p.isSleeping() ? 2 : 1;
         }
      } else {
         return 0;
      }
   }

   public static void onFed(ServerPlayer p, ItemStack stack) {
      int sat = GluttonyHandler.satietyLevel(stack);
      repair(stack, sat >= 6 ? 2 : 1);
   }
}
