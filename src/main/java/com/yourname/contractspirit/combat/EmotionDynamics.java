package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.combat.growth.EmotionGateState;
import com.yourname.contractspirit.combat.growth.EmotionGates;
import com.yourname.contractspirit.combat.growth.EmotionGrowthTables;
import com.yourname.contractspirit.enchantment.ModEnchantments;
import com.yourname.contractspirit.item.EmotionFixItem;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class EmotionDynamics {
   public static final String EMO_KEY = "CTEmo";
   public static final String PIN_KEY = "CTEmoPinned";
   public static final String HURT_CD_KEY = "cti_emo_hurt_cd";
   public static final String ACC_KEY = "CTEmoAcc";
   public static final String GATE_KEY = "CTEmoGate";
   private static final double[] LEVEL_FACTOR = new double[]{(double)1.0F, 0.6, 0.42, 0.3, 0.2, 0.1};
   private static final double[] LOVE_HATE_MULT = new double[]{1.0, 1.0, 0.85, 0.70, 0.55, 0.40};
   private static final double[] LOVE_FEAR_MULT = new double[]{1.0, 1.0, 0.90, 0.80, 0.70, 0.60};
   public static final String[] KEYS = new String[]{"yearning", "love", "obsession", "loyalty", "hatred", "fear", "joy"};
   public static final int MAD_MAX_PROGRESS = 220;

   private EmotionDynamics() {
   }

   public static boolean isBlade(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         String id = String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem()));
         return id.startsWith("slashblade:") || id.equals("contract_tetra_integ:soul_forged_blade") || id.equals("blade_tetra:modular_slashblade");
      } else {
         return false;
      }
   }

   public static boolean hasSpirit(ItemStack stack) {
      return SpiritPresence.hasMaidInside(stack);
   }

   public static boolean isRawSlashBlade(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         String id = String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem()));
         return id.equals("slashblade:slashblade");
      } else {
         return false;
      }
   }

   private static CompoundTag emo(ItemStack stack) {
      CompoundTag root = stack.getOrCreateTag();
      if (!root.contains("CTEmo", 10)) {
         root.put("CTEmo", new CompoundTag());
      }

      return root.getCompound("CTEmo");
   }

   private static CompoundTag acc(ItemStack stack) {
      CompoundTag root = stack.getOrCreateTag();
      if (!root.contains("CTEmoAcc", 10)) {
         root.put("CTEmoAcc", new CompoundTag());
      }

      return root.getCompound("CTEmoAcc");
   }

   private static int spiritLevel(ItemStack stack) {
      CompoundTag st = stack == null ? null : stack.getTag();
      return st == null ? 0 : Math.max(0, Math.min(5, st.getCompound("ContractTetra").getInt("spirit")));
   }

   public static int maxProgress(ItemStack stack) {
      return 220;
   }

   public static int progress(ItemStack stack, int idx) {
      if (stack != null && !stack.isEmpty() && idx >= 0 && idx < KEYS.length) {
         int max = maxProgress(stack);
         if (idx == 0) {
            if (!hasSpirit(stack)) {
               return 0;
            } else {
               int sl = spiritLevel(stack);
               CompoundTag st = stack.getTag();
               int stored = st != null && st.contains("CTEmo", 10) ? st.getCompound("CTEmo").getInt(KEYS[0]) : 0;
               int floor = EmotionGrowthTables.thresholdFor(sl);
               int cap = Math.min(max, EmotionGrowthTables.spiritCap(sl));
               int p = Math.max(floor, stored);
               return Math.max(floor, Math.min(cap, p));
            }
         } else {
            CompoundTag root = stack.getTag();
            return root != null && root.contains("CTEmo", 10) ? Math.max(0, Math.min(max, root.getCompound("CTEmo").getInt(KEYS[idx]))) : 0;
         }
      } else {
         return 0;
      }
   }

   public static int totalProgress(ItemStack stack) {
      int t = 0;

      for(int i = 0; i < KEYS.length; ++i) {
         t += progress(stack, i);
      }

      return t;
   }

   public static int levelOf(int progress) {
      return EmotionGrowthTables.levelOf(progress);
   }

   public static double changeFactor(int progress) {
      return LEVEL_FACTOR[levelOf(progress)];
   }

   public static double changeFactor(int progress, boolean mad) {
      return mad ? (double)1.0F : LEVEL_FACTOR[levelOf(progress)];
   }

   public static boolean isPinned(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.getTag() != null ? stack.getTag().getBoolean("CTEmoPinned") : false;
   }

   public static void setPinned(ItemStack stack, boolean pinned) {
      if (pinned) {
         stack.getOrCreateTag().putBoolean("CTEmoPinned", true);
      } else if (stack.getTag() != null) {
         stack.getTag().remove("CTEmoPinned");
      }

   }

   public static void clearEmotionEnchantments(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         EmotionEnchantHandler.stripLegacy(stack);
         if (stack.getTag() != null) {
            stack.getTag().remove("CTEmo");
            stack.getTag().remove("CTEmoAcc");
            stack.getTag().remove("CTEmoGate");
         }
      }
   }

   private static boolean active(ItemStack stack) {
      return stack != null && !stack.isEmpty() && isBlade(stack) && hasSpirit(stack) && !isPinned(stack);
   }

   private static long gameTime(ServerPlayer player) {
      return player.level().getGameTime();
   }

   private static String dimKey(ServerPlayer player) {
      return player.level().dimension().location().toString();
   }

   public static boolean combo(ItemStack stack, int a, int b, int minLevel) {
      if (stack != null && !stack.isEmpty() && hasSpirit(stack)) {
         return levelOf(progress(stack, a)) >= minLevel && levelOf(progress(stack, b)) >= minLevel;
      } else {
         return false;
      }
   }

   public static double guardBonus(ItemStack stack) {
      return combo(stack, 1, 3, 3) ? 0.15 : (double)0.0F;
   }

   public static double desperateStability(ItemStack stack) {
      return combo(stack, 3, 2, 3) ? 0.15 : (double)0.0F;
   }

   public static double reunionBond(ItemStack stack) {
      return combo(stack, 1, 0, 3) ? 0.2 : (double)0.0F;
   }

   public static double dailyGrowthBonus(ItemStack stack) {
      return combo(stack, 6, 3, 3) ? 0.15 : (double)0.0F;
   }

   public static double backlashMultiplier(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && hasSpirit(stack)) {
         double m = (double)1.0F;
         boolean fear4 = levelOf(progress(stack, 5)) >= 4;
         boolean hate4 = levelOf(progress(stack, 4)) >= 4;
         boolean obs4 = levelOf(progress(stack, 2)) >= 4;
         if (fear4 && hate4) {
            m += (double)0.25F;
         }

         if (hate4 && obs4) {
            m += 0.15;
         }

         if (fear4 && obs4) {
            m += 0.1;
         }

         m -= guardBonus(stack);
         m -= desperateStability(stack);
         return Math.max((double)0.5F, Math.min((double)2.0F, m));
      } else {
         return (double)1.0F;
      }
   }

   private static double comboGrowthMult(ItemStack stack, int idx, EmotionGrowthTables.Def def) {
      double m = (double)1.0F;
      if (idx == 6 && def.kind() == EmotionGrowthTables.Kind.NORMAL) {
         m *= (double)1.0F + dailyGrowthBonus(stack);
      }

      if (idx == 0 && def.kind() == EmotionGrowthTables.Kind.KEY) {
         m *= (double)1.0F + reunionBond(stack);
      }

      if (idx == 2 && def.kind() == EmotionGrowthTables.Kind.NORMAL) {
         m *= (double)1.0F + desperateStability(stack);
      }

      return m;
   }

   public static boolean xpReady(ItemStack stack, int idx) {
      if (stack != null && !stack.isEmpty() && idx >= 1 && idx < KEYS.length) {
         int lvl = levelOf(progress(stack, idx));
         if (lvl >= 5) {
            return false;
         } else {
            return progress(stack, idx) >= EmotionGrowthTables.thresholdFor(lvl + 1);
         }
      } else {
         return false;
      }
   }

   public static boolean canUpgradeNow(ServerPlayer player, ItemStack stack, int idx) {
      if (player != null && idx >= 1 && idx < KEYS.length && active(stack)) {
         int lvl = levelOf(progress(stack, idx));
         if (lvl >= 5) {
            return false;
         } else {
            EmotionGateState.ensureInit(stack, gameTime(player));
            return canUpgrade(stack, idx, lvl + 1, gameTime(player));
         }
      } else {
         return false;
      }
   }

   public static boolean gateMet(ItemStack stack, int idx, int targetLevel) {
      return EmotionGates.met(stack, idx, targetLevel);
   }

   private static boolean canUpgrade(ItemStack stack, int idx, int targetLevel, long now) {
      if (targetLevel <= 1) {
         return true;
      } else if (targetLevel > 5) {
         return false;
      } else {
         CompoundTag g = EmotionGateState.of(stack);
         long cd = EmotionGrowthTables.cooldownForLevel(targetLevel - 1);
         if (cd > 0L) {
            String var10000 = KEYS[idx];
            String mark = "in_" + var10000 + "_" + (targetLevel - 1);
            long in = g.getLong(mark);
            if (in == 0L) {
               g.putLong(mark, now);
               in = now;
            }

            if (now - in < cd) {
               return false;
            }
         }

         return EmotionGates.met(stack, idx, targetLevel);
      }
   }

   private static int applyPositive(ServerPlayer player, ItemStack stack, int idx, int step) {
      if (step <= 0) {
         return 0;
      } else {
         long now = gameTime(player);
         int cur = progress(stack, idx);
         int max = maxProgress(stack);
         if (idx == 0) {
            max = Math.min(max, EmotionGrowthTables.spiritCap(spiritLevel(stack)));
         }

         if (cur >= max) {
            return 0;
         } else {
            int target = (int)Math.min((long)max, (long)cur + (long)step);
            if (idx != 0) {
               int fromLvl = levelOf(cur);
               int toLvl = levelOf(target);

               for(int l = fromLvl + 1; l <= toLvl; ++l) {
                  if (!canUpgrade(stack, idx, l, now)) {
                     target = Math.min(target, EmotionGrowthTables.thresholdFor(l) - 1);
                     break;
                  }
               }
            }

            if (target <= cur) {
               return 0;
            } else {
               setProgressInternal(player, stack, idx, target);
               return target - cur;
            }
         }
      }
   }

   private static int setProgressInternal(ServerPlayer player, ItemStack stack, int idx, int newP) {
      int max = maxProgress(stack);
      int old = progress(stack, idx);
      int target;
      if (idx == 0) {
         if (!hasSpirit(stack)) {
            return 0;
         }

         int sl = spiritLevel(stack);
         int floor = EmotionGrowthTables.thresholdFor(sl);
         int cap = Math.min(max, EmotionGrowthTables.spiritCap(sl));
         target = Math.max(floor, Math.min(cap, newP));
      } else {
         target = Math.max(0, Math.min(max, newP));
      }

      if (target == old) {
         return 0;
      } else {
         emo(stack).putInt(KEYS[idx], target);
         int oldLvl = levelOf(old);
         int newLvl = levelOf(target);
         if (newLvl != oldLvl && idx >= 1) {
            onLevelChanged(player, stack, idx, oldLvl, newLvl);
         }

         return target - old;
      }
   }

   private static void onLevelChanged(ServerPlayer player, ItemStack stack, int idx, int oldLvl, int newLvl) {
      boolean up = newLvl > oldLvl;
      String key = KEYS[idx];
      long now = gameTime(player);
      CompoundTag g = EmotionGateState.of(stack);
      if (up) {
         for(int lv = oldLvl + 1; lv <= newLvl; ++lv) {
            g.putLong("in_" + key + "_" + lv, now);
         }
      }

      SoulAppearance.refresh(stack);
      ArtSystem.sync(stack);
      SpiritForm.onEmotionLevelChange(stack, (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null), oldLvl, newLvl);
      Msg.important(player, "message.contract_spirit.emotion_" + (up ? "up." : "down.") + key, newLvl);
      NamingSystem.update(player, stack, true);
      StoryDirector.monologue(player, stack, key, up ? "gain" : "loss");
      AppearanceFx.levelChanged(player, stack, idx, oldLvl, newLvl, up);
      if (up) {
         SpiritSound.imprint(player);
      }

   }

   public static boolean grantEvent(ServerPlayer player, ItemStack stack, String eventId, int amount) {
      if (player != null && stack != null && !stack.isEmpty() && eventId != null) {
         EmotionGrowthTables.Def def = EmotionGrowthTables.def(eventId);
         if (def == null) {
            return false;
         } else if (!active(stack)) {
            return false;
         } else {
            int idx = def.emotion();
            int times = Math.max(1, Math.min(5, amount));
            long now = gameTime(player);
            EmotionGateState.ensureInit(stack, now);
            CompoundTag g = EmotionGateState.of(stack);
            String key = KEYS[idx];
            int cur = progress(stack, idx);
            int curLvl = levelOf(cur);
            if (def.kind() != EmotionGrowthTables.Kind.FULL || curLvl == 4 && !g.getBoolean("full_" + key)) {
               if (def.kind() == EmotionGrowthTables.Kind.KEY && g.contains("kl_" + eventId) && g.getInt("kl_" + eventId) >= curLvl) {
                  return false;
               } else {
                  int cd = def.cooldown();
                  if (cd > 0) {
                     long last = g.getLong("t_" + eventId);
                     if (last > 0L && now - last < (long)cd) {
                        return false;
                     }
                  }

                  int step;
                  if (def.kind() == EmotionGrowthTables.Kind.FULL) {
                     step = Math.max(1, 220 - cur);
                     g.putBoolean("full_" + key, true);
                  } else {
                     double factor = NamingSystem.growthMult(stack, idx) * EmotionFixItem.rateFactor(stack, idx, 1) * comboGrowthMult(stack, idx, def);
                     if (def.kind() == EmotionGrowthTables.Kind.NORMAL) {
                        factor *= EmotionGrowthTables.LEVEL_FACTOR[Math.min(5, curLvl)];
                     }

                     if (idx == 4) {
                        factor *= LOVE_HATE_MULT[Math.min(5, levelOf(progress(stack, 1)))];
                     } else if (idx == 5 && def.kind() == EmotionGrowthTables.Kind.NORMAL) {
                        factor *= LOVE_FEAR_MULT[Math.min(5, levelOf(progress(stack, 1)))];
                     }

                     double xp = (double)def.xp() * (double)times * factor;
                     CompoundTag accTag = acc(stack);
                     double pending = accTag.getDouble(key) + xp;
                     step = (int)Math.floor(pending);
                     if (step < 0) {
                        step = 0;
                     }

                     accTag.putDouble(key, pending - (double)step);
                     if (def.kind() == EmotionGrowthTables.Kind.KEY) {
                        g.putInt("kl_" + eventId, curLvl);
                     }
                  }

                  g.putLong("t_" + eventId, now);
                  g.putInt("c_" + eventId, g.getInt("c_" + eventId) + times);
                  if (idx == 6) {
                     g.putInt("s_joy", g.getInt("s_joy") + times);
                     if (g.getBoolean("tripFar")) {
                        g.putBoolean("tripHarvest", true);
                     }
                  }

                  if ("love_sleep".equals(eventId)) {
                     g.putInt("s_love_sleep", g.getInt("s_love_sleep") + times);
                  }

                  if ("yearning_memory".equals(eventId)) {
                     g.putLong("memAt", now);
                     g.putDouble("memX", player.getX());
                     g.putDouble("memY", player.getY());
                     g.putDouble("memZ", player.getZ());
                     g.putString("memDim", dimKey(player));
                  }

                  EmotionGateState.markUsed(stack, now);
                  if (step > 0) {
                     applyPositive(player, stack, idx, step);
                  }

                  if (idx == 6) {
                     noteYearningMemory(player, stack, now);
                  }

                  if (def.kind() == EmotionGrowthTables.Kind.FULL) {
                     Msg.important(player, "message.contract_spirit.emotion_full_done", Component.translatable("enchantment.contract_spirit." + key));
                  }

                  return true;
               }
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static void noteAction(ServerPlayer player, ItemStack stack, String eventOrAlias, int amount) {
      grantEvent(player, stack, alias(eventOrAlias), amount);
   }

   private static String alias(String id) {
      if (id == null) {
         return null;
      } else {
         String var10000;
         switch (id) {
            case "feed" -> var10000 = "loyalty_feed";
            case "gift" -> var10000 = "love_gift";
            case "kill" -> var10000 = "joy_kill";
            case "explore" -> var10000 = "joy_explore";
            case "sleep" -> var10000 = "love_sleep";
            case "travel" -> var10000 = "yearning_travel";
            default -> var10000 = id;
         }

         return var10000;
      }
   }

   public static void noteYearningMemory(ServerPlayer player, ItemStack stack, long now) {
      grantEvent(player, stack, "yearning_memory", 1);
   }

   public static int applyLoss(ServerPlayer player, ItemStack stack, int idx, int amount) {
      if (player != null && idx > 0 && idx < KEYS.length && amount > 0) {
         if (!active(stack)) {
            return 0;
         } else {
            int cur = progress(stack, idx);
            if (cur <= 0) {
               return 0;
            } else {
               double f = EmotionFixItem.rateFactor(stack, idx, -amount);
               if (combo(stack, 1, 3, 3)) {
                  f *= 0.8;
               }

               int amt = (int)Math.max(1L, Math.round((double)amount * f));
               setProgressInternal(player, stack, idx, cur - amt);
               return cur - progress(stack, idx);
            }
         }
      } else {
         return 0;
      }
   }

   public static void onBladeDropped(ServerPlayer player, ItemStack stack) {
      if (player != null && active(stack)) {
         long now = gameTime(player);
         EmotionGateState.ensureInit(stack, now);
         CompoundTag g = EmotionGateState.of(stack);
         if (g.getLong("dropAt") == 0L) {
            g.putLong("dropAt", now);
         }

         g.putInt("s_love_sleep", 0);
         g.putInt("s_joy", 0);
         g.putBoolean("journeyBroken", true);
         g.putLong("lastOppAt", now);
         applyLoss(player, stack, 1, 12);
         applyLoss(player, stack, 3, 12);
         Msg.action(player, "message.contract_spirit.emotion_abandoned");
      }
   }

   public static void onBladePickedUp(ServerPlayer player, ItemStack stack) {
      if (player != null && active(stack)) {
         long now = gameTime(player);
         CompoundTag g = EmotionGateState.peek(stack);
         if (g != null) {
            long dropAt = g.getLong("dropAt");
            if (dropAt > 0L) {
               long sep = Math.max(0L, now - dropAt);
               g.putLong("dropAt", 0L);
               g.putLong("sepTotal", g.getLong("sepTotal") + sep);
               if (sep >= 6000L) {
                  grantEvent(player, stack, "yearning_reunion", 1);
               }

               if (sep >= 6000L) {
                  grantEvent(player, stack, "hatred_abandoned", 1);
               }

               if (sep >= 72000L) {
                  grantEvent(player, stack, "yearning_long_reunion", 1);
               }

               if (sep >= 144000L) {
                  grantEvent(player, stack, "hatred_long_abandon", 1);
               }

               if (sep >= 144000L) {
                  grantEvent(player, stack, "hatred_full_reunion", 1);
               }

               if (sep >= 6000L && samePlace(stack, player, (double)32.0F)) {
                  grantEvent(player, stack, "yearning_full_reunion", 1);
               }

            }
         }
      }
   }

   private static boolean samePlace(ItemStack stack, ServerPlayer player, double r) {
      CompoundTag g = EmotionGateState.peek(stack);
      if (g != null && g.getLong("memAt") > 0L) {
         if (!dimKey(player).equals(g.getString("memDim"))) {
            return false;
         } else {
            double dx = player.getX() - g.getDouble("memX");
            double dy = player.getY() - g.getDouble("memY");
            double dz = player.getZ() - g.getDouble("memZ");
            return dx * dx + dy * dy + dz * dz <= r * r;
         }
      } else {
         return false;
      }
   }

   private static void setAnchor(CompoundTag g, ServerPlayer player) {
      g.putDouble("anchorX", player.getX());
      g.putDouble("anchorY", player.getY());
      g.putDouble("anchorZ", player.getZ());
      g.putString("anchorDim", dimKey(player));
   }

   private static double anchorDist(CompoundTag g, ServerPlayer player) {
      double dx = player.getX() - g.getDouble("anchorX");
      double dy = player.getY() - g.getDouble("anchorY");
      double dz = player.getZ() - g.getDouble("anchorZ");
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
   }

   private static boolean movedSince(ServerPlayer player, CompoundTag g, String prefix, double minDist) {
      if (!g.contains(prefix + "X")) {
         return true;
      } else if (!dimKey(player).equals(g.getString(prefix + "D"))) {
         return true;
      } else {
         double dx = player.getX() - g.getDouble(prefix + "X");
         double dy = player.getY() - g.getDouble(prefix + "Y");
         double dz = player.getZ() - g.getDouble(prefix + "Z");
         return dx * dx + dy * dy + dz * dz >= minDist * minDist;
      }
   }

   private static void rememberPos(ServerPlayer player, CompoundTag g, String prefix) {
      g.putDouble(prefix + "X", player.getX());
      g.putDouble(prefix + "Y", player.getY());
      g.putDouble(prefix + "Z", player.getZ());
      g.putString(prefix + "D", dimKey(player));
   }

   private static void forgetPos(CompoundTag g, String prefix) {
      g.remove(prefix + "X");
      g.remove(prefix + "Y");
      g.remove(prefix + "Z");
      g.remove(prefix + "D");
   }

   private static boolean hasThreat(ServerPlayer player, double r) {
      List<Monster> list = player.level().getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(r), (e) -> e.isAlive());
      return !list.isEmpty();
   }

   private static boolean hasStrongThreat(ServerPlayer player, double r) {
      for(Monster m : player.level().getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(r), (e) -> e.isAlive())) {
         if (m instanceof Creeper || m.getMaxHealth() >= 60.0F) {
            return true;
         }
      }

      return false;
   }

   public static void adjust(ServerPlayer player, ItemStack stack, int idx, int delta) {
      if (idx > 0 && idx < KEYS.length) {
         if (delta != 0 && stack != null && !stack.isEmpty() && !isPinned(stack) && hasSpirit(stack)) {
            long now = gameTime(player);
            EmotionGateState.ensureInit(stack, now);
            int old = progress(stack, idx);
            boolean mad = MadBladeHandler.isMad(stack);
            double factor = changeFactor(old, mad);
            factor *= EmotionFixItem.rateFactor(stack, idx, delta);
            if (delta > 0) {
               factor *= NamingSystem.growthMult(stack, idx);
            }

            double pending = acc(stack).getDouble(KEYS[idx]) + (double)delta * factor;
            int step = (int)pending;
            acc(stack).putDouble(KEYS[idx], pending - (double)step);
            if (step != 0) {
               if (step > 0) {
                  applyPositive(player, stack, idx, step);
               } else {
                  setProgressInternal(player, stack, idx, old + step);
               }

            }
         }
      }
   }

   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player var2 = event.player;
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (!player.level().isClientSide()) {
               long now = gameTime(player);
               CompoundTag pd = player.getPersistentData();
               if (pd.getLong("cti_emo_tick") != now) {
                  pd.putLong("cti_emo_tick", now);
                  ArtSystem.tick(player);
                  if (now % 100L == 0L) {
                     stripLegacyEmotionEnchants(player);
                     decayInventory(player, now);
                  }

                  ItemStack held = player.getMainHandItem();
                  trackSwap(player, held, now);
                  tickSleep(player, held, now);
                  if (active(held)) {
                     EmotionGateState.ensureInit(held, now);
                     if (!isPinned(held)) {
                        tickEveryTick(player, held, now);
                        if (now % 20L == 0L) {
                           tick20(player, held, now);
                        }

                        if (now % 100L == 0L) {
                           tick100(player, held, now);
                        }

                        if (now % 600L == 0L) {
                           tick600(player, held, now);
                        }

                     }
                  }
               }
            }
         }
      }
   }

   private static void trackSwap(ServerPlayer player, ItemStack held, long now) {
      if (isBlade(held) && hasSpirit(held)) {
         EmotionGateState.ensureInit(held, now);
         String uid = EmotionGateState.uid(held);
         CompoundTag pd = player.getPersistentData();
         String lastUid = pd.getString("cti_emo_uid");
         if (!uid.equals(lastUid) && !lastUid.isEmpty()) {
            ItemStack old = findBlade(player, lastUid);
            if (old != null) {
               EmotionGateState.ensureInit(old, now);
               CompoundTag og = EmotionGateState.of(old);
               og.putLong("lastSwap", now);
               og.putLong("journeyStart", now);
               og.putBoolean("journeyBroken", true);
               og.putBoolean("tripFar", false);
               og.putBoolean("tripHarvest", false);
               og.putInt("s_love_sleep", 0);
               if (now - og.getLong("lastOppAt") >= 24000L) {
                  og.putLong("lastOppAt", now);
               }

               applyLoss(player, old, 3, 6);
               applyLoss(player, old, 1, 4);
            }
         }

         if (!uid.equals(lastUid)) {
            pd.putString("cti_emo_uid", uid);
            CompoundTag g = EmotionGateState.of(held);
            g.putLong("journeyStart", now);
            g.putLong("lastSwap", now);
            g.putBoolean("journeyBroken", false);
            g.putBoolean("tripFar", false);
            g.putBoolean("tripHarvest", false);
            setAnchor(g, player);
            g.putLong("carryAt", 0L);
         }

      }
   }

   private static ItemStack findBlade(ServerPlayer player, String uid) {
      for(ItemStack s : player.getInventory().items) {
         if (isBlade(s) && hasSpirit(s) && uid.equals(EmotionGateState.uid(s))) {
            return s;
         }
      }

      return null;
   }

   private static void tickSleep(ServerPlayer player, ItemStack held, long now) {
      CompoundTag pd = player.getPersistentData();
      if (player.isSleeping()) {
         if (pd.getLong("cti_emo_sleep_at") == 0L) {
            pd.putLong("cti_emo_sleep_at", now);
         }

         if (active(held) && player.getMaxHealth() > 0.0F && player.getHealth() / player.getMaxHealth() <= 0.5F) {
            EmotionGateState.of(held).putBoolean("guardPending", true);
         }

      } else {
         long sleepAt = pd.getLong("cti_emo_sleep_at");
         if (sleepAt != 0L) {
            pd.putLong("cti_emo_sleep_at", 0L);
            if (player.isAlive() && now > sleepAt) {
               boolean fullNight = player.level().isDay() && now - sleepAt >= 20L;
               if (fullNight) {
                  if (active(held)) {
                     if (grantEvent(player, held, "love_sleep", 1)) {
                        CompoundTag g = EmotionGateState.of(held);
                        long dangerAt = pd.getLong("cti_emo_danger_at");
                        if (dangerAt > 0L && now - dangerAt <= 12000L) {
                           grantEvent(player, held, "love_danger_return", 1);
                        }

                        if (g.getBoolean("guardPending")) {
                           grantEvent(player, held, "love_guard_full_sleep", 1);
                           g.putBoolean("guardPending", false);
                        }

                        g.putLong("sleepAt", now);
                        g.putString("sleepDim", dimKey(player));
                     }
                  }
               }
            }
         }
      }
   }

   private static void tickEveryTick(ServerPlayer player, ItemStack stack, long now) {
      CompoundTag g = EmotionGateState.of(stack);
      if (g.getInt("obsDead") == 1 && player.isAlive()) {
         g.putInt("obsDead", 0);
         g.putInt("obsRose", 1);
         grantEvent(player, stack, "obsession_reclaim", 1);
         grantEvent(player, stack, "obsession_full_rise", 1);
      }

      if (g.getLong("dropAt") > 0L) {
         onBladePickedUp(player, stack);
      }

      long standAt = g.getLong("standAt");
      if (standAt > 0L) {
         long d = now - standAt;
         if (d >= 200L) {
            g.putLong("standAt", 0L);
            if (player.isAlive()) {
               grantEvent(player, stack, "loyalty_stand", 1);
            }
         } else if (d > 2400L) {
            g.putLong("standAt", 0L);
         }
      }

      if (now - g.getLong("lastUse") >= 24000L) {
         grantEvent(player, stack, "hatred_neglect", 1);
      }

   }

   private static void tick20(ServerPlayer player, ItemStack stack, long now) {
      CompoundTag g = EmotionGateState.of(stack);
      boolean threat = hasThreat(player, (double)12.0F);
      boolean strong = hasStrongThreat(player, (double)12.0F);
      float maxHp = Math.max(1.0F, player.getMaxHealth());
      float ratio = player.getHealth() / maxHp;
      if (strong) {
         grantEvent(player, stack, "fear_strong", 1);
      }

      if (threat) {
         if (g.getLong("threatAt") == 0L) {
            g.putLong("threatAt", now);
         }

         if (ratio <= 0.4F) {
            grantEvent(player, stack, "fear_low_hp", 1);
         }

         if (strong) {
            grantEvent(player, stack, "fear_pressure", 1);
         }
      } else {
         long threatAt = g.getLong("threatAt");
         if (threatAt > 0L) {
            g.putLong("threatAt", 0L);
            if (now - threatAt >= 1200L) {
               grantEvent(player, stack, "fear_standoff", 1);
            }
         }
      }

      if (!threat && ratio >= 0.6F) {
         grantEvent(player, stack, "love_safe_hold", 1);
         noteYearningMemory(player, stack, now);
      }

      if (g.getBoolean("lowRun")) {
         if (!threat && ratio >= 0.6F) {
            g.putBoolean("lowRun", false);
            grantEvent(player, stack, "fear_full_escape", 1);
         } else if (now - g.getLong("lowRunAt") > 12000L) {
            g.putBoolean("lowRun", false);
         }
      }

   }

   private static void tick100(ServerPlayer player, ItemStack stack, long now) {
      CompoundTag g = EmotionGateState.of(stack);
      String dim = dimKey(player);
      if (g.contains("anchorDim") && dim.equals(g.getString("anchorDim"))) {
         double dist = anchorDist(g, player);
         if (dist >= (double)500.0F) {
            g.putBoolean("tripFar", true);
         }

         if (dist >= (double)100.0F && movedSince(player, g, "expA", (double)80.0F) && grantEvent(player, stack, "joy_explore", 1)) {
            rememberPos(player, g, "expA");
         }

         if (dist >= (double)300.0F && movedSince(player, g, "expB", (double)80.0F) && grantEvent(player, stack, "yearning_travel", 1)) {
            rememberPos(player, g, "expB");
         }

         if (g.getBoolean("tripFar") && g.getBoolean("tripHarvest") && dist <= (double)48.0F) {
            float ratio = player.getHealth() / Math.max(1.0F, player.getMaxHealth());
            if (ratio >= 0.6F && !hasThreat(player, (double)12.0F)) {
               grantEvent(player, stack, "joy_full_loop", 1);
               g.putBoolean("tripFar", false);
               g.putBoolean("tripHarvest", false);
               setAnchor(g, player);
            }
         }

      } else {
         setAnchor(g, player);
         forgetPos(g, "expA");
         forgetPos(g, "expB");
      }
   }

   private static void tick600(ServerPlayer player, ItemStack stack, long now) {
      CompoundTag g = EmotionGateState.of(stack);
      long carryAt = g.getLong("carryAt");
      if (carryAt == 0L) {
         g.putLong("carryAt", now);
         g.putDouble("carryX", player.getX());
         g.putDouble("carryY", player.getY());
         g.putDouble("carryZ", player.getZ());
      } else if (now - carryAt >= 24000L) {
         double dx = player.getX() - g.getDouble("carryX");
         double dy = player.getY() - g.getDouble("carryY");
         double dz = player.getZ() - g.getDouble("carryZ");
         double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
         if (d >= (double)100.0F) {
            if (grantEvent(player, stack, "loyalty_carry", 1)) {
               g.putLong("carryAt", now);
               g.putDouble("carryX", player.getX());
               g.putDouble("carryY", player.getY());
               g.putDouble("carryZ", player.getZ());
            }
         } else if (now - carryAt >= 48000L) {
            g.putLong("carryAt", now);
            g.putDouble("carryX", player.getX());
            g.putDouble("carryY", player.getY());
            g.putDouble("carryZ", player.getZ());
         }

      }
   }

   private static void stripLegacyEmotionEnchants(ServerPlayer player) {
      boolean changed = false;
      for(ItemStack s : player.getInventory().items) {
         changed |= EmotionEnchantHandler.stripLegacy(s);
      }
      for(ItemStack s : player.getInventory().offhand) {
         changed |= EmotionEnchantHandler.stripLegacy(s);
      }
      if (changed) {
         player.getInventory().setChanged();
      }
   }

   private static void decayInventory(ServerPlayer player, long now) {
      for(ItemStack s : player.getInventory().items) {
         if (isBlade(s) && hasSpirit(s) && !isPinned(s)) {
            processDecay(player, s, now);
         }
      }

   }

   private static void processDecay(ServerPlayer player, ItemStack stack, long now) {
      EmotionGateState.ensureInit(stack, now);
      CompoundTag g = EmotionGateState.of(stack);
      long day = now / 24000L;
      long prev = g.getLong("decayDay");
      if (prev == 0L) {
         g.putLong("decayDay", day);
      } else if (day > prev) {
         long lastUse = g.getLong("lastUse");
         long firstUnmaintainedDay = lastUse / 24000L + 1L;
         long from = Math.max(prev + 1L, firstUnmaintainedDay);
         g.putLong("decayDay", day);
         if (day >= from) {
            long days = Math.min(30L, day - from + 1L);
            boolean steady = combo(stack, 1, 3, 3);

            for(int idx = 1; idx < KEYS.length; ++idx) {
               int p = progress(stack, idx);
               if (p > 0) {
                  double f = EmotionFixItem.rateFactor(stack, idx, -1);
                  int perDay = (int)Math.max(1L, Math.round((steady ? (double)3.0F : (double)4.0F) * f));
                  if (idx == 4) {
                     int loveLvl = levelOf(progress(stack, 1));
                     if (loveLvl >= 4) {
                        perDay += loveLvl - 3;
                     }
                  }

                  int total = (int)Math.min((long)p, days * (long)perDay);
                  if (total > 0) {
                     setProgressInternal(player, stack, idx, p - total);
                  }
               }
            }

         }
      }
   }

   public static void onLivingDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer victim = (ServerPlayer)var2;
            ItemStack held = victim.getMainHandItem();
            if (active(held)) {
               long now = gameTime(victim);
               EmotionGateState.ensureInit(held, now);
               CompoundTag g = EmotionGateState.of(held);
               g.putInt("obsDead", 1);
               g.putInt("s_love_sleep", 0);
               g.putInt("s_joy", 0);
               g.putBoolean("journeyBroken", true);
               if (g.getLong("dropAt") == 0L) {
                  g.putLong("dropAt", now);
               }

               grantEvent(victim, held, "obsession_death", 1);
            }
         } else if (!(event.getEntity() instanceof Player)) {
            Entity srcEntity = event.getSource().getEntity();
            if (srcEntity instanceof ServerPlayer) {
               ServerPlayer player = (ServerPlayer)srcEntity;
               ItemStack held = player.getMainHandItem();
               if (active(held)) {
                  long now = gameTime(player);
                  Entity se = event.getSource().getEntity();
                  if (se == player) {
                     LivingEntity victim = event.getEntity();
                     grantEvent(player, held, "joy_kill", 1);
                     if (victim.getMaxHealth() >= 60.0F) {
                        grantEvent(player, held, "joy_great", 1);
                     }

                     grantEvent(player, held, "loyalty_battle", 1);
                     CompoundTag pd = player.getPersistentData();
                     String avenger = pd.getString("cti_emo_avenger");
                     long avAt = pd.getLong("cti_emo_avenger_at");
                     if (avAt > 0L && now - avAt <= 6000L && avenger.equals(victim.getUUID().toString())) {
                        pd.putString("cti_emo_avenger", "");
                        pd.putLong("cti_emo_avenger_at", 0L);
                        grantEvent(player, held, "hatred_avenged", 1);
                     }

                  }
               }
            }
         }
      }
   }

   public static void onLivingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            ItemStack held = player.getMainHandItem();
            if (active(held)) {
               long now = gameTime(player);
               if (event.getSource().getEntity() != player) {
                  CompoundTag pd = player.getPersistentData();
                  if (pd.getLong("cti_emo_hurt_cd") != now) {
                     pd.putLong("cti_emo_hurt_cd", now);
                     EmotionGateState.ensureInit(held, now);
                     CompoundTag g = EmotionGateState.of(held);
                     grantEvent(player, held, "fear_struck", 1);
                     grantEvent(player, held, "hatred_struck", 1);
                     Entity attacker = event.getSource().getEntity();
                     if (attacker instanceof LivingEntity) {
                        LivingEntity le = (LivingEntity)attacker;
                        if (le != player) {
                           pd.putString("cti_emo_avenger", le.getUUID().toString());
                           pd.putLong("cti_emo_avenger_at", now);
                        }
                     }

                     float after = player.getHealth() - event.getAmount();
                     if (after > 0.0F && after <= 4.0F) {
                        grantEvent(player, held, "obsession_near_death", 1);
                     }

                     float maxHp = Math.max(1.0F, player.getMaxHealth());
                     float ratio = after / maxHp;
                     if (after > 0.0F && ratio <= 0.4F) {
                        grantEvent(player, held, "fear_low_hp", 1);
                     }

                     boolean threat = hasThreat(player, (double)12.0F);
                     if (after > 0.0F && threat) {
                        g.putLong("standAt", now);
                        if (after <= 4.0F || ratio <= 0.4F) {
                           g.putBoolean("lowRun", true);
                           g.putLong("lowRunAt", now);
                        }
                     }

                     if (ratio <= 0.5F) {
                        pd.putLong("cti_emo_danger_at", now);
                     }

                  }
               }
            }
         }
      }
   }
}
