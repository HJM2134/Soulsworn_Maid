package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.IContractWeapon;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

public final class AppearanceFx {
   private static final int[] COLORS = new int[]{12575743, 16748469, 9050650, 16766046, 4852244, 13163752, 13166698};
   private static final int F_YEARNING = 0;
   private static final int F_LOVE = 1;
   private static final int F_OBSESSION = 2;
   private static final int F_LOYALTY = 3;
   private static final int F_HATRED = 4;
   private static final int F_FEAR = 5;
   private static final int F_JOY = 6;
   private static final int[] FORM_COLORS = new int[]{16771504, 16747084, 12114175, 16770736};
   private static final int GOLD = 16771504;

   private AppearanceFx() {
   }

   private static DustParticleOptions dust(int rgb, float size) {
      return new DustParticleOptions(new Vector3f((float)(rgb >> 16 & 255) / 255.0F, (float)(rgb >> 8 & 255) / 255.0F, (float)(rgb & 255) / 255.0F), size);
   }

   private static void ring(ServerLevel level, ParticleOptions p, double cx, double cy, double cz, double r, int n, double phase) {
      for(int i = 0; i < n; ++i) {
         double a = phase + (Math.PI * 2D) * (double)i / (double)n;
         level.sendParticles(p, cx + Math.cos(a) * r, cy, cz + Math.sin(a) * r, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
      }

   }

   public static int dominantIndex(ItemStack stack) {
      int[] lv = SoulAppearance.levelsOf(stack);
      int best = 1;
      int bestLv = -1;

      for(int i = 1; i < lv.length && i < COLORS.length; ++i) {
         if (lv[i] > bestLv) {
            bestLv = lv[i];
            best = i;
         }
      }

      return best;
   }

   private static int formColor(int form) {
      return form >= 0 && form < FORM_COLORS.length ? FORM_COLORS[form] : 16771504;
   }

   private static int colorForFormName(String form) {
      if (form == null) {
         return 16771504;
      } else {
         int var10000;
         switch (form) {
            case "love":
               var10000 = 16748469;
               break;
            case "loyalty":
               var10000 = 16766046;
               break;
            case "yearning":
               var10000 = 12575743;
               break;
            case "obsession":
               var10000 = 9050650;
               break;
            case "hatred":
            case "slain":
               var10000 = 4852244;
               break;
            case "fear":
            case "dread":
               var10000 = 13163752;
               break;
            case "joy":
               var10000 = 13166698;
               break;
            case "supreme":
               var10000 = 16771504;
               break;
            case "mad":
               var10000 = 8011007;
               break;
            case "twin":
               var10000 = 10148095;
               break;
            case "gluttony":
               var10000 = 15245628;
               break;
            default:
               var10000 = 16771504;
         }

         return var10000;
      }
   }

   public static void ambient(ServerPlayer player, ItemStack stack, IContractWeapon cw, int lvl) {
      if (player != null && stack != null && !stack.isEmpty() && cw != null && lvl > 0) {
         Level var5 = player.level();
         if (var5 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var5;
            RandomSource var23 = player.getRandom();
            long t = (long)player.tickCount;
            int idx = dominantIndex(stack);
            int color = COLORS[idx];
            double x = player.getX();
            double y = player.getY() + 1.05;
            double z = player.getZ();
            DustParticleOptions emo = dust(color, 0.55F + 0.08F * (float)lvl);
            if (lvl == 1) {
               if (var23.nextFloat() < 0.35F) {
                  level.sendParticles(emo, x, y, z, 1, 0.2, 0.3, 0.2, 0.01);
               }
            } else if (lvl == 2) {
               level.sendParticles(emo, x, y, z, 2, 0.3, 0.4, 0.3, 0.01);
            } else if (lvl == 3) {
               level.sendParticles(emo, x, y, z, 3, 0.35, 0.45, 0.35, 0.01);
               ring(level, emo, x, y + 0.1, z, 0.95, 4, (double)t * 0.08);
            } else if (lvl == 4) {
               level.sendParticles(emo, x, y, z, 4, 0.4, (double)0.5F, 0.4, 0.01);
               ring(level, emo, x, y + 0.1, z, 1.05, 6, (double)t * 0.1);
               ring(level, emo, x, y - 0.35, z, 0.7, 3, (double)(-t) * 0.14);
            } else {
               level.sendParticles(emo, x, y, z, 6, 0.45, 0.55, 0.45, 0.01);
               ring(level, emo, x, y + 0.1, z, 1.2, 8, (double)t * 0.12);
               ring(level, emo, x, y - 0.4, z, 0.8, 4, (double)(-t) * 0.18);
               if (t % 100L == 0L) {
                  level.sendParticles(ParticleTypes.FLASH, x, y, z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
               }
            }

            emotionSig(level, idx, x, y, z, lvl, var23);
            int form = cw.getForm();
            int fst = SpiritForm.stage(cw);
            if (form != 0 && fst > 0) {
               DustParticleOptions fc = dust(formColor(form), 0.8F);
               ring(level, fc, x, y + (double)0.25F, z, 1.3, 2 + Math.min(3, fst), (double)t * 0.16);
               if (form == 1 && fst >= 4) {
                  level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y + 0.3, z, 1, 0.4, 0.2, 0.4, (double)0.0F);
               } else if (form == 2) {
                  level.sendParticles(ParticleTypes.END_ROD, x, y + 0.7, z, fst >= 4 ? 2 : 1, 0.4, 0.3, 0.4, (double)0.0F);
               } else if (form == 3) {
                  level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.3, z, fst >= 4 ? 2 : 1, 0.4, 0.4, 0.4, (double)0.0F);
               }
            }

            int tier = NamingSystem.tier(stack);
            if (tier >= 2) {
               int n = tier == 2 ? 2 : (tier == 3 ? 4 : 6);
               double r = tier >= 3 ? 0.55 : 0.8;
               ring(level, dust(16771504, 0.7F), x, y + (double)1.25F, z, r, n, (double)(-t) * 0.1);
               if (tier >= 3) {
                  level.sendParticles(ParticleTypes.END_ROD, x, y + 1.4, z, 1, 0.2, 0.15, 0.2, (double)0.0F);
               }

               if (tier >= 4 && t % 60L == 0L) {
                  level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 1.1, z, 2, 0.35, 0.3, 0.35, 0.02);
               }
            }

            if (TwinBladeHandler.isTwin(stack)) {
               ring(level, dust(10148095, 0.8F), x, y + 0.3, z, 1.1, 3, (double)(-t) * 0.14);
            } else if (MadBladeHandler.isMad(stack)) {
               int rc = COLORS[var23.nextInt(COLORS.length)];
               level.sendParticles(dust(rc, 0.9F), x, y + 0.2, z, 2, 0.4, (double)0.5F, 0.4, 0.05);
               level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 1, (double)0.25F, (double)0.25F, (double)0.25F, 0.02);
            } else if (GluttonyHandler.isGluttony(stack)) {
               level.sendParticles(dust(15245628, 0.8F), x, y + 0.1, z, 2, 0.3, 0.35, 0.3, 0.01);
               if (t % 60L == 0L) {
                  level.sendParticles(ParticleTypes.CRIT, x, y, z, 2, 0.3, 0.3, 0.3, 0.02);
               }
            }

            if (cw.isUnionActive()) {
               ring(level, dust(16766826, 0.85F), x, y + 1.6, z, 0.9, 5, (double)t * 0.2);
               level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.4, z, 2, 0.3, 0.4, 0.3, 0.01);
            }

         }
      }
   }

   private static void emotionSig(ServerLevel level, int idx, double x, double y, double z, int lvl, RandomSource rnd) {
      int n = lvl >= 4 ? 2 : 1;
      switch (idx) {
         case 0:
            level.sendParticles(ParticleTypes.END_ROD, x, y + (double)0.25F, z, n, 0.35, 0.4, 0.35, 0.005);
            if (lvl >= 3) {
               level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 0.4, z, 1, 0.3, 0.3, 0.3, (double)0.0F);
            }
            break;
         case 1:
            level.sendParticles(ParticleTypes.HEART, x, y + 0.1, z, n, 0.3, 0.35, 0.3, (double)0.0F);
            break;
         case 2:
            level.sendParticles(ParticleTypes.SMOKE, x, y - 0.1, z, n, 0.3, (double)0.25F, 0.3, 0.005);
            if (lvl >= 3) {
               level.sendParticles(ParticleTypes.CRIT, x, y, z, n, (double)0.25F, 0.3, (double)0.25F, 0.02);
            }
            break;
         case 3:
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, n, 0.35, 0.4, 0.35, 0.01);
            if (lvl >= 4) {
               level.sendParticles(ParticleTypes.GLOW, x, y + 0.2, z, 1, 0.3, 0.3, 0.3, (double)0.0F);
            }
            break;
         case 4:
            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, n, 0.3, 0.3, 0.3, 0.005);
            if (lvl >= 4) {
               level.sendParticles(ParticleTypes.SOUL, x, y, z, 1, (double)0.25F, 0.3, (double)0.25F, 0.01);
            }
            break;
         case 5:
            level.sendParticles(ParticleTypes.CLOUD, x, y + 0.1, z, n, 0.3, (double)0.25F, 0.3, 0.005);
            if (lvl >= 3) {
               level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 0.3, z, 1, 0.3, 0.3, 0.3, (double)0.0F);
            }
            break;
         default:
            level.sendParticles(ParticleTypes.NOTE, x, y + 0.2, z, n, 0.35, 0.4, 0.35, (double)0.0F);
            if (lvl >= 3) {
               level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.1, z, 1, 0.35, 0.35, 0.35, (double)0.0F);
            }
      }

   }

   public static void levelChanged(ServerPlayer player, ItemStack stack, int idx, int oldLvl, int newLvl, boolean up) {
      if (player != null) {
         Level var7 = player.level();
         if (var7 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var7;
            int var16 = COLORS[Math.max(0, Math.min(COLORS.length - 1, idx))];
            double x = player.getX();
            double y = player.getY() + 0.9;
            double z = player.getZ();
            if (!up) {
               level.sendParticles(ParticleTypes.SMOKE, x, y, z, 8, 0.4, 0.4, 0.4, 0.01);
               ring(level, dust(10132122, 0.6F), x, y, z, 0.45, 6, (double)0.0F);
               return;
            }

            int delta = Math.max(1, newLvl - oldLvl);

            for(int k = 0; k < delta; ++k) {
               ring(level, dust(var16, 0.9F), x, y + (double)k * (double)0.25F, z, 0.85 + (double)k * 0.15, 10, (double)k * 0.3);
            }

            switch (idx) {
               case 0:
                  level.sendParticles(ParticleTypes.END_ROD, x, y, z, 16, (double)0.5F, 0.6, (double)0.5F, 0.03);
                  level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 0.2, z, 10, (double)0.5F, (double)0.5F, (double)0.5F, 0.01);
                  break;
               case 1:
                  level.sendParticles(ParticleTypes.HEART, x, y - 0.2, z, 12, 0.2, 0.05, 0.2, 0.08);
                  level.sendParticles(ParticleTypes.CHERRY_LEAVES, x, y + 0.3, z, 8, (double)0.5F, 0.4, (double)0.5F, 0.02);
                  break;
               case 2:
                  level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 12, (double)0.5F, 0.4, (double)0.5F, 0.01);
                  level.sendParticles(ParticleTypes.CRIT, x, y, z, 14, (double)0.5F, (double)0.5F, (double)0.5F, 0.06);
                  break;
               case 3:
                  level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 16, (double)0.5F, (double)0.5F, (double)0.5F, 0.03);
                  level.sendParticles(ParticleTypes.GLOW, x, y + 0.2, z, 10, (double)0.5F, (double)0.5F, (double)0.5F, 0.02);
                  break;
               case 4:
                  level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 14, 0.6, 0.4, 0.6, 0.01);
                  level.sendParticles(ParticleTypes.SOUL, x, y, z, 10, (double)0.5F, (double)0.5F, (double)0.5F, 0.02);
                  break;
               case 5:
                  level.sendParticles(ParticleTypes.CLOUD, x, y, z, 14, (double)0.5F, 0.4, (double)0.5F, 0.01);
                  level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 0.2, z, 12, (double)0.5F, (double)0.5F, (double)0.5F, 0.01);
                  break;
               default:
                  level.sendParticles(ParticleTypes.NOTE, x, y, z, 14, (double)0.5F, (double)0.5F, (double)0.5F, 0.02);
                  level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 12, (double)0.5F, (double)0.5F, (double)0.5F, 0.02);
            }

            if (newLvl >= 5) {
               level.sendParticles(ParticleTypes.FLASH, x, y + 0.4, z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
            }

            return;
         }
      }

   }

   public static void namingUp(ServerPlayer player, ItemStack stack, int tier) {
      if (player != null) {
         Level var4 = player.level();
         if (var4 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var4;
            double var11 = player.getX();
            double y = player.getY() + (double)1.0F;
            double z = player.getZ();
            byte var10000;
            switch (tier) {
               case 1 -> var10000 = 5;
               case 2 -> var10000 = 8;
               case 3 -> var10000 = 12;
               default -> var10000 = 14;
            }

            int n = var10000;
            ring(level, dust(16771504, 0.9F), var11, y, z, 0.8, n, (double)0.0F);
            level.sendParticles(ParticleTypes.END_ROD, var11, y, z, Math.max(2, n / 2), (double)0.5F, 0.6, (double)0.5F, 0.02);
            if (tier >= 3) {
               ring(level, dust(COLORS[dominantIndex(stack)], 0.8F), var11, y + 0.4, z, (double)1.0F, n, 0.3);
               level.sendParticles(ParticleTypes.ENCHANT, var11, y, z, 12, 0.6, 0.6, 0.6, 0.4);
            }

            if (tier >= 4) {
               level.sendParticles(ParticleTypes.FLASH, var11, y + 0.3, z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
               level.sendParticles(ParticleTypes.ELECTRIC_SPARK, var11, y + 0.2, z, 14, (double)0.5F, (double)0.5F, (double)0.5F, 0.03);
            }

            return;
         }
      }

   }

   public static void polarize(ServerPlayer player, ItemStack stack, String form) {
      if (player != null) {
         Level var4 = player.level();
         if (var4 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var4;
            int var12 = colorForFormName(form);
            double x = player.getX();
            double y = player.getY() + (double)1.0F;
            double z = player.getZ();
            level.sendParticles(dust(var12, 1.0F), x, y, z, 40, 0.7, 0.8, 0.7, 0.05);
            level.sendParticles(ParticleTypes.ENCHANT, x, y + 0.2, z, 40, 0.8, 0.8, 0.8, 0.4);

            for(int k = 0; k < 3; ++k) {
               ring(level, dust(var12, 0.95F), x, y - 0.3 + (double)k * 0.4, z, 1.2 + (double)k * (double)0.25F, 12, (double)k * 0.26);
            }

            level.sendParticles(ParticleTypes.END_ROD, x, y + 0.3, z, 20, 0.6, 0.8, 0.6, 0.03);
            level.sendParticles(ParticleTypes.FLASH, x, y + 0.3, z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
            return;
         }
      }

   }

   public static void formSettled(ServerPlayer player, ItemStack stack, int form) {
      if (player != null) {
         Level var4 = player.level();
         if (var4 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var4;
            if (form > 0 && form <= 3) {
               int color = formColor(form);
               double x = player.getX();
               double y = player.getY() + (double)1.0F;
               double z = player.getZ();
               level.sendParticles(dust(color, 0.95F), x, y, z, 24, (double)0.5F, 0.6, (double)0.5F, 0.03);
               ring(level, dust(color, 0.9F), x, y, z, (double)1.0F, 10, (double)0.0F);
               ring(level, dust(color, 0.8F), x, y + 0.35, z, 0.65, 6, 0.4);
               level.sendParticles(ParticleTypes.END_ROD, x, y + 0.2, z, 8, 0.4, (double)0.5F, 0.4, 0.02);
               return;
            }
         }
      }

   }

   public static void unionStart(ServerPlayer player, ItemStack stack) {
      if (player != null) {
         Level var3 = player.level();
         if (var3 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var3;
            int var10 = COLORS[dominantIndex(stack)];
            double x = player.getX();
            double y = player.getY() + 1.05;
            double z = player.getZ();
            ring(level, dust(16766826, 0.95F), x, y, z, 1.1, 12, (double)0.0F);
            ring(level, dust(var10, 0.9F), x, y + 0.4, z, (double)0.75F, 8, 0.3);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.2, z, 12, (double)0.5F, 0.7, (double)0.5F, 0.02);
            return;
         }
      }

   }

   public static void unionEnd(ServerPlayer player, ItemStack stack, boolean backlash) {
      if (player != null) {
         Level var4 = player.level();
         if (var4 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var4;
            double var10 = player.getX();
            double y = player.getY() + 1.05;
            double z = player.getZ();
            ring(level, dust(16766826, 0.8F), var10, y, z, 0.55, 8, (double)0.0F);
            level.sendParticles(ParticleTypes.END_ROD, var10, y, z, 10, 0.4, (double)0.5F, 0.4, 0.01);
            if (backlash) {
               level.sendParticles(dust(4852244, 0.9F), var10, y, z, 12, 0.4, (double)0.5F, 0.4, 0.02);
               level.sendParticles(ParticleTypes.LARGE_SMOKE, var10, y, z, 8, 0.4, 0.4, 0.4, 0.01);
            }

            return;
         }
      }

   }

   public static void hit(ServerPlayer player, ItemStack stack, double x, double y, double z) {
      if (player != null) {
         Level var9 = player.level();
         if (var9 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var9;
            int var10 = dominantIndex(stack);
            level.sendParticles(dust(COLORS[var10], 0.95F), x, y, z, 3, 0.3, 0.3, 0.3, 0.02);
            switch (var10) {
               case 0 -> level.sendParticles(ParticleTypes.END_ROD, x, y, z, 1, (double)0.25F, (double)0.25F, (double)0.25F, 0.01);
               case 1 -> level.sendParticles(ParticleTypes.HEART, x, y, z, 1, (double)0.25F, (double)0.25F, (double)0.25F, (double)0.0F);
               case 2 -> level.sendParticles(ParticleTypes.CRIT, x, y, z, 2, (double)0.25F, (double)0.25F, (double)0.25F, 0.03);
               case 3 -> level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 2, (double)0.25F, (double)0.25F, (double)0.25F, 0.02);
               case 4 -> level.sendParticles(ParticleTypes.SMOKE, x, y, z, 2, (double)0.25F, (double)0.25F, (double)0.25F, 0.01);
               case 5 -> level.sendParticles(ParticleTypes.CLOUD, x, y, z, 1, (double)0.25F, (double)0.25F, (double)0.25F, 0.01);
               default -> level.sendParticles(ParticleTypes.NOTE, x, y, z, 1, (double)0.25F, (double)0.25F, (double)0.25F, (double)0.0F);
            }

            return;
         }
      }

   }

   public static void projectionAppear(ServerPlayer player, Entity proj, ItemStack held) {
      if (player != null && proj != null) {
         Level var4 = player.level();
         if (var4 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var4;
            int var5 = dominantIndex(held);
            level.sendParticles(dust(COLORS[var5], 0.8F), proj.getX(), proj.getY() + (double)1.0F, proj.getZ(), 8, 0.35, (double)0.5F, 0.35, 0.02);
            level.sendParticles(ParticleTypes.END_ROD, proj.getX(), proj.getY() + (double)1.0F, proj.getZ(), 3, (double)0.25F, 0.4, (double)0.25F, 0.005);
            return;
         }
      }

   }

   public static void projection(ServerPlayer player, Entity proj, ItemStack held, IContractWeapon cw) {
      if (player != null && proj != null && held != null && !held.isEmpty() && cw != null) {
         Level var5 = player.level();
         if (var5 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var5;
            int lvl = cw.getSpiritLevel();
            if (lvl > 1) {
               int idx = dominantIndex(held);
               double x = proj.getX();
               double y = proj.getY() + (double)1.0F;
               double z = proj.getZ();
               if (player.tickCount % 20 == 0) {
                  level.sendParticles(dust(COLORS[idx], 0.6F), x, y, z, 1, (double)0.25F, 0.3, (double)0.25F, (double)0.0F);
                  if (lvl >= 3) {
                     emotionSig(level, idx, x, y, z, lvl, player.getRandom());
                  }

                  int form = cw.getForm();
                  int fst = SpiritForm.stage(cw);
                  if (form != 0 && fst >= 3) {
                     ring(level, dust(formColor(form), 0.75F), x, y + 0.15, z, 0.6, 2 + Math.min(3, fst), (double)(-player.tickCount) * 0.1);
                  }
               }

               int tier = NamingSystem.tier(held);
               if (tier >= 3 && player.tickCount % 40 == 0) {
                  ring(level, dust(16771504, 0.7F), x, y + 1.15, z, 0.45, 4, (double)(-player.tickCount) * 0.1);
               }

            }
         }
      }
   }
}
