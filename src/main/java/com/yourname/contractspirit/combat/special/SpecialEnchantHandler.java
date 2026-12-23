package com.yourname.contractspirit.combat.special;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.capability.SummonMode;
import com.yourname.contractspirit.combat.EmotionDynamics;
import com.yourname.contractspirit.combat.EmotionEnchantHandler;
import com.yourname.contractspirit.combat.ExtremeBladeHandler;
import com.yourname.contractspirit.combat.GluttonyHandler;
import com.yourname.contractspirit.combat.MadBladeHandler;
import com.yourname.contractspirit.combat.SpiritBlessingHandler;
import com.yourname.contractspirit.combat.TwinBladeHandler;
import com.yourname.contractspirit.combat.UnionHandler;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.enchantment.ModEnchantments;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class SpecialEnchantHandler {
   public static final String XIANGSI = "xiangsi_bing";
   public static final String LI_CHOU = "li_chou";
   public static final String ZHI_NIAN = "zhi_nian_cheng_shang";
   public static final String YUAN_OU = "yuan_ou";
   public static final String SHI_XIN = "shi_xin";
   public static final String TONG_MING = "tong_ming";
   public static final String JI_HUN = "ji_hun_chan_ren";
   public static final String NIE_YUAN = "nie_yuan";
   public static final String JING_YUAN = "jing_yuan";
   public static final String[] IDS = new String[]{"xiangsi_bing", "li_chou", "zhi_nian_cheng_shang", "yuan_ou", "shi_xin", "tong_ming", "ji_hun_chan_ren", "nie_yuan", "jing_yuan"};
   private static final String SP_ROOT = "SpecialEnchants";
   private static final int MAX_SPECIAL = 2;
   private static final int EM_YEARNING = 0;
   private static final int EM_LOVE = 1;
   private static final int EM_OBSESSION = 2;
   private static final int EM_LOYALTY = 3;
   private static final int EM_HATRED = 4;
   private static final int EM_FEAR = 5;
   private static final long SEP_TICKS = 48000L;
   private static final int XIANGSI_HEAL_TICKS = 2400;
   private static final int XIANGSI_REUNION_TICKS = 12000;
   private static final int CALM_TICKS = 2400;
   private static final int XIANGSI_STUTTER_CD = 12000;
   private static final int DEATH_TRIGGER = 3;
   private static final int TONG_MING_SYNC_TRIGGER = 80;
   private static final int JI_HUN_HUNGRY_TRIGGER = 3;
   private static final int JI_HUN_STARVE_TICKS = 1200;
   private static final int JI_HUN_FED_TICKS = 2400;
   private static final float JI_HUN_DODGE_CHANCE = 0.15F;
   private static final long JI_HUN_DODGE_COOLDOWN = 100L;
   private static final String LI_CHOU_RETURN_OWNER = "cti_lichou_return_owner";
   private static final String LI_CHOU_RETURN_AT = "cti_lichou_return_at";
   private static final String LI_CHOU_RETURN_UNTIL = "cti_lichou_return_until";
   private static final long JING_YUAN_SHIELD_CD = 600L;
   private static final long JING_YUAN_SHIELD_CD_PURIFIED = 200L;
   private static final int JING_YUAN_WEAK_TICKS = 60;
   private static final int JING_YUAN_GUARD_TICKS = 2400;
   private static final float XIANGSI_PENALTY = 0.9F;
   private static final float XIANGSI_REUNION_MULT = 1.5F;
   private static final float XIANGSI_GROWTH_MULT = 1.2F;
   private static final float ZHI_NIAN_LOW_HP_MULT = 1.3F;
   private static final float GUARDIAN_THRESHOLD = 0.4F;
   private static final float YUAN_OU_MIN = 0.75F;
   private static final float YUAN_OU_SPAN = 0.5F;
   private static final float YUAN_OU_BACKLASH_CHANCE = 0.2F;
   private static final float SHI_XIN_SELF_HIT_CHANCE = 0.15F;
   private static final float SHI_XIN_WEAR_CHANCE = 0.5F;
   private static final float SHI_XIN_FLURRY_CHANCE = 0.2F;
   private static final int SHI_XIN_FLURRY_EXTRA = 2;
   private static final float SHI_XIN_FLURRY_MAX_BONUS = 0.5F;
   private static final float TONG_MING_DAMAGE_SHARE = 0.3F;
   private static final float TONG_MING_COMBO_MULT = 1.2F;
   private static final float TONG_MING_RESIDUAL_VULN = 1.1F;
   private static final float JI_HUN_MIN_MULT = 0.8F;
   private static final float JI_HUN_SPAN = 0.4F;
   private static final float NIE_YUAN_WEAR_CHANCE = 0.2F;
   private static final float NIE_YUAN_ART_PROC_BONUS = 0.15F;
   private static final int NIE_YUAN_ART_EXTRA_HITS = 1;
   private static final float JING_YUAN_PERCEPTION_BONUS = 0.3F;
   private static final String MARK_UNTIL = "cti_lichou_until";
   private static final String MARK_BY = "cti_lichou_by";
   private static final ThreadLocal<Boolean> INTERNAL_DAMAGE = ThreadLocal.withInitial(() -> Boolean.FALSE);
   public static final String K_YUANOU_TILT_HATRED = "cti_yuanou_tilt_hatred";

   private SpecialEnchantHandler() {
   }

   public static Enchantment enchantmentOf(String id) {
      if (id == null) {
         return null;
      } else {
         Enchantment var10000;
         switch (id) {
            case "xiangsi_bing" -> var10000 = (Enchantment)ModEnchantments.XIANGSI_BING.get();
            case "li_chou" -> var10000 = (Enchantment)ModEnchantments.LI_CHOU.get();
            case "zhi_nian_cheng_shang" -> var10000 = (Enchantment)ModEnchantments.ZHI_NIAN_CHENG_SHANG.get();
            case "yuan_ou" -> var10000 = (Enchantment)ModEnchantments.YUAN_OU.get();
            case "shi_xin" -> var10000 = (Enchantment)ModEnchantments.SHI_XIN.get();
            case "tong_ming" -> var10000 = (Enchantment)ModEnchantments.TONG_MING.get();
            case "ji_hun_chan_ren" -> var10000 = (Enchantment)ModEnchantments.JI_HUN_CHAN_REN.get();
            case "nie_yuan" -> var10000 = (Enchantment)ModEnchantments.NIE_YUAN.get();
            case "jing_yuan" -> var10000 = (Enchantment)ModEnchantments.JING_YUAN.get();
            default -> var10000 = null;
         }

         return var10000;
      }
   }

   public static int level(ItemStack stack, String id) {
      if (stack != null && !stack.isEmpty()) {
         Enchantment e = enchantmentOf(id);
         return e == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(e, stack);
      } else {
         return 0;
      }
   }

   public static boolean has(ItemStack stack, String id) {
      return level(stack, id) > 0;
   }

   public static boolean hasAny(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         for(String id : IDS) {
            if (has(stack, id)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static int countSpecial(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         int n = 0;

         for(String id : IDS) {
            if (has(stack, id)) {
               ++n;
            }
         }

         return n;
      } else {
         return 0;
      }
   }

   public static int maxSpecial() {
      return 2;
   }

   public static boolean effective(ItemStack stack) {
      return stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack) ? SpiritPresence.hasMaidInside(stack) : false;
   }

   public static boolean active(ItemStack stack) {
      return effective(stack);
   }

   public static boolean companionPresent(ServerPlayer player, IContractWeapon cw) {
      if (player != null && cw != null) {
         return SpiritBlessingHandler.isBoundMaidPresent(player, cw) || cw.getSummonMode() == SummonMode.SHADOW_COATTACK;
      } else {
         return false;
      }
   }

   public static boolean highCompanion(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         int love = emotionLevel(stack, 1);
         int loyalty = emotionLevel(stack, 3);
         if (love < 4 && loyalty < 4) {
            IContractWeapon cw = cwOf(stack);
            return cw != null && cw.isEternalBond();
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   public static int emotionLevel(ItemStack stack, int idx) {
      return stack != null && !stack.isEmpty() ? EmotionDynamics.levelOf(EmotionDynamics.progress(stack, idx)) : 0;
   }

   public static boolean isPurified(ItemStack stack, String id) {
      CompoundTag s = subRead(stack, id);
      return s != null && s.getBoolean("purified");
   }

   static IContractWeapon cwOf(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         return !ItemCompat.isContractBlade(stack) ? null : (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
      } else {
         return null;
      }
   }

   public static String checkMutualExclusion(ServerPlayer player, ItemStack stack, String id) {
      if (stack != null && !stack.isEmpty()) {
         int love = emotionLevel(stack, 1);
         int loyalty = emotionLevel(stack, 3);
         switch (id) {
            case "xiangsi_bing":
            case "li_chou":
               if (highCompanion(stack)) {
                  return "high_companion";
               }

               if (has(stack, "xiangsi_bing") || has(stack, "li_chou")) {
                  return "yearning_pair";
               }

               if (has(stack, "yuan_ou")) {
                  return "yuan_ou";
               }
               break;
            case "yuan_ou":
               if (has(stack, "xiangsi_bing") || has(stack, "li_chou")) {
                  return "yearning_pair";
               }
               break;
            case "shi_xin":
               if (love >= 4 && loyalty >= 4) {
                  return "high_love_loyalty";
               }
               break;
            case "tong_ming":
               if (!TwinBladeHandler.isTwin(stack)) {
                  return "not_twin";
               }
         }

         return null;
      } else {
         return "empty";
      }
   }

   public static boolean grant(Player player, ItemStack stack, String id) {
      return grant(player, stack, id, "world");
   }

   public static boolean grant(Player player, ItemStack stack, String id, String source) {
      Enchantment e = enchantmentOf(id);
      if (e != null && stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         if (has(stack, id)) {
            return false;
         } else if (countSpecial(stack) >= 2) {
            return false;
         } else {
            if (player != null) {
               if (player.level().isClientSide) {
                  return false;
               }

               if (!(player instanceof ServerPlayer)) {
                  return false;
               }

               ServerPlayer sp = (ServerPlayer)player;
               if (checkMutualExclusion(sp, stack, id) != null) {
                  return false;
               }
            }

            Map<Enchantment, Integer> map = EnchantmentHelper.getEnchantments(stack);
            map.put(e, 1);
            EnchantmentHelper.setEnchantments(map, stack);
            CompoundTag sp = spTag(stack, true);
            sp.putLong("granted_" + id, player != null ? player.level().getGameTime() : 0L);
            sp.putString("source_" + id, source == null ? "world" : source);
            if (!sp.contains(id, 10)) {
               sp.put(id, new CompoundTag());
            }

            if (player != null) {
               Msg.important(player, "message.contract_spirit.special.gain." + id);
               fx(player, ParticleTypes.SOUL_FIRE_FLAME, 14, 0.45);
               playSound(player, SoundEvents.ENCHANTMENT_TABLE_USE, 0.7F, 0.8F);
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean remove(Player player, ItemStack stack, String id, String reason, boolean notify) {
      if (stack != null && !stack.isEmpty() && has(stack, id)) {
         Enchantment e = enchantmentOf(id);
         if (e == null) {
            return false;
         } else {
            Map<Enchantment, Integer> map = EnchantmentHelper.getEnchantments(stack);
            map.remove(e);
            EnchantmentHelper.setEnchantments(map, stack);
            CompoundTag sp = spTag(stack, false);
            if (sp != null) {
               sp.remove("granted_" + id);
               sp.remove("source_" + id);
               sp.remove(id);
               sp.putString("fade_reason_" + id, reason == null ? "" : reason);
            }

            if (notify && player != null && !player.level().isClientSide) {
               Msg.important(player, "message.contract_spirit.special.fade." + id);
               fx(player, ParticleTypes.SMOKE, 10, 0.35);
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public static float yearningGrowthMult(ItemStack stack) {
      return effective(stack) && has(stack, "xiangsi_bing") ? 1.2F : 1.0F;
   }

   public static float artProcBonus(ItemStack stack) {
      return effective(stack) && has(stack, "nie_yuan") ? 0.15F : 0.0F;
   }

   public static int artExtraHits(ItemStack stack) {
      return effective(stack) && has(stack, "nie_yuan") ? 1 : 0;
   }

   public static float flurryChance(ItemStack stack) {
      return effective(stack) && has(stack, "shi_xin") ? 0.2F : 0.0F;
   }

   public static int flurryExtraSlashes(ItemStack stack) {
      return effective(stack) && has(stack, "shi_xin") ? 2 : 0;
   }

   public static float flurryMaxBonus(ItemStack stack) {
      return effective(stack) && has(stack, "shi_xin") ? 0.5F : 0.0F;
   }

   public static float guardianThreshold(ItemStack stack) {
      return effective(stack) && has(stack, "zhi_nian_cheng_shang") ? 0.4F : 1.01F;
   }

   public static int twinStaggerTicks(ItemStack stack) {
      return effective(stack) && has(stack, "tong_ming") ? 0 : 100;
   }

   public static void onTwinSwitchPenalty(ServerPlayer player, ItemStack stack) {
      if (player != null && stack != null && !stack.isEmpty()) {
         if (has(stack, "tong_ming") && twinResidualWing(stack)) {
            stack.hurtAndBreak(1, player, (p) -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
         }

      }
   }

   public static float perceptionBonus(ItemStack stack) {
      if (effective(stack) && has(stack, "jing_yuan")) {
         IContractWeapon cw = cwOf(stack);
         return cw == null || cw.getSummonMode() != SummonMode.SHADOW_COATTACK || cw.isRealMaidOut() || cw.isUnionActive() || !isPurified(stack, "jing_yuan") && UnionHandler.proudSoul(stack) <= 0 ? 0.0F : 0.3F;
      } else {
         return 0.0F;
      }
   }

   public static boolean switchBlocked(ServerPlayer player, ItemStack stack) {
      if (player != null && effective(stack) && has(stack, "xiangsi_bing")) {
         return player.getRandom().nextFloat() < 0.35F;
      } else {
         return false;
      }
   }

   public static boolean blockCalming(ItemStack stack) {
      return effective(stack) && has(stack, "shi_xin");
   }

   public static void onForcedSeparation(ServerPlayer player, ItemStack stack) {
      if (player != null && stack != null && !stack.isEmpty() && !player.level().isClientSide) {
         CompoundTag ys = sub(stack, "xiangsi_bing", true);
         ys.putLong("last_present", player.level().getGameTime());
         CompoundTag lc = sub(stack, "li_chou", true);
         lc.putBoolean("was_present", true);
      }
   }

   public static void noteResidualSoul(ItemStack stack, int count) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag s = sub(stack, "nie_yuan", true);
         s.putInt("residual_souls", Math.max(0, count));
      }
   }

   public static int residualSouls(ItemStack stack) {
      CompoundTag s = subRead(stack, "nie_yuan");
      if (s != null && s.contains("residual_souls")) {
         return Math.max(0, s.getInt("residual_souls"));
      } else {
         IContractWeapon cw = cwOf(stack);
         if (cw == null) {
            return 0;
         } else {
            int branch = 0;

            for(String imp : cw.getSpiritImprints()) {
               if (imp != null && !imp.isEmpty() && !imp.equals("blade_dance") && !imp.equals("moon_watch") && !imp.equals("soul_mercy")) {
                  ++branch;
               }
            }

            return Math.min(3, branch / 4);
         }
      }
   }

   public static int madnessValue(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag tag = stack.getTag();
         if (tag != null) {
            CompoundTag tetra = tag.getCompound("ContractTetra");
            if (tetra.contains("madness_value")) {
               return Math.max(0, Math.min(100, tetra.getInt("madness_value")));
            }
         }

         int obs = EmotionDynamics.progress(stack, 2);
         int hatred = EmotionDynamics.progress(stack, 4);
         int fear = EmotionDynamics.progress(stack, 5);
         return Math.max(0, Math.min(100, Math.max(obs, Math.max(hatred, fear)) * 100 / 220));
      } else {
         return 0;
      }
   }

   public static void setMadnessValue(ItemStack stack, int value) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag tag = stack.getOrCreateTag();
         if (!tag.contains("ContractTetra", 10)) {
            tag.put("ContractTetra", new CompoundTag());
         }

         tag.getCompound("ContractTetra").putInt("madness_value", Math.max(0, Math.min(100, value)));
      }
   }

   public static void addMadness(ItemStack stack, int delta) {
      if (stack != null && !stack.isEmpty()) {
         setMadnessValue(stack, madnessValue(stack) + delta);
      }
   }

   public static boolean twinResidualWing(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag tag = stack.getTag();
         if (tag == null) {
            return false;
         } else {
            CompoundTag t = tag.getCompound("twin_blade");
            if (!t.contains("wing_state")) {
               return false;
            } else {
               String w = t.getString("wing_state");
               return !w.isEmpty() && !"none".equals(w) && !"intact".equals(w);
            }
         }
      } else {
         return false;
      }
   }

   public static void setTwinResidualWing(ItemStack stack, String wingState) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag tag = stack.getOrCreateTag();
         if (!tag.contains("twin_blade", 10)) {
            tag.put("twin_blade", new CompoundTag());
         }

         tag.getCompound("twin_blade").putString("wing_state", wingState == null ? "none" : wingState);
      }
   }

   public static long jingYuanShieldReadyAt(ItemStack stack) {
      CompoundTag s = subRead(stack, "jing_yuan");
      return s == null ? 0L : s.getLong("shield_cd");
   }

   @SubscribeEvent
   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player var2 = event.player;
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (player.isAlive() && !player.isSpectator()) {
               long now = player.level().getGameTime();
               if (player.tickCount % 10 == 0 && now < player.getPersistentData().getLong("cti_lichou_return_until")) {
                  returnDroppedBlades(player, now);
               }

               ItemStack stack = player.getMainHandItem();
               if (!stack.isEmpty() && effective(stack)) {
                  IContractWeapon cw = cwOf(stack);
                  if (cw != null) {
                     long day = player.level().getDayTime() / 24000L;
                     tickXiangsi(player, stack, cw, now);
                     tickLiChou(player, stack, cw, now, day);
                     tickZhiNian(player, stack, cw, now);
                     tickYuanOu(player, stack, now);
                     tickShiXin(player, stack, now);
                     tickTongMing(player, stack, now);
                     tickJiHun(player, stack, now);
                     tickNieYuan(player, stack, cw, now);
                     tickJingYuan(player, stack, cw, now);
                  }
               }
            }
         }
      }
   }

   private static void tickXiangsi(ServerPlayer player, ItemStack stack, IContractWeapon cw, long now) {
      boolean hold = has(stack, "xiangsi_bing");
      if (hold || cw.getSpiritLevel() >= 4) {
         CompoundTag s = sub(stack, "xiangsi_bing", true);
         boolean present = companionPresent(player, cw);
         if (present) {
            if (now - s.getLong("last_present") > 1L) {
               s.putInt("present_ticks", 0);
               s.putBoolean("soothed", false);
            }

            s.putLong("last_present", now);
         } else if (!s.contains("last_present")) {
            s.putLong("last_present", now);
         }

         if (!hold) {
            if (!present && cw.getSpiritLevel() >= 4 && now - s.getLong("last_present") >= 48000L && countSpecial(stack) < 2 && checkMutualExclusion(player, stack, "xiangsi_bing") == null && grant(player, stack, "xiangsi_bing", "long_separation")) {
               CompoundTag n = sub(stack, "xiangsi_bing", true);
               n.putBoolean("was_away", true);
               n.putLong("last_present", now - 48000L);
            }

         } else if (present) {
            if (s.getBoolean("was_away")) {
               s.putBoolean("reunion_ready", true);
               s.putBoolean("was_away", false);
               Msg.important(player, "message.contract_spirit.special.xiangsi.reunion_ready");
            }

            int presentTicks = s.getInt("present_ticks") + 1;
            s.putInt("present_ticks", presentTicks);
            s.putBoolean("soothed", presentTicks >= 2400);
            if (presentTicks >= 12000) {
               remove(player, stack, "xiangsi_bing", "reunion_complete", false);
               spTag(stack, true).putBoolean("reunion_blessing", true);
               Msg.important(player, "message.contract_spirit.special.xiangsi.fade");
               fx(player, ParticleTypes.HEART, 12, (double)0.5F);
            }

         } else {
            if (!s.getBoolean("was_away")) {
               s.putBoolean("was_away", true);
               s.putBoolean("soothed", false);
               s.putInt("present_ticks", 0);
            }

            if (now >= s.getLong("next_stutter")) {
               s.putLong("next_stutter", now + 300L + (long)player.getRandom().nextInt(500));
               if (player.getRandom().nextFloat() < 0.25F) {
                  player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, false, false, false));
                  Msg.action(player, "message.contract_spirit.special.xiangsi.stutter");
               }
            }

         }
      }
   }

   private static void tickLiChou(ServerPlayer player, ItemStack stack, IContractWeapon cw, long now, long day) {
      CompoundTag s = sub(stack, "li_chou", true);
      boolean present = companionPresent(player, cw);
      boolean wasPresent = s.getBoolean("was_present");
      s.putBoolean("was_present", present);
      if (!present) {
         if (wasPresent) {
            s.putInt("sep_count", s.getInt("sep_count") + 1);
            s.putLong("sep_start", now);
            s.putLong("last_day", day);
            if (!has(stack, "li_chou") && hasFourPersonalities(stack) && countSpecial(stack) < 2 && checkMutualExclusion(player, stack, "li_chou") == null) {
               grant(player, stack, "li_chou", "forced_separation");
            }
         }

         if (has(stack, "li_chou")) {
            if (cw.getSummonMode() == SummonMode.SHADOW_COATTACK) {
               cw.setSummonMode(SummonMode.OFF);
               notifyRate(player, stack, "li_chou", "silent", now, 200L, "message.contract_spirit.special.li_chou.silent");
            }

            if (day > s.getLong("last_day")) {
               s.putLong("last_day", day);
               EmotionDynamics.adjust(player, stack, 1, -5);
               EmotionDynamics.adjust(player, stack, 3, -5);
            }

            if (s.getInt("sep_count") >= 2 && cw.getSpiritLevel() >= 4 && now - s.getLong("sep_start") >= 48000L && countSpecial(stack) <= 2) {
               remove(player, stack, "li_chou", "escalated", false);
               if (grant(player, stack, "xiangsi_bing", "repeated_separation")) {
                  CompoundTag n = sub(stack, "xiangsi_bing", true);
                  n.putBoolean("was_away", true);
                  n.putLong("last_present", now - 48000L);
               }
            }

         }
      } else {
         s.putInt("present_ticks", s.getInt("present_ticks") + 1);
         if ((wasPresent || s.getInt("present_ticks") > 20) && has(stack, "li_chou")) {
            remove(player, stack, "li_chou", "reunion", true);
         }

      }
   }

   private static void tickZhiNian(ServerPlayer player, ItemStack stack, IContractWeapon cw, long now) {
      if (!has(stack, "zhi_nian_cheng_shang")) {
         if (emotionLevel(stack, 2) >= 4) {
            CompoundTag s = sub(stack, "zhi_nian_cheng_shang", true);
            if (s.getInt("deaths") >= 3 && countSpecial(stack) < 2 && checkMutualExclusion(player, stack, "zhi_nian_cheng_shang") == null && grant(player, stack, "zhi_nian_cheng_shang", "obsession_death")) {
               sub(stack, "zhi_nian_cheng_shang", true).putBoolean("purified", false);
            }

         }
      } else {
         CompoundTag s = sub(stack, "zhi_nian_cheng_shang", true);
         boolean calm = (cw.getTrialMask() & 2) != 0 && emotionLevel(stack, 1) >= 3 && emotionLevel(stack, 3) >= 3 && !MadBladeHandler.isMad(stack);
         if (calm) {
            s.putInt("calm_ticks", s.getInt("calm_ticks") + 1);
            if (s.getInt("calm_ticks") >= 2400) {
               remove(player, stack, "zhi_nian_cheng_shang", "soothed", true);
            }
         } else {
            s.putInt("calm_ticks", 0);
         }

      }
   }

   private static void tickYuanOu(ServerPlayer player, ItemStack stack, long now) {
      int love = emotionLevel(stack, 1);
      int hatred = emotionLevel(stack, 4);
      int loyalty = emotionLevel(stack, 3);
      if (!has(stack, "yuan_ou")) {
         if (love >= 4 && hatred >= 4 && countSpecial(stack) < 2 && checkMutualExclusion(player, stack, "yuan_ou") == null) {
            grant(player, stack, "yuan_ou", "love_hate_entangled");
         }

      } else if (love < 4 || hatred > 2 && loyalty < 4) {
         if (hatred >= 4 && love <= 2 && MadBladeHandler.isMad(stack)) {
            remove(player, stack, "yuan_ou", "tilt_hatred", true);
            player.getPersistentData().putBoolean("cti_yuanou_tilt_hatred", true);
            Msg.important(player, "message.contract_spirit.special.yuan_ou.tilt_hatred");
         }

      } else {
         remove(player, stack, "yuan_ou", "tilt_love", true);
      }
   }

   private static void tickShiXin(ServerPlayer player, ItemStack stack, long now) {
      CompoundTag s = sub(stack, "shi_xin", true);
      if (!has(stack, "shi_xin")) {
         if (MadBladeHandler.isMad(stack) && madnessValue(stack) >= 80 && countSpecial(stack) < 2 && checkMutualExclusion(player, stack, "shi_xin") == null && grant(player, stack, "shi_xin", "madness_threshold")) {
            sub(stack, "shi_xin", true).putInt("next_murmur", 0);
         }

         if (!MadBladeHandler.isMad(stack)) {
            s.putInt("calm_ticks", 0);
         }

      } else {
         if (now >= s.getLong("next_murmur")) {
            s.putLong("next_murmur", now + 300L + (long)player.getRandom().nextInt(300));
            Msg.action(player, "message.contract_spirit.special.shi_xin.murmur_" + (1 + player.getRandom().nextInt(2)));
         }

         if (emotionLevel(stack, 1) >= 4 && emotionLevel(stack, 3) >= 4 && madnessValue(stack) < 100) {
            s.putInt("calm_ticks", s.getInt("calm_ticks") + 1);
            if (s.getInt("calm_ticks") >= 2400) {
               remove(player, stack, "shi_xin", "calmed", true);
            }
         } else {
            s.putInt("calm_ticks", 0);
         }

      }
   }

   private static void tickTongMing(ServerPlayer player, ItemStack stack, long now) {
      boolean twin = TwinBladeHandler.isTwin(stack);
      boolean both = twin && twinBothAlive(stack);
      if (!has(stack, "tong_ming")) {
         if (twin) {
            CompoundTag s = sub(stack, "tong_ming", true);
            if (s.getInt("sync") >= 80 && both && countSpecial(stack) < 2 && checkMutualExclusion(player, stack, "tong_ming") == null) {
               grant(player, stack, "tong_ming", "twin_sync");
            }

         }
      } else {
         if (!both) {
            remove(player, stack, "tong_ming", "twin_lost", true);
         }

      }
   }

   private static void tickJiHun(ServerPlayer player, ItemStack stack, long now) {
      CompoundTag s = sub(stack, "ji_hun_chan_ren", true);
      boolean gluttony = GluttonyHandler.isGluttony(stack);
      boolean hungry = isGluttonyHungry(stack);
      boolean last = s.getBoolean("last_hungry");
      if (hungry && !last) {
         s.putInt("hungry_count", s.getInt("hungry_count") + 1);
      }

      s.putBoolean("last_hungry", hungry);
      if (!has(stack, "ji_hun_chan_ren")) {
         if (gluttony && s.getInt("hungry_count") >= 3 && countSpecial(stack) < 2 && checkMutualExclusion(player, stack, "ji_hun_chan_ren") == null) {
            grant(player, stack, "ji_hun_chan_ren", "repeated_hunger");
         }

         if (!gluttony) {
            s.putInt("hungry_count", 0);
         }

      } else if (gluttony) {
         if (!hungry) {
            if (player.tickCount % 40 == 0) {
               player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, true, false, false));
            }

            if (GluttonyHandler.satietyLevel(stack) >= 3) {
               s.putInt("fed_ticks", s.getInt("fed_ticks") + 1);
               if (s.getInt("fed_ticks") >= 2400) {
                  remove(player, stack, "ji_hun_chan_ren", "well_fed", true);
               }
            } else {
               s.putInt("fed_ticks", 0);
            }

            s.putInt("nofood_ticks", 0);
         } else {
            s.putInt("fed_ticks", 0);
            if (!hasFoodInInventory(player)) {
               s.putInt("nofood_ticks", s.getInt("nofood_ticks") + 1);
               if (s.getInt("nofood_ticks") >= 1200) {
                  s.putInt("nofood_ticks", 0);
                  if (!stack.isEmpty()) {
                     stack.hurtAndBreak(1, player, (p) -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
                  }

                  notifyRate(player, stack, "ji_hun_chan_ren", "starve", now, 60L, "message.contract_spirit.special.ji_hun.starve");
               }
            } else {
               s.putInt("nofood_ticks", 0);
            }

         }
      }
   }

   private static void tickNieYuan(ServerPlayer player, ItemStack stack, IContractWeapon cw, long now) {
      boolean full = (cw.getTrialMask() & 63) == 63;
      int residual = residualSouls(stack);
      if (!has(stack, "nie_yuan")) {
         if (residual >= 2 && full && countSpecial(stack) < 2 && checkMutualExclusion(player, stack, "nie_yuan") == null) {
            grant(player, stack, "nie_yuan", "residual_souls");
         }

      } else {
         CompoundTag s = sub(stack, "nie_yuan", true);
         if (!s.getBoolean("purified") && full && coreStable(stack)) {
            s.putBoolean("purified", true);
            Msg.important(player, "message.contract_spirit.special.nie_yuan.purified");
            fx(player, ParticleTypes.END_ROD, 20, 0.6);
         }

         if (!s.getBoolean("purified") && now >= s.getLong("next_murmur")) {
            s.putLong("next_murmur", now + 700L + (long)player.getRandom().nextInt(600));
            Msg.action(player, "message.contract_spirit.special.nie_yuan.murmur_" + (1 + player.getRandom().nextInt(2)));
         }

      }
   }

   private static void tickJingYuan(ServerPlayer player, ItemStack stack, IContractWeapon cw, long now) {
      CompoundTag s = sub(stack, "jing_yuan", true);
      String curMode = cw.getSummonMode().name();
      String prevMode = s.getString("last_mode");
      boolean hold = has(stack, "jing_yuan");
      boolean changed = !prevMode.isEmpty() && !prevMode.equals(curMode);
      int trials = 12;
      if (!hold && (cw.getTrialMask() & trials) == trials && changed && (SummonMode.SHADOW_COATTACK.name().equals(curMode) || SummonMode.SHADOW_COATTACK.name().equals(prevMode))) {
         int changes = Math.min(6, s.getInt("manifest_changes") + 1);
         s.putInt("manifest_changes", changes);
         if (changes >= 6 && grant(player, stack, "jing_yuan", "repeated_manifestation")) {
            hold = true;
         }
      }

      if (hold && changed && "OFF".equals(curMode) && SummonMode.SHADOW_COATTACK.name().equals(prevMode) && !s.getBoolean("purified")) {
         player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, false, true));
         player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, false, false, true));
         Msg.action(player, "message.contract_spirit.special.jing_yuan.retract");
      }

      s.putString("last_mode", curMode);
      if (hold) {
         if (!s.getBoolean("purified")) {
            if (cw.getSpiritLevel() >= 4) {
               s.putInt("guard_ticks", s.getInt("guard_ticks") + 1);
               if (s.getInt("guard_ticks") >= 2400) {
                  s.putBoolean("purified", true);
                  Msg.important(player, "message.contract_spirit.special.jing_yuan.guardian");
                  fx(player, ParticleTypes.END_ROD, 16, (double)0.5F);
               }
            } else {
               s.putInt("guard_ticks", 0);
            }

            if (cw.getSummonMode() == SummonMode.SHADOW_COATTACK && player.tickCount % 20 == 0) {
               if (UnionHandler.proudSoul(stack) > 0) {
                  UnionHandler.takeProudSoul(stack, 1);
               } else {
                  cw.setSummonMode(SummonMode.OFF);
                  Msg.important(player, "message.contract_spirit.special.jing_yuan.retract");
               }
            }
         }

      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onDodge(LivingAttackEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         if (!(event.getAmount() <= 0.0F) && player.isAlive() && !player.getAbilities().invulnerable) {
            DamageSource source = event.getSource();
            Entity direct = source.getDirectEntity();
            if (source.getEntity() != player && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypeTags.IS_EXPLOSION)) {
               if (direct instanceof Projectile || direct instanceof LivingEntity && direct == source.getEntity()) {
                  ItemStack stack = player.getMainHandItem();
                  if (GluttonyHandler.isGluttony(stack) && effective(stack) && has(stack, "ji_hun_chan_ren") && !isGluttonyHungry(stack)) {
                     long now = player.level().getGameTime();
                     CompoundTag s = sub(stack, "ji_hun_chan_ren", true);
                     if (now >= s.getLong("dodge_ready") && !(player.getRandom().nextFloat() >= 0.15F)) {
                        s.putLong("dodge_ready", now + 100L);
                        event.setCanceled(true);
                        fx(player, ParticleTypes.CLOUD, 9, 0.3);
                        playSound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.4F);
                        Msg.important(player, "message.contract_spirit.special.ji_hun.dodge");
                        return;
                     }

                     return;
                  }

                  return;
               }

               return;
            }

            return;
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onIncomingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         if (!(Boolean)INTERNAL_DAMAGE.get()) {
            LivingEntity var2 = event.getEntity();
            if (var2 instanceof ServerPlayer) {
               ServerPlayer player = (ServerPlayer)var2;
               if (event.getSource().getEntity() != player) {
                  ItemStack stack = player.getMainHandItem();
                  if (!stack.isEmpty() && effective(stack)) {
                     float amount = event.getAmount();
                     if (!(amount <= 0.0F)) {
                        long now = player.level().getGameTime();
                        if (has(stack, "jing_yuan") && (isPurified(stack, "jing_yuan") || perceptionBonus(stack) > 0.0F)) {
                           CompoundTag s = sub(stack, "jing_yuan", true);
                           if (now >= s.getLong("shield_cd")) {
                              boolean purified = s.getBoolean("purified");
                              s.putLong("shield_cd", now + (purified ? 200L : 600L));
                              event.setAmount(0.0F);
                              Msg.important(player, "message.contract_spirit.special.jing_yuan.shield");
                              fx(player, ParticleTypes.ENCHANT, 20, (double)0.5F);
                              playSound(player, SoundEvents.SHIELD_BLOCK, 0.8F, 1.2F);
                              return;
                           }
                        }

                        int wear = 0;
                        if (has(stack, "tong_ming") && TwinBladeHandler.isTwin(stack)) {
                           if (twinResidualWing(stack)) {
                              event.setAmount(amount * 1.1F);
                           } else {
                              float share = amount * 0.3F;
                              event.setAmount(amount - share);
                              wear = Math.max(1, Math.round(share));
                              notifyRate(player, stack, "tong_ming", "share", now, 100L, "message.contract_spirit.special.tong_ming.share", wear);
                           }
                        }

                        if (wear > 0 && !stack.isEmpty()) {
                           stack.hurtAndBreak(wear, player, (p) -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
                        }

                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onOutgoingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         if (!(Boolean)INTERNAL_DAMAGE.get()) {
            Entity var2 = event.getSource().getEntity();
            if (var2 instanceof ServerPlayer) {
               ServerPlayer player = (ServerPlayer)var2;
               if (event.getSource().getDirectEntity() == player) {
                  LivingEntity victim = event.getEntity();
                  if (victim != player) {
                     ItemStack stack = player.getMainHandItem();
                     if (!stack.isEmpty() && effective(stack)) {
                        float amount = event.getAmount();
                        if (!(amount <= 0.0F)) {
                           long now = player.level().getGameTime();
                           RandomSource rnd = player.getRandom();
                           float mult = 1.0F;
                           int wear = 0;
                           boolean twinActive = TwinBladeHandler.isTwin(stack) && twinBothAlive(stack);
                           if (twinActive) {
                              CompoundTag tm = sub(stack, "tong_ming", true);
                              if (tm.getInt("sync") < 100) {
                                 tm.putInt("sync", tm.getInt("sync") + 1);
                              }
                           }

                           if (has(stack, "xiangsi_bing")) {
                              CompoundTag s = sub(stack, "xiangsi_bing", true);
                              if (s.getBoolean("reunion_ready")) {
                                 s.putBoolean("reunion_ready", false);
                                 mult *= 1.5F;
                                 Msg.action(player, "message.contract_spirit.special.xiangsi.reunion");
                                 fx(player, ParticleTypes.HEART, 8, (double)0.5F);
                              } else if (!s.getBoolean("soothed")) {
                                 mult *= 0.9F;
                              }
                           }

                           if (has(stack, "li_chou")) {
                              CompoundTag mark = victim.getPersistentData();
                              long until = mark.getLong("cti_lichou_until");
                              UUID by = mark.hasUUID("cti_lichou_by") ? mark.getUUID("cti_lichou_by") : null;
                              if (until > now && player.getUUID().equals(by)) {
                                 mark.remove("cti_lichou_until");
                                 mark.remove("cti_lichou_by");
                                 player.heal(1.0F);
                                 Msg.action(player, "message.contract_spirit.special.li_chou.feedback");
                                 fxAt(victim, ParticleTypes.HEART, 6);
                              } else {
                                 mark.putLong("cti_lichou_until", now + 12000L);
                                 mark.putUUID("cti_lichou_by", player.getUUID());
                                 notifyRate(player, stack, "li_chou", "mark", now, 100L, "message.contract_spirit.special.li_chou.mark");
                              }
                           }

                           if (has(stack, "zhi_nian_cheng_shang") && player.getHealth() <= player.getMaxHealth() * 0.4F + 1.0E-4F) {
                              mult *= 1.3F;
                           }

                           boolean yuanOu = has(stack, "yuan_ou");
                           if (yuanOu) {
                              mult *= 0.75F + rnd.nextFloat() * 0.5F;
                           }

                           if (has(stack, "shi_xin")) {
                              if (rnd.nextFloat() < 0.15F) {
                                 backlash(player, 1.0F, "message.contract_spirit.special.shi_xin.self_hit");
                              }

                              if (rnd.nextFloat() < 0.5F) {
                                 ++wear;
                              }
                           }

                           if (twinActive && has(stack, "tong_ming") && !twinResidualWing(stack)) {
                              mult *= 1.2F;
                           }

                           if (has(stack, "ji_hun_chan_ren")) {
                              mult *= 0.8F + rnd.nextFloat() * 0.4F;
                              if (isGluttonyHungry(stack)) {
                                 CompoundTag s = sub(stack, "ji_hun_chan_ren", true);
                                 if (now >= s.getLong("siphon_cd")) {
                                    s.putLong("siphon_cd", now + 20L);
                                    victim.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, 1, false, true, true));
                                    if (victim instanceof Player) {
                                       Player pv = (Player)victim;
                                       if (!pv.getAbilities().instabuild) {
                                          pv.getFoodData().addExhaustion(6.0F);
                                       }
                                    }

                                    player.getFoodData().eat(2, 0.05F);
                                    Msg.action(player, "message.contract_spirit.special.ji_hun.siphon");
                                 }
                              }
                           }

                           if (has(stack, "nie_yuan")) {
                              CompoundTag s = sub(stack, "nie_yuan", true);
                              if (!s.getBoolean("purified")) {
                                 if (rnd.nextFloat() < 0.2F) {
                                    ++wear;
                                 }

                                 notifyRate(player, stack, "nie_yuan", "murmur", now, 400L, "message.contract_spirit.special.nie_yuan.murmur_" + (1 + rnd.nextInt(2)));
                              }
                           }

                           float finalAmount = amount * mult;
                           if (yuanOu) {
                              ++finalAmount;
                              if (player.isAlive() && !player.isDeadOrDying()) {
                                 player.heal(1.0F);
                              }

                              if (rnd.nextFloat() < 0.2F) {
                                 backlash(player, 1.0F, "message.contract_spirit.special.yuan_ou.backlash");
                              }
                           }

                           if (wear > 0 && !stack.isEmpty()) {
                              stack.hurtAndBreak(wear, player, (p) -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
                           }

                           event.setAmount(finalAmount);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBladeToss(ItemTossEvent event) {
      Player var2 = event.getPlayer();
      if (var2 instanceof ServerPlayer player) {
         ItemEntity drop = event.getEntity();
         ItemStack stack = drop.getItem();
         if (effective(stack) && has(stack, "li_chou") && stack.getCount() == 1) {
            if (!"hatred".equals(ExtremeBladeHandler.formOf(stack))) {
               long now = player.level().getGameTime();
               CompoundTag data = stack.getOrCreateTag();
               data.putUUID("cti_lichou_return_owner", player.getUUID());
               data.putLong("cti_lichou_return_at", now + 60L);
               data.putLong("cti_lichou_return_until", now + 600L);
               player.getPersistentData().putLong("cti_lichou_return_until", now + 600L);
            }
         }
      }
   }

   private static void returnDroppedBlades(ServerPlayer player, long now) {
      Inventory inventory = player.getInventory();
      if (inventory.getFreeSlot() >= 0) {
         for(ItemEntity drop : player.serverLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate((double)16.0F), (e) -> e.isAlive() && e.distanceToSqr(player) <= (double)256.0F)) {
            ItemStack stack = drop.getItem();
            CompoundTag data = stack.getTag();
            if (data != null && data.hasUUID("cti_lichou_return_owner") && player.getUUID().equals(data.getUUID("cti_lichou_return_owner")) && now >= data.getLong("cti_lichou_return_at") && now < data.getLong("cti_lichou_return_until") && effective(stack) && has(stack, "li_chou") && stack.getCount() == 1 && !"hatred".equals(ExtremeBladeHandler.formOf(stack))) {
               int slot = inventory.getFreeSlot();
               if (slot < 0) {
                  break;
               }

               clearRecallMarker(stack);
               EmotionDynamics.onBladePickedUp(player, stack);
               drop.discard();
               inventory.setItem(slot, stack);
               inventory.setChanged();
               Msg.important(player, "message.contract_spirit.special.li_chou.returned");
               playSound(player, SoundEvents.ITEM_PICKUP, 0.7F, 1.1F);
            }
         }

      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onManualPickup(EntityItemPickupEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         if (player.getInventory().getFreeSlot() >= 0) {
            clearRecallMarker(event.getItem().getItem());
            return;
         }
      }

   }

   private static void clearRecallMarker(ItemStack stack) {
      CompoundTag data = stack.getTag();
      if (data != null) {
         data.remove("cti_lichou_return_owner");
         data.remove("cti_lichou_return_at");
         data.remove("cti_lichou_return_until");
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            ItemStack stack = player.getMainHandItem();
            if (!stack.isEmpty() && effective(stack)) {
               CompoundTag s = sub(stack, "zhi_nian_cheng_shang", true);
               s.putInt("deaths", s.getInt("deaths") + 1);
               if (has(stack, "zhi_nian_cheng_shang")) {
                  player.getPersistentData().putBoolean("cti_zhinian_death", true);
               }

            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         CompoundTag pd = player.getPersistentData();
         if (pd.getBoolean("cti_zhinian_death")) {
            pd.remove("cti_zhinian_death");
            ItemStack blade = findSpecialBlade(player, "zhi_nian_cheng_shang");
            if (!blade.isEmpty()) {
               UnionHandler.takeProudSoul(blade, 10);
               float hp = Math.max(1.0F, player.getHealth() - 2.0F);
               player.setHealth(hp);
               Msg.important(player, "message.contract_spirit.special.zhi_nian.death_backlash");
               fx(player, ParticleTypes.SMOKE, 12, 0.4);
            }
         }
      }
   }

   private static boolean hasFourPersonalities(ItemStack stack) {
      return EmotionEnchantHandler.lvl(stack, "love") > 0 || EmotionEnchantHandler.lvl(stack, "obsession") > 0 || EmotionEnchantHandler.lvl(stack, "loyalty") > 0 || EmotionEnchantHandler.lvl(stack, "hatred") > 0;
   }

   private static boolean isGluttonyHungry(ItemStack stack) {
      if (!GluttonyHandler.isGluttony(stack)) {
         return false;
      } else {
         CompoundTag tag = stack.getTag();
         return tag != null && tag.getCompound("Gluttony").getBoolean("hungry");
      }
   }

   private static boolean hasFoodInInventory(ServerPlayer player) {
      Inventory inv = player.getInventory();

      for(int i = 0; i < inv.getContainerSize(); ++i) {
         ItemStack s = inv.getItem(i);
         if (!s.isEmpty() && s.isEdible()) {
            return true;
         }
      }

      return false;
   }

   private static boolean coreStable(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.getCompound("CTImbue").getBoolean("core_stable");
   }

   private static boolean isTwinBlade(ItemStack stack) {
      return TwinBladeHandler.isTwin(stack);
   }

   private static boolean twinBothAlive(ItemStack stack) {
      if (!isTwinBlade(stack)) {
         return false;
      } else {
         CompoundTag tag = stack.getTag();
         if (tag == null) {
            return false;
         } else {
            return snapshotHasSpirit(tag, "cti_twin_a") && snapshotHasSpirit(tag, "cti_twin_b");
         }
      }
   }

   private static boolean snapshotHasSpirit(CompoundTag tag, String key) {
      CompoundTag snap = tag.getCompound(key);
      if (!snap.contains("ct", 10)) {
         return false;
      } else {
         return snap.getCompound("ct").getInt("spirit") >= 1;
      }
   }

   private static ItemStack findSpecialBlade(ServerPlayer player, String id) {
      ItemStack main = player.getMainHandItem();
      if (has(main, id)) {
         return main;
      } else {
         Inventory inv = player.getInventory();

         for(int i = 0; i < inv.getContainerSize(); ++i) {
            ItemStack s = inv.getItem(i);
            if (has(s, id) && effective(s)) {
               return s;
            }
         }

         AABB box = player.getBoundingBox().inflate((double)16.0F);

         for(ItemEntity ie : player.level().getEntitiesOfClass(ItemEntity.class, box)) {
            ItemStack s = ie.getItem();
            if (has(s, id)) {
               return s;
            }
         }

         return ItemStack.EMPTY;
      }
   }

   private static CompoundTag spTag(ItemStack stack, boolean create) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag root = stack.getTag();
         if (root == null) {
            if (!create) {
               return null;
            }

            root = new CompoundTag();
            stack.setTag(root);
         }

         if (!root.contains("SpecialEnchants", 10)) {
            if (!create) {
               return null;
            }

            root.put("SpecialEnchants", new CompoundTag());
         }

         return root.getCompound("SpecialEnchants");
      } else {
         return null;
      }
   }

   private static CompoundTag subRead(ItemStack stack, String id) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag root = stack.getTag();
         if (root == null) {
            return null;
         } else {
            CompoundTag sp = root.getCompound("SpecialEnchants");
            return sp.contains(id, 10) ? sp.getCompound(id) : null;
         }
      } else {
         return null;
      }
   }

   private static CompoundTag sub(ItemStack stack, String id, boolean create) {
      CompoundTag sp = spTag(stack, create);
      if (sp == null) {
         return new CompoundTag();
      } else {
         if (!sp.contains(id, 10)) {
            if (!create) {
               return new CompoundTag();
            }

            sp.put(id, new CompoundTag());
         }

         return sp.getCompound(id);
      }
   }

   private static void notifyRate(ServerPlayer player, ItemStack stack, String id, String tag, long now, long interval, String key, Object... args) {
      CompoundTag s = sub(stack, id, true);
      String k = "msg_" + tag;
      if (now - s.getLong(k) >= interval) {
         s.putLong(k, now);
         Msg.action(player, key, args);
      }
   }

   private static void backlash(ServerPlayer player, float amount, String key) {
      if (player != null && !player.level().isClientSide) {
         if (!(amount <= 0.0F) && !player.isInvulnerable() && !player.getAbilities().instabuild) {
            if (!player.isDeadOrDying()) {
               INTERNAL_DAMAGE.set(true);

               try {
                  float hp = player.getHealth();
                  float next = Math.max(0.5F, hp - amount);
                  if (next < hp) {
                     player.setHealth(next);
                     player.hurtTime = 10;
                  }
               } finally {
                  INTERNAL_DAMAGE.set(false);
               }

               Msg.important(player, key);
            }
         }
      }
   }

   private static void fx(Player player, ParticleOptions type, int count, double spread) {
      if (player != null) {
         Level var6 = player.level();
         if (var6 instanceof ServerLevel) {
            ServerLevel sl = (ServerLevel)var6;
            sl.sendParticles(type, player.getX(), player.getY() + (double)1.0F, player.getZ(), count, spread, spread + 0.2, spread, 0.02);
            return;
         }
      }

   }

   private static void fxAt(LivingEntity entity, ParticleOptions type, int count) {
      if (entity != null) {
         Level var4 = entity.level();
         if (var4 instanceof ServerLevel) {
            ServerLevel sl = (ServerLevel)var4;
            sl.sendParticles(type, entity.getX(), entity.getY() + (double)entity.getBbHeight() * 0.6, entity.getZ(), count, 0.3, 0.3, 0.3, 0.01);
            return;
         }
      }

   }

   private static void playSound(Player player, SoundEvent sound, float volume, float pitch) {
      if (player != null) {
         Level var5 = player.level();
         if (var5 instanceof ServerLevel) {
            ServerLevel sl = (ServerLevel)var5;
            sl.playSound((Player)null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
            return;
         }
      }

   }
}
