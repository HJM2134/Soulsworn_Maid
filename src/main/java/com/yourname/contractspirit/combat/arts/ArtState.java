package com.yourname.contractspirit.combat.arts;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.combat.ArtSystem;
import com.yourname.contractspirit.util.SpiritPresence;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ArtState {
   public static final String COMBAT_UNTIL = "cti_art_combat_until";
   public static final String LAST_HURT = "cti_art_last_hurt";
   public static final String DUR_DMG = "cti_art_dur_dmg";
   public static final String LOY_UNTIL = "cti_art_loy_until";
   public static final String LOY_LAST = "cti_art_loy_last";
   public static final String LOY_BLOCKS = "cti_art_loy_blocks";
   public static final String LOY_HEAL_UNTIL = "cti_art_loy_heal_until";
   public static final String LOY_FACTOR = "cti_art_loy_factor";
   public static final String SAFE_UNTIL = "cti_art_safe_until";
   public static final String DOMAIN_UNTIL = "cti_art_domain_until";
   public static final String SOULGUARD = "cti_art_soulguard";
   public static final String SOULGUARD_EXPIRE = "cti_art_soulguard_expire";
   public static final String TWIN_SWITCH_UNTIL = "cti_art_twin_switch_until";
   public static final String YEAR_HIT_UNTIL = "cti_art_year_hit_until";
   public static final String FEAR_WINDOW_UNTIL = "cti_art_fear_window_until";
   public static final String WAS_HOME = "cti_art_was_home";
   public static final String STASH = "cti_art_stash";
   public static final String HEAL_SCALE = "cti_art_heal_scale";
   public static final String HEAL_SCALE_UNTIL = "cti_art_heal_scale_until";
   public static final String BLOOD_DEBT = "cti_art_blood_debt";
   public static final String MAD_CHARGE = "cti_art_mad_charge";
   public static final String KILL_CHAIN = "cti_art_kill_chain";
   public static final String KILL_CHAIN_UNTIL = "cti_art_kill_chain_until";
   public static final String SE_LOCK = "cti_art_se_lock";
   public static final String LOVE_MARK = "cti_art_love_mark";
   public static final String ZHENHUN_UNTIL = "cti_art_zhenhun_until";
   public static final String FEARMARK_UNTIL = "cti_art_fearmark_until";
   public static final String MEMORY = "cti_art_memory";
   public static final String TRAIL = "cti_art_trail";
   public static final String FED_SEEN = "cti_art_fed_seen";
   public static final String TRAIL_LIMIT = "cti_art_trail_limit";
   private static final int MAX_TRAIL = 12;

   private ArtState() {
   }

   public static long now(ServerPlayer p) {
      return p.level().getGameTime();
   }

   public static CompoundTag data(ServerPlayer p) {
      return p.getPersistentData();
   }

   public static IContractWeapon weapon(ItemStack stack) {
      return stack != null && !stack.isEmpty() ? (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null) : null;
   }

   public static boolean spiritPath(IContractWeapon cw) {
      return cw != null && SpiritPresence.hasMaidInside(cw) && cw.getSpiritLevel() > 0;
   }

   public static boolean noSpiritForm(String form) {
      return "supreme".equals(form) || "slain".equals(form);
   }

   public static boolean artsAllowed(String form, IContractWeapon cw) {
      return noSpiritForm(form) || spiritPath(cw);
   }

   public static double sbRatio(ItemStack stack, String form) {
      return form != null && !form.isEmpty() ? clamp01((double)ArtSystem.progress(stack, "sb.dedicated." + form) / (double)1000.0F) : (double)0.0F;
   }

   public static double saRatio(ItemStack stack, String form) {
      return form != null && !form.isEmpty() ? clamp01((double)ArtSystem.progress(stack, "sa.dedicated." + form) / (double)1000.0F) : (double)0.0F;
   }

   public static double clamp01(double v) {
      return v < (double)0.0F ? (double)0.0F : (v > (double)1.0F ? (double)1.0F : v);
   }

   public static double healScale(ServerPlayer p) {
      CompoundTag d = data(p);
      return d.contains("cti_art_heal_scale") && now(p) < d.getLong("cti_art_heal_scale_until") ? Math.max(0.1, Math.min((double)1.0F, d.getDouble("cti_art_heal_scale"))) : (double)1.0F;
   }

   public static void setHealScale(ServerPlayer p, double scale, int ticks) {
      CompoundTag d = data(p);
      long until = now(p) + (long)ticks;
      if (!d.contains("cti_art_heal_scale") || now(p) >= d.getLong("cti_art_heal_scale_until") || scale < d.getDouble("cti_art_heal_scale")) {
         d.putDouble("cti_art_heal_scale", scale);
         d.putLong("cti_art_heal_scale_until", until);
      }

   }

   public static Vec3 memoryPoint(ServerPlayer p, ItemStack stack) {
      CompoundTag root = stack.getTag();
      if (root != null && root.contains("cti_art_memory", 10)) {
         CompoundTag m = root.getCompound("cti_art_memory");
         return !p.level().dimension().location().toString().equals(m.getString("dim")) ? null : new Vec3(m.getDouble("x"), m.getDouble("y"), m.getDouble("z"));
      } else {
         return null;
      }
   }

   public static boolean nearMemory(ServerPlayer p, ItemStack stack) {
      Vec3 m = memoryPoint(p, stack);
      return m != null && m.distanceToSqr(p.position()) <= (double)144.0F;
   }

   public static void recordMemory(ServerPlayer p, ItemStack stack) {
      if (!stack.isEmpty() && stack.getTag() != null) {
         CompoundTag m = new CompoundTag();
         m.putDouble("x", p.getX());
         m.putDouble("y", p.getY());
         m.putDouble("z", p.getZ());
         m.putString("dim", p.level().dimension().location().toString());
         stack.getTag().put("cti_art_memory", m);
      }
   }

   public static void recordMemoryIfAbsent(ServerPlayer p, ItemStack stack) {
      if (!stack.isEmpty()) {
         CompoundTag m = stack.getOrCreateTag().getCompound("cti_art_memory");
         if (m.isEmpty()) {
            recordMemory(p, stack);
         }

      }
   }

   public static void recordTrail(ServerPlayer p, ItemStack stack, long now) {
      if (!stack.isEmpty()) {
         CompoundTag root = stack.getOrCreateTag();
         ListTag list = root.getList("cti_art_trail", 10);
         ListTag out = new ListTag();
         String dim = p.level().dimension().location().toString();
         Vec3 here = p.position();

         for(int i = 0; i < list.size(); ++i) {
            CompoundTag t = list.getCompound(i);
            if (now - t.getLong("t") <= 72000L && dim.equals(t.getString("dim"))) {
               Vec3 v = new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"));
               if (out.isEmpty() || v.distanceToSqr(here) > (double)64.0F) {
                  out.add(t);
               }
            }
         }

         boolean far = true;
         if (!out.isEmpty()) {
            CompoundTag last = out.getCompound(out.size() - 1);
            Vec3 lv = new Vec3(last.getDouble("x"), last.getDouble("y"), last.getDouble("z"));
            far = lv.distanceToSqr(here) > (double)576.0F;
         }

         if (far) {
            CompoundTag t = new CompoundTag();
            t.putDouble("x", p.getX());
            t.putDouble("y", p.getY());
            t.putDouble("z", p.getZ());
            t.putString("dim", dim);
            t.putLong("t", now);
            out.add(t);

            while(out.size() > 12) {
               out.remove(0);
            }
         }

         root.put("cti_art_trail", out);
      }
   }

   public static boolean nearTrail(ServerPlayer p, ItemStack stack) {
      CompoundTag root = stack.getTag();
      if (root == null) {
         return false;
      } else {
         ListTag list = root.getList("cti_art_trail", 10);
         String dim = p.level().dimension().location().toString();
         Vec3 here = p.position();

         for(int i = 0; i < list.size(); ++i) {
            CompoundTag t = list.getCompound(i);
            if (dim.equals(t.getString("dim")) && here.distanceToSqr(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")) <= (double)25.0F) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean hasSpare(ItemStack stack) {
      CompoundTag root = stack.getTag();
      if (root == null) {
         return false;
      } else {
         int slot = Math.max(0, Math.min(1, root.getInt("cti_twin_slot")));
         CompoundTag other = root.getCompound(slot == 0 ? "cti_twin_b" : "cti_twin_a");
         return other.getCompound("ct").getInt("spirit") >= 1;
      }
   }

   public static boolean atHome(ServerPlayer p) {
      if (p.getRespawnPosition() != null && p.getRespawnDimension().equals(p.level().dimension())) {
         BlockPos rp = p.getRespawnPosition();
         if (p.blockPosition().distSqr(rp) <= (double)576.0F) {
            return true;
         }
      }

      return false;
   }

   public static boolean safe(ServerPlayer p, long now) {
      CompoundTag d = data(p);
      if (now < d.getLong("cti_art_combat_until")) {
         return false;
      } else {
         return ArtFx.nearbyEnemies(p, (double)12.0F) <= 0;
      }
   }

   public static boolean isDay(ServerPlayer p) {
      long t = p.level().getDayTime() % 24000L;
      return t < 13000L;
   }

   public static int level(Level level) {
      return level.getMaxLocalRawBrightness(level.getSharedSpawnPos());
   }

   public static int addSoul(ItemStack stack, int gain) {
      if (stack != null && !stack.isEmpty() && gain > 0) {
         CompoundTag root = stack.getOrCreateTag();
         if (!root.contains("bladeState", 10)) {
            return 0;
         } else {
            CompoundTag bs = root.getCompound("bladeState");
            int cur = bs.getInt("proudSoul");
            int cap = Math.max(1000, cur);
            int next = Math.min(cap, cur + gain);
            bs.putInt("proudSoul", next);
            return next - cur;
         }
      } else {
         return 0;
      }
   }

   public static void mark(LivingEntity e, String key, long until) {
      e.getPersistentData().putLong(key, until);
   }

   public static boolean marked(LivingEntity e, String key, long now) {
      return e != null && e.getPersistentData().getLong(key) > now;
   }
}
