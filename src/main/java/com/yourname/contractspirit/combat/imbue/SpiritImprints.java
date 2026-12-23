package com.yourname.contractspirit.combat.imbue;

import com.yourname.contractspirit.combat.EmotionDynamics;
import com.yourname.contractspirit.combat.GluttonyHandler;
import com.yourname.contractspirit.combat.MadBladeHandler;
import com.yourname.contractspirit.combat.TwinBladeHandler;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class SpiritImprints {
   public static final String IMPRINT_TAG = "ContractTetra";
   public static final String IMPRINT_KEY = "spirit_imprints";
   public static final String STATE_TAG = "CTImbue";
   public static final String COUNTER_TAG = "CTImbueCnt";
   public static final String BUFF_TAG = "CTImbueBuffs";
   public static final String KEPT_TAG = "CTImbueKept";
   public static final String LAST_HURT_TAG = "CTImbueLastHurt";
   public static final String LAST_HURT_TIME_TAG = "CTImbueLastHurtTime";
   public static final String RESPAWN_TAG = "CTImbueRespawn";

   private SpiritImprints() {
   }

   private static CompoundTag tetraRead(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && stack.getTag() != null) {
         CompoundTag root = stack.getTag();
         return !root.contains("ContractTetra", 10) ? new CompoundTag() : root.getCompound("ContractTetra");
      } else {
         return new CompoundTag();
      }
   }

   private static CompoundTag tetraWrite(ItemStack stack) {
      CompoundTag root = stack.getOrCreateTag();
      if (!root.contains("ContractTetra", 10)) {
         root.put("ContractTetra", new CompoundTag());
      }

      return root.getCompound("ContractTetra");
   }

   public static CompoundTag state(ItemStack stack) {
      CompoundTag root = stack.getOrCreateTag();
      if (!root.contains("CTImbue", 10)) {
         root.put("CTImbue", new CompoundTag());
      }

      return root.getCompound("CTImbue");
   }

   public static CompoundTag stateRead(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && stack.getTag() != null) {
         CompoundTag root = stack.getTag();
         return root.contains("CTImbue", 10) ? root.getCompound("CTImbue") : new CompoundTag();
      } else {
         return new CompoundTag();
      }
   }

   public static List<String> rawList(ItemStack stack) {
      List<String> out = new ArrayList();
      if (stack != null && !stack.isEmpty()) {
         ListTag list = tetraRead(stack).getList("spirit_imprints", 8);

         for(int i = 0; i < list.size(); ++i) {
            String s = list.getString(i);
            if (!s.isEmpty() && !out.contains(s)) {
               out.add(s);
            }
         }

         return out;
      } else {
         return out;
      }
   }

   public static List<SpiritImprint> list(ItemStack stack) {
      Set<SpiritImprint> set = new LinkedHashSet();

      for(String s : rawList(stack)) {
         SpiritImprint im = SpiritImprint.fromId(s);
         if (im != null) {
            set.add(im);
         }
      }

      List<SpiritImprint> out = new ArrayList();

      for(SpiritImprint im : SpiritImprint.values()) {
         if (set.contains(im)) {
            out.add(im);
         }
      }

      return out;
   }

   public static boolean has(ItemStack stack, SpiritImprint imprint) {
      return imprint != null && rawList(stack).contains(imprint.id());
   }

   public static boolean has(ItemStack stack, String id) {
      return id != null && !id.isEmpty() && rawList(stack).contains(id);
   }

   public static int branchCount(ItemStack stack) {
      return list(stack).size();
   }

   public static boolean canGrant(ItemStack stack, SpiritImprint imprint) {
      if (stack != null && !stack.isEmpty() && imprint != null) {
         if (has(stack, imprint)) {
            return false;
         } else {
            return branchCount(stack) < 4;
         }
      } else {
         return false;
      }
   }

   public static boolean grant(ItemStack stack, SpiritImprint imprint) {
      if (!canGrant(stack, imprint)) {
         return false;
      } else {
         CompoundTag t = tetraWrite(stack);
         ListTag list = t.getList("spirit_imprints", 8).copy();
         list.add(StringTag.valueOf(imprint.id()));
         t.put("spirit_imprints", list);
         return true;
      }
   }

   public static boolean grant(ItemStack stack, String id) {
      return grant(stack, SpiritImprint.fromId(id));
   }

   public static boolean meetsTier(ItemStack stack, SpiritImprint imprint) {
      if (imprint == null) {
         return false;
      } else if (imprint.isSpecial()) {
         return true;
      } else {
         int need = ImprintTuning.emotionLevelForTier(imprint.tier());
         return EmotionDynamics.levelOf(EmotionDynamics.progress(stack, imprint.emotion())) >= need;
      }
   }

   public static boolean isEntangled(ItemStack stack) {
      List<SpiritImprint> list = list(stack);

      for(SpiritImprint im : list) {
         SpiritImprint opp = im.opposite();
         if (opp != null && list.contains(opp)) {
            return true;
         }
      }

      return false;
   }

   public static float weight(ItemStack stack, SpiritImprint imprint) {
      if (imprint != null && imprint.opposite() != null) {
         return has(stack, imprint.opposite()) && has(stack, imprint) ? 0.5F : 1.0F;
      } else {
         return 1.0F;
      }
   }

   public static List<SpiritImprint> activeEffects(ItemStack stack) {
      return list(stack);
   }

   public static float outgoingMult(ItemStack stack, Player player, @Nullable Entity target) {
      if (stack != null && !stack.isEmpty() && player != null) {
         List<SpiritImprint> list = list(stack);
         if (list.isEmpty()) {
            return 1.0F;
         } else {
            float mult = 1.0F;
            boolean ally = allyNear(player);
            boolean low = lowHealth(player);
            boolean twin = TwinBladeHandler.isTwin(stack);
            boolean gluttony = GluttonyHandler.isGluttony(stack) && GluttonyHandler.satietyLevel(stack) >= 5;
            boolean mad = MadBladeHandler.isMad(stack);
            String lastHurt = player.getPersistentData().getString("CTImbueLastHurt");
            String targetUuid = target != null ? target.getUUID().toString() : "";

            for(SpiritImprint im : list) {
               float w = weight(stack, im);
               switch (im) {
                  case HONG_SHENG:
                     mult += w * 0.05F;
                     break;
                  case XIAN_HUAN:
                     mult += w * 0.05F;
                     break;
                  case XIAN_HUA:
                     mult += w * 0.05F;
                     break;
                  case YE_CAN:
                     if (buffActive(player, "ye_can")) {
                        mult += w * 0.08F;
                     }
                     break;
                  case TONG_PAO:
                     if (ally) {
                        mult += w * 0.07F;
                     }
                     break;
                  case ZHE_LIU:
                     if (atRecall(stack, player)) {
                        mult += w * 0.08F;
                     }
                     break;
                  case YAN_SHU:
                     if (buffActive(player, "yan_shu")) {
                        mult += w * 0.08F;
                     }
                     break;
                  case CHAN_SUO:
                     if (low) {
                        mult += w * 0.12F;
                     }
                     break;
                  case CAN_JIN:
                     if (low) {
                        mult += w * 0.15F;
                     }
                     break;
                  case HAN_MANG:
                     if (target instanceof LivingEntity) {
                        LivingEntity le = (LivingEntity)target;
                        if (le.getMaxHealth() >= 20.0F) {
                           mult += w * 0.12F;
                        }
                     }
                     break;
                  case MING_LING:
                     mult += w * 0.03F * (float)mingLingStacks(stack, player);
                     break;
                  case TAO_TIE:
                     if (gluttony) {
                        mult += w * 0.1F;
                     }
                     break;
                  case SHI_ZHU:
                     mult += w * 0.15F;
                     break;
                  case GU_FENG:
                     if (!lastHurt.isEmpty() && lastHurt.equals(targetUuid)) {
                        mult += w * 0.1F;
                     }

                     if (low) {
                        mult += w * 0.1F;
                     }
                     break;
                  case SHUANG_QI:
                     if (twin) {
                        mult += w * 0.08F;
                     }
                     break;
                  case DIAN_WEN:
                     if (mad) {
                        mult += w * (-0.1F + player.getRandom().nextFloat() * 0.35F);
                     }
                     break;
                  case LIE_BO:
                     mult += w * 0.08F;
               }
            }

            return Math.max(0.5F, mult);
         }
      } else {
         return 1.0F;
      }
   }

   public static float incomingMult(ItemStack stack, Player player, @Nullable DamageSource source) {
      if (stack != null && !stack.isEmpty() && player != null) {
         List<SpiritImprint> list = list(stack);
         if (list.isEmpty()) {
            return 1.0F;
         } else {
            float mult = 1.0F;
            boolean ally = allyNear(player);
            boolean twin = TwinBladeHandler.isTwin(stack);
            boolean combat = inCombat(player);

            for(SpiritImprint im : list) {
               float w = weight(stack, im);
               switch (im) {
                  case YE_CAN:
                     if (buffActive(player, "ye_can")) {
                        mult -= w * 0.08F;
                     }
                     break;
                  case TONG_PAO:
                     if (ally) {
                        mult -= w * 0.05F;
                     }
                  case ZHE_LIU:
                  case CHAN_SUO:
                  case CAN_JIN:
                  case HAN_MANG:
                  case MING_LING:
                  case TAO_TIE:
                  case SHI_ZHU:
                  case GU_FENG:
                  case DIAN_WEN:
                  case LIE_BO:
                  default:
                     break;
                  case YAN_SHU:
                     if (buffActive(player, "yan_shu")) {
                        mult -= w * 0.08F;
                     }
                     break;
                  case SHUANG_QI:
                     if (twin) {
                        mult -= w * 0.05F;
                     }
                     break;
                  case PAN_SHI:
                     if (player.isBlocking()) {
                        mult -= w * 0.1F;
                     }
                     break;
                  case GU_ZHI:
                     if (!ally) {
                        mult -= w * 0.1F;
                     }
                     break;
                  case PING_XI:
                     if (player.isCrouching()) {
                        mult -= w * 0.04F;
                     }
                     break;
                  case ZHE_CANG:
                     if (!combat) {
                        mult -= w * 0.04F;
                     }
               }
            }

            return Math.max(0.4F, Math.min(1.0F, mult));
         }
      } else {
         return 1.0F;
      }
   }

   public static float healBonus(ItemStack stack) {
      float mult = 1.0F;
      if (has(stack, SpiritImprint.WEN_QI)) {
         mult += 0.12F * weight(stack, SpiritImprint.WEN_QI);
      }

      if (has(stack, SpiritImprint.CAN_JIN)) {
         mult += 0.1F * weight(stack, SpiritImprint.CAN_JIN);
      }

      return mult;
   }

   public static float critBonus(ItemStack stack) {
      return !has(stack, SpiritImprint.HAN_MANG) ? 0.0F : 0.1F * weight(stack, SpiritImprint.HAN_MANG);
   }

   public static float cooldownMult(ItemStack stack) {
      if (!has(stack, SpiritImprint.XIAN_HUAN)) {
         return 1.0F;
      } else {
         float w = weight(stack, SpiritImprint.XIAN_HUAN);
         return 1.0F - 0.120000005F * w;
      }
   }

   public static int forgeTier(ItemStack stack) {
      return Math.max(0, Math.min(3, stateRead(stack).getInt("forge_tier")));
   }

   public static void setForgeTier(ItemStack stack, int tier) {
      state(stack).putInt("forge_tier", Math.max(0, Math.min(3, tier)));
   }

   public static boolean coreStable(ItemStack stack) {
      return stateRead(stack).getBoolean("core_stable");
   }

   public static void setCoreStable(ItemStack stack) {
      state(stack).putBoolean("core_stable", true);
   }

   public static float forgeOutgoingMult(ItemStack stack) {
      float mult = 1.0F + ImprintTuning.FORGE_TIER_PANEL[forgeTier(stack)];
      if (coreStable(stack)) {
         mult += 0.04F;
      }

      return mult;
   }

   public static int spiritLevel(ItemStack stack) {
      return Math.max(0, Math.min(5, tetraRead(stack).getInt("spirit")));
   }

   public static boolean buffActive(Player player, String id) {
      if (player == null) {
         return false;
      } else {
         CompoundTag pd = player.getPersistentData();
         if (!pd.contains("CTImbueBuffs", 10)) {
            return false;
         } else {
            return pd.getCompound("CTImbueBuffs").getLong(id) > player.level().getGameTime();
         }
      }
   }

   public static void setBuff(Player player, String id, int ticks) {
      if (player != null) {
         CompoundTag pd = player.getPersistentData();
         if (!pd.contains("CTImbueBuffs", 10)) {
            pd.put("CTImbueBuffs", new CompoundTag());
         }

         pd.getCompound("CTImbueBuffs").putLong(id, player.level().getGameTime() + (long)ticks);
      }
   }

   public static boolean lowHealth(Player player) {
      return player != null && player.getHealth() <= player.getMaxHealth() * 0.3F;
   }

   public static boolean allyNear(Player player) {
      if (player != null && !player.level().isClientSide) {
         return !player.level().getEntitiesOfClass(Player.class, player.getBoundingBox().inflate((double)12.0F), (o) -> o != player && o.isAlive() && !o.isSpectator()).isEmpty();
      } else {
         return false;
      }
   }

   public static void markHurt(Player player, @Nullable Entity attacker) {
      if (player != null) {
         CompoundTag pd = player.getPersistentData();
         pd.putString("CTImbueLastHurt", attacker != null ? attacker.getUUID().toString() : "");
         pd.putLong("CTImbueLastHurtTime", player.level().getGameTime());
      }
   }

   public static boolean inCombat(Player player) {
      if (player == null) {
         return false;
      } else {
         long t = player.getPersistentData().getLong("CTImbueLastHurtTime");
         return player.level().getGameTime() - t < 100L;
      }
   }

   public static void recordRecall(ItemStack stack, Player player) {
      if (stack != null && !stack.isEmpty() && player != null) {
         Level level = player.level();
         ResourceLocation dim = level.dimension().location();
         CompoundTag var10000 = state(stack);
         String var10002 = String.valueOf(dim);
         var10000.putString("recall", var10002 + "|" + player.getX() + "|" + player.getY() + "|" + player.getZ());
      }
   }

   public static boolean atRecall(ItemStack stack, Player player) {
      if (stack != null && !stack.isEmpty() && player != null) {
         String s = stateRead(stack).getString("recall");
         if (s.isEmpty()) {
            return false;
         } else {
            String[] parts = s.split("\\|");
            if (parts.length != 4) {
               return false;
            } else if (!player.level().dimension().location().toString().equals(parts[0])) {
               return false;
            } else {
               try {
                  double x = Double.parseDouble(parts[1]);
                  double y = Double.parseDouble(parts[2]);
                  double z = Double.parseDouble(parts[3]);
                  double dx = player.getX() - x;
                  double dy = player.getY() - y;
                  double dz = player.getZ() - z;
                  return dx * dx + dy * dy + dz * dz <= (double)144.0F;
               } catch (NumberFormatException var16) {
                  return false;
               }
            }
         }
      } else {
         return false;
      }
   }

   public static int mingLingStacks(ItemStack stack, Player player) {
      if (stack != null && player != null) {
         CompoundTag st = stateRead(stack);
         long until = st.getLong("ml_time");
         return player.level().getGameTime() > until ? 0 : Math.max(0, Math.min(5, st.getInt("ml_stacks")));
      } else {
         return 0;
      }
   }

   public static int bumpMingLing(ItemStack stack, Player player) {
      if (stack != null && !stack.isEmpty() && player != null) {
         CompoundTag st = state(stack);
         long now = player.level().getGameTime();
         int cur = now <= st.getLong("ml_time") ? st.getInt("ml_stacks") : 0;
         cur = Math.min(5, cur + 1);
         st.putInt("ml_stacks", cur);
         st.putLong("ml_time", now + 120L);
         return cur;
      } else {
         return 0;
      }
   }

   public static boolean repair(ItemStack stack, float fraction) {
      if (stack != null && !stack.isEmpty() && stack.isDamageableItem() && stack.isDamaged()) {
         int repair = Math.max(1, Math.round((float)stack.getMaxDamage() * fraction));
         stack.setDamageValue(Math.max(0, stack.getDamageValue() - repair));
         return true;
      } else {
         return false;
      }
   }

   public static int addProudSoul(ItemStack stack, int amount) {
      if (stack != null && !stack.isEmpty() && amount > 0) {
         CompoundTag root = stack.getOrCreateTag();
         if (!root.contains("bladeState", 10)) {
            return 0;
         } else {
            CompoundTag bs = root.getCompound("bladeState");
            int cur = bs.getInt("proudSoul");
            int next = Math.min(10000, cur + amount);
            bs.putInt("proudSoul", next);
            return next - cur;
         }
      } else {
         return 0;
      }
   }
}
