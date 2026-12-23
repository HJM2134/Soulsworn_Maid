package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.util.SpiritPresence;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class ArtSystem {
   public static final String ARTS_KEY = "CTArts";
   private static final String VER = "ver";
   private static final String RECORDS = "records";
   private static final String HISTORY = "history";
   private static final String RESOURCES = "resources";
   private static final String FORMS_KEY = "forms";
   private static final String NAMES = "names";
   private static final String TITLES = "titles";
   public static final int VERSION = 1;
   public static final int MAX_PROGRESS = 1000;
   public static final String SA = "sa";
   public static final String SB = "sb";
   public static final String SE = "se";
   public static final String GENERIC = "generic";
   public static final String SA_GENERIC = "sa.generic";
   public static final String[] SB_GENERIC = new String[]{"sb.generic.guard", "sb.generic.regen", "sb.generic.haste"};
   public static final String[] SE_GENERIC = new String[]{"se.generic.block", "se.generic.counter", "se.generic.rescue"};
   private static final String[] EMO_KEYS;
   public static final String[] FORMS;
   private static final double INHERIT_BASE = 0.6;
   private static final double INHERIT_GROWTH = 0.3;
   private static final String ST_ACTIVE = "active";
   private static final String ST_DORMANT = "dormant";
   private static final String ST_INACTIVE = "inactive";
   private static final String ST_REPLACED = "replaced";
   private static final String ST_PURIFIED = "purified";

   private ArtSystem() {
   }

   private static int spirit(ItemStack stack) {
      CompoundTag root = stack.getTag();
      return root == null ? 0 : clamp(root.getCompound("ContractTetra").getInt("spirit"), 0, 5);
   }

   public static boolean hasSoul(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         if (spirit(stack) >= 1) {
            return true;
         } else {
            return !ExtremeBladeHandler.formOf(stack).isEmpty() ? true : SpiritPresence.hasMaidInside(stack);
         }
      } else {
         return false;
      }
   }

   public static boolean hasArtsTag(ItemStack stack) {
      CompoundTag root = stack == null ? null : stack.getTag();
      return root != null && root.contains("CTArts", 10);
   }

   @Nullable
   private static CompoundTag artsOrNull(ItemStack stack) {
      CompoundTag root = stack == null ? null : stack.getTag();
      return root != null && root.contains("CTArts", 10) ? root.getCompound("CTArts") : null;
   }

   private static CompoundTag ensureArts(ItemStack stack) {
      CompoundTag root = stack.getOrCreateTag();
      CompoundTag arts;
      if (root.contains("CTArts", 10)) {
         arts = root.getCompound("CTArts");
      } else {
         arts = new CompoundTag();
         arts.putInt("ver", 1);
         arts.put("records", new ListTag());
         arts.put("history", new CompoundTag());
         root.put("CTArts", arts);
      }

      if (!arts.contains("records", 9)) {
         arts.put("records", new ListTag());
      }

      if (!arts.contains("history", 10)) {
         arts.put("history", new CompoundTag());
      }

      return arts;
   }

   @Nullable
   public static CompoundTag find(CompoundTag arts, String id) {
      ListTag list = arts.getList("records", 10);

      for(int i = 0; i < list.size(); ++i) {
         CompoundTag r = list.getCompound(i);
         if (id.equals(r.getString("id"))) {
            return r;
         }
      }

      return null;
   }

   private static CompoundTag touch(CompoundTag arts, String id, String kind, String align) {
      CompoundTag r = find(arts, id);
      if (r == null) {
         r = new CompoundTag();
         r.putString("id", id);
         r.putString("kind", kind);
         r.putString("align", align);
         r.putByte("unlocked", (byte)0);
         r.putByte("active", (byte)0);
         r.putByte("consumed", (byte)0);
         r.putInt("progress", 0);
         r.putInt("invested", 0);
         r.putInt("tier", 0);
         r.putInt("cd", 0);
         r.putString("state", "inactive");
         r.putString("source", "");
         arts.getList("records", 10).add(r);
      }

      return r;
   }

   @Nullable
   private static CompoundTag recordOrNull(ItemStack stack, String id) {
      CompoundTag arts = artsOrNull(stack);
      return arts == null ? null : find(arts, id);
   }

   private static int emotionIndex(String emo) {
      for(int i = 0; i < EMO_KEYS.length; ++i) {
         if (EMO_KEYS[i].equals(emo)) {
            return i;
         }
      }

      return -1;
   }

   private static int emotionProgress(ItemStack stack, String emo) {
      int idx = emotionIndex(emo);
      return idx < 0 ? 0 : EmotionDynamics.progress(stack, idx);
   }

   public static String driveEmotion(String form) {
      if (form == null) {
         return "";
      } else {
         String var10000;
         switch (form) {
            case "love":
               var10000 = "love";
               break;
            case "loyalty":
               var10000 = "loyalty";
               break;
            case "obsession":
               var10000 = "obsession";
               break;
            case "yearning":
               var10000 = "yearning";
               break;
            case "fear":
            case "dread":
               var10000 = "fear";
               break;
            case "joy":
               var10000 = "joy";
               break;
            case "slain":
               var10000 = "hatred";
               break;
            default:
               var10000 = "";
         }

         return var10000;
      }
   }

   private static boolean dedicatedEnabled(ItemStack stack, String form) {
      if (!"supreme".equals(form) && !"slain".equals(form) && !"twin".equals(form) && !"gluttony".equals(form) && !"mad".equals(form)) {
         String drive = driveEmotion(form);
         if (drive.isEmpty()) {
            return true;
         } else {
            return EmotionDynamics.levelOf(emotionProgress(stack, drive)) >= 4;
         }
      } else {
         return true;
      }
   }

   private static boolean unlockRecord(CompoundTag arts, String id, String kind, String align, int minProgress, int sourceInvested, String source) {
      CompoundTag r = touch(arts, id, kind, align);
      boolean beforeUnlocked = r.getByte("unlocked") != 0;
      int oldP = r.getInt("progress");
      int oldInv = r.getInt("invested");
      int newP = clamp(Math.max(oldP, minProgress), 0, 1000);
      int newInv = Math.max(oldInv, sourceInvested);
      r.putByte("unlocked", (byte)1);
      r.putInt("progress", newP);
      r.putInt("invested", newInv);
      if (!beforeUnlocked && r.getString("source").isEmpty()) {
         r.putString("source", source == null ? "" : source);
      }

      return !beforeUnlocked || newP != oldP || newInv != oldInv;
   }

   private static boolean syncSource(ItemStack stack, CompoundTag arts) {
      CompoundTag root = stack.getTag();
      if (root == null) {
         return false;
      } else {
         int sp = spirit(stack);
         CompoundTag cw = root.getCompound("ContractTetra");
         int kills = cw.getInt("kills");
         int expB = cw.getInt("exp_battle");
         int expG = cw.getInt("exp_guard");
         int expS = cw.getInt("exp_soul");
         int trials = cw.getInt("trials") & 63;
         int inscription = cw.getInt("inscription");
         boolean changed = false;
         if (sp >= 1) {
            int p = clamp(sp * 120 + kills * 3 + expB / 2, 1, 1000);
            changed |= unlockRecord(arts, "sa.generic", "sa", "generic", p, 0, "low_tier");
         }

         if (sp >= 2) {
            int p = clamp(expG / 2 + (bit(trials, 0) ? 80 : 0) + inscription * 40, 1, 1000);
            changed |= unlockRecord(arts, SB_GENERIC[0], "sb", "generic", p, 0, "low_tier");
         }

         if (sp >= 3) {
            int p = clamp(expS / 2 + (bit(trials, 1) ? 80 : 0) + inscription * 40, 1, 1000);
            changed |= unlockRecord(arts, SB_GENERIC[1], "sb", "generic", p, 0, "low_tier");
         }

         if (sp >= 4) {
            int p = clamp(expB / 2 + kills * 2 + (bit(trials, 2) ? 80 : 0), 1, 1000);
            changed |= unlockRecord(arts, SB_GENERIC[2], "sb", "generic", p, 0, "low_tier");
         }

         if (sp >= 2) {
            int p = clamp((bit(trials, 3) ? 100 : 0) + expG / 3, 1, 1000);
            changed |= unlockRecord(arts, SE_GENERIC[0], "se", "generic", p, 0, "low_tier");
         }

         if (sp >= 3) {
            int p = clamp((bit(trials, 4) ? 100 : 0) + expB / 3 + kills * 2, 1, 1000);
            changed |= unlockRecord(arts, SE_GENERIC[1], "se", "generic", p, 0, "low_tier");
         }

         if (sp >= 4) {
            int p = clamp(inscription * 80 + (bit(trials, 5) ? 80 : 0) + expS / 3, 1, 1000);
            changed |= unlockRecord(arts, SE_GENERIC[2], "se", "generic", p, 0, "low_tier");
         }

         return changed;
      }
   }

   private static boolean syncEmotionArts(ItemStack stack, CompoundTag arts) {
      boolean changed = false;

      for(int i = 0; i < EMO_KEYS.length; ++i) {
         String emo = EMO_KEYS[i];
         int p = EmotionDynamics.progress(stack, i);
         if (EmotionDynamics.levelOf(p) >= 3) {
            int artP = clamp((p - 60) * 25, 1, 1000);
            changed |= unlockRecord(arts, "sa.emotion." + emo, "sa", emo, artP, 0, "emotion:" + emo);
         }
      }

      return changed;
   }

   public static void refreshActive(ItemStack stack, @Nullable CompoundTag arts) {
      if (arts != null) {
         String form = ExtremeBladeHandler.formOf(stack);
         boolean hasForm = !form.isEmpty();
         ListTag list = arts.getList("records", 10);

         for(int i = 0; i < list.size(); ++i) {
            CompoundTag r = list.getCompound(i);
            String id = r.getString("id");
            boolean unlocked = r.getByte("unlocked") != 0;
            boolean act = false;
            boolean dedicated = id.contains(".dedicated.");
            if (unlocked) {
               if (id.equals("sa.generic")) {
                  act = !hasForm;
               } else if (id.startsWith("sa.emotion.")) {
                  act = !hasForm && EmotionDynamics.levelOf(emotionProgress(stack, id.substring("sa.emotion.".length()))) >= 3;
               } else if (!id.startsWith("sb.generic.") && !id.startsWith("se.generic.")) {
                  if (dedicated) {
                     String f = id.substring(id.lastIndexOf(".dedicated.") + ".dedicated.".length());
                     act = hasForm && f.equals(form) && dedicatedEnabled(stack, f);
                  }
               } else {
                  act = true;
               }
            }

            r.putByte("active", (byte)(act ? 1 : 0));
            String cur = r.getString("state");
            if (unlocked && act) {
               r.putString("state", "active");
            } else if (unlocked && (cur.isEmpty() || "active".equals(cur) || "dormant".equals(cur) || "inactive".equals(cur))) {
               boolean sameForm = hasForm && dedicated && id.endsWith("." + form);
               r.putString("state", sameForm ? "dormant" : "inactive");
            }
         }

      }
   }

   public static void sync(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && EmotionDynamics.isBlade(stack)) {
         String form = ExtremeBladeHandler.formOf(stack);
         if (!form.isEmpty() || hasSoul(stack) || hasArtsTag(stack)) {
            CompoundTag arts = ensureArts(stack);
            if (form.isEmpty()) {
               syncSource(stack, arts);
               syncEmotionArts(stack, arts);
            }

            refreshActive(stack, arts);
         }
      }
   }

   static int inherit(int progress) {
      if (progress <= 0) {
         return 0;
      } else {
         double ratio = 0.6 + 0.3 * ((double)progress / (double)1000.0F);
         return (int)Math.round((double)progress * ratio);
      }
   }

   private static String bladeTitle(ItemStack stack) {
      CompoundTag root = stack.getTag();
      if (root == null) {
         return "";
      } else {
         String t = root.getCompound("bladeState").getString("translationKey");
         if (t.isEmpty()) {
            t = root.getString("CTFormName");
         }

         return t;
      }
   }

   private static void addHistory(CompoundTag hist, String key, String value) {
      if (value != null && !value.isEmpty()) {
         ListTag list = hist.getList(key, 8);

         for(int i = 0; i < list.size(); ++i) {
            if (value.equals(list.getString(i))) {
               return;
            }
         }

         list.add(StringTag.valueOf(value));
         hist.put(key, list);
      }
   }

   private static CompoundTag snapshotResources(ItemStack stack, CompoundTag root) {
      CompoundTag res = new CompoundTag();
      CompoundTag cw = root.getCompound("ContractTetra");
      res.putInt("spirit", cw.getInt("spirit"));
      res.putInt("resonance", cw.getInt("resonance"));
      res.putInt("trials", cw.getInt("trials"));
      res.putInt("imprint_level", Integer.bitCount(cw.getInt("trials") & 63));
      res.putInt("inscription", cw.getInt("inscription"));
      res.putInt("exp_battle", cw.getInt("exp_battle"));
      res.putInt("exp_guard", cw.getInt("exp_guard"));
      res.putInt("exp_soul", cw.getInt("exp_soul"));
      res.putInt("kills", cw.getInt("kills"));
      res.putByte("eternal_bond", (byte)(cw.getBoolean("eternal_bond") ? 1 : 0));
      res.putString("bound_maid_name", cw.getString("bound_maid_name"));
      CompoundTag bs = root.getCompound("bladeState");
      res.putInt("proudSoul", bs.getInt("proudSoul"));
      res.putInt("maxDamage", bs.getInt("maxDamage"));
      res.putInt("damage", bs.getInt("damage"));
      res.putDouble("baseAttackModifier", bs.getDouble("baseAttackModifier"));
      res.put("CTEmo", root.getCompound("CTEmo").copy());
      res.put("Enchantments", root.getList("Enchantments", 10).copy());
      res.putString("title", bladeTitle(stack));
      return res;
   }

   public static boolean onPolarize(ItemStack stack, @Nullable String previousForm, String newForm) {
      if (stack != null && !stack.isEmpty() && newForm != null && !newForm.isEmpty()) {
         if (!EmotionDynamics.isBlade(stack)) {
            return false;
         } else {
            CompoundTag root = stack.getTag();
            if (root == null) {
               return false;
            } else {
               boolean hasSpirit = root.getCompound("ContractTetra").getInt("spirit") >= 1;
               if (!hasSpirit && !hasArtsTag(stack)) {
                  return false;
               } else {
                  CompoundTag arts = ensureArts(stack);
                  if (previousForm == null) {
                     previousForm = ExtremeBladeHandler.formOf(stack);
                  }

                  if (previousForm == null) {
                     previousForm = "";
                  }

                  if (previousForm.equals(newForm)) {
                     refreshActive(stack, arts);
                     return true;
                  } else {
                     if (previousForm.isEmpty()) {
                        syncSource(stack, arts);
                        syncEmotionArts(stack, arts);
                     }

                     arts.put("resources", snapshotResources(stack, root));
                     CompoundTag hist = arts.getCompound("history");
                     addHistory(hist, "forms", previousForm);
                     addHistory(hist, "forms", newForm);
                     addHistory(hist, "names", stack.getHoverName().getString());
                     addHistory(hist, "titles", bladeTitle(stack));
                     arts.put("history", hist);
                     String drive = driveEmotion(newForm);
                     ListTag live = arts.getList("records", 10);
                     List<CompoundTag> snapshot = new ArrayList();

                     for(int i = 0; i < live.size(); ++i) {
                        snapshot.add(live.getCompound(i).copy());
                     }

                     int saP = 0;
                     int saInv = 0;
                     int saTier = 0;
                     int saCd = 0;
                     int sbP = 0;
                     int sbInv = 0;
                     int sbCd = 0;
                     int seP = 0;
                     int seInv = 0;
                     int seCd = 0;

                     for(CompoundTag r : snapshot) {
                        if (r.getByte("unlocked") != 0 && r.getByte("consumed") == 0) {
                           String id = r.getString("id");
                           String kind = r.getString("kind");
                           String align = r.getString("align");
                           if ("sa".equals(kind) || "sb".equals(kind) || "se".equals(kind)) {
                              boolean generic = "generic".equals(align);
                              boolean emotionSa = id.startsWith("sa.emotion.");
                              boolean genericSupport = id.startsWith("sb.generic.") || id.startsWith("se.generic.");
                              boolean oldDedicated = id.contains(".dedicated.") && !align.equals(newForm);
                              if (generic || emotionSa || genericSupport || oldDedicated) {
                                 CompoundTag src = find(arts, id);
                                 if (src != null) {
                                    int p = r.getInt("progress");
                                    int inv = r.getInt("invested");
                                    int cd = r.getInt("cd");
                                    int inh = inherit(p);
                                    boolean matched;
                                    if (generic) {
                                       matched = true;
                                    } else if (emotionSa) {
                                       matched = !drive.isEmpty() && drive.equals(align);
                                    } else {
                                       matched = !drive.isEmpty() && drive.equals(driveEmotion(align));
                                    }

                                    if ("sa".equals(kind)) {
                                       if (matched) {
                                          saP += inh;
                                          saInv += inv;
                                          saCd = Math.max(saCd, cd);
                                          if (!generic) {
                                             saTier = Math.min(5, saTier + 1);
                                             src.putString("state", "purified");
                                          } else {
                                             src.putString("state", "replaced");
                                          }
                                       } else {
                                          src.putString("state", "replaced");
                                       }

                                       src.putByte("consumed", (byte)1);
                                    } else if ("sb".equals(kind)) {
                                       if (matched) {
                                          sbP += inh;
                                          sbInv += inv;
                                          sbCd = Math.max(sbCd, cd);
                                          if (generic) {
                                             src.putByte("consumed", (byte)1);
                                          } else {
                                             src.putString("state", "purified");
                                          }
                                       } else {
                                          src.putString("state", "replaced");
                                       }

                                       if (!generic) {
                                          src.putByte("consumed", (byte)1);
                                       }
                                    } else {
                                       if (matched) {
                                          seP += inh;
                                          seInv += inv;
                                          seCd = Math.max(seCd, cd);
                                          if (generic) {
                                             src.putByte("consumed", (byte)1);
                                          } else {
                                             src.putString("state", "purified");
                                          }
                                       } else {
                                          src.putString("state", "replaced");
                                       }

                                       if (!generic) {
                                          src.putByte("consumed", (byte)1);
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }

                     String source = previousForm.isEmpty() ? "low_tier" : "polarize:" + previousForm;
                     CompoundTag sa = touch(arts, "sa.dedicated." + newForm, "sa", newForm);
                     if (sa.getByte("unlocked") == 0) {
                        sa.putByte("unlocked", (byte)1);
                        if (sa.getString("source").isEmpty()) {
                           sa.putString("source", source);
                        }
                     }

                     sa.putInt("progress", clamp(Math.max(1, sa.getInt("progress") + saP), 0, 1000));
                     sa.putInt("invested", sa.getInt("invested") + saInv);
                     sa.putInt("tier", Math.min(5, Math.max(sa.getInt("tier"), saTier)));
                     sa.putInt("cd", Math.max(sa.getInt("cd"), saCd));
                     CompoundTag sb = touch(arts, "sb.dedicated." + newForm, "sb", newForm);
                     if (sb.getByte("unlocked") == 0) {
                        sb.putByte("unlocked", (byte)1);
                        if (sb.getString("source").isEmpty()) {
                           sb.putString("source", source);
                        }
                     }

                     sb.putInt("progress", clamp(sb.getInt("progress") + sbP, 0, 1000));
                     sb.putInt("invested", sb.getInt("invested") + sbInv);
                     sb.putInt("cd", Math.max(sb.getInt("cd"), sbCd));
                     CompoundTag se = touch(arts, "se.dedicated." + newForm, "se", newForm);
                     if (se.getByte("unlocked") == 0) {
                        se.putByte("unlocked", (byte)1);
                        if (se.getString("source").isEmpty()) {
                           se.putString("source", source);
                        }
                     }

                     se.putInt("progress", clamp(se.getInt("progress") + seP, 0, 1000));
                     se.putInt("invested", se.getInt("invested") + seInv);
                     se.putInt("cd", Math.max(se.getInt("cd"), seCd));
                     refreshActive(stack, arts);
                     return true;
                  }
               }
            }
         }
      } else {
         return false;
      }
   }

   public static int progress(ItemStack stack, String id) {
      CompoundTag r = recordOrNull(stack, id);
      return r == null ? 0 : r.getInt("progress");
   }

   public static boolean unlocked(ItemStack stack, String id) {
      CompoundTag r = recordOrNull(stack, id);
      return r != null && r.getByte("unlocked") != 0;
   }

   public static boolean active(ItemStack stack, String id) {
      CompoundTag r = recordOrNull(stack, id);
      return r != null && r.getByte("active") != 0;
   }

   public static int cooldown(ItemStack stack, String id) {
      CompoundTag r = recordOrNull(stack, id);
      return r == null ? 0 : r.getInt("cd");
   }

   public static void setCooldown(ItemStack stack, String id, int ticks) {
      CompoundTag arts = artsOrNull(stack);
      if (arts != null) {
         CompoundTag r = find(arts, id);
         if (r != null) {
            r.putInt("cd", Math.max(0, ticks));
         }

      }
   }

   public static double power(ItemStack stack, String id) {
      CompoundTag r = recordOrNull(stack, id);
      if (r != null && r.getByte("unlocked") != 0) {
         double p = (double)1.0F + (double)0.5F * ((double)r.getInt("progress") / (double)1000.0F) + 0.08 * (double)r.getInt("tier") + Math.min(0.4, (double)r.getInt("invested") / (double)2000.0F);
         CompoundTag root = stack.getTag();
         if (root != null) {
            CompoundTag cw = root.getCompound("ContractTetra");
            int trials = cw.getInt("trials") & 63;
            int inscription = clamp(cw.getInt("inscription"), 0, 5);
            p += Math.min(0.4, 0.04 * (double)Integer.bitCount(trials) + 0.03 * (double)inscription);
         }

         String form = ExtremeBladeHandler.formOf(stack);
         if (!form.isEmpty() && (id.startsWith("sb.generic.") || id.startsWith("se.generic."))) {
            p *= 1.15;
         }

         return p;
      } else {
         return (double)0.0F;
      }
   }

   public static void recordActivation(ItemStack stack, String kind, int invested, int progressGain) {
      if (stack != null && !stack.isEmpty() && EmotionDynamics.isBlade(stack)) {
         CompoundTag arts = ensureArts(stack);
         ListTag list = arts.getList("records", 10);
         CompoundTag best = null;
         int bestScore = -1;

         for(int i = 0; i < list.size(); ++i) {
            CompoundTag r = list.getCompound(i);
            if (kind.equals(r.getString("kind"))) {
               int score = (r.getByte("active") != 0 ? 10 : 0) + (r.getByte("unlocked") != 0 ? 1 : 0) + (r.getString("id").contains(".dedicated.") ? 2 : 0) + (r.getString("id").endsWith(".generic") ? 2 : 0);
               if (score > bestScore) {
                  bestScore = score;
                  best = r;
               }
            }
         }

         if (best != null) {
            if (best.getByte("unlocked") != 0) {
               best.putInt("progress", clamp(best.getInt("progress") + Math.max(0, progressGain), 0, 1000));
               best.putInt("invested", best.getInt("invested") + Math.max(0, invested));
            }
         }
      }
   }

   public static void tick(ServerPlayer player) {
      if (player != null && !player.level().isClientSide) {
         for(ItemStack s : player.getInventory().items) {
            tickCooldowns(s);
         }

         tickCooldowns(player.getOffhandItem());
         long gt = player.level().getGameTime();
         if (gt % 100L == 0L) {
            ItemStack held = player.getMainHandItem();
            if (!held.isEmpty() && EmotionDynamics.isBlade(held) && (hasSoul(held) || hasArtsTag(held))) {
               sync(held);
            }
         }

      }
   }

   private static void tickCooldowns(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag root = stack.getTag();
         if (root != null && root.contains("CTArts", 10)) {
            ListTag list = root.getCompound("CTArts").getList("records", 10);

            for(int i = 0; i < list.size(); ++i) {
               CompoundTag r = list.getCompound(i);
               int cd = r.getInt("cd");
               if (cd > 0) {
                  r.putInt("cd", cd - 1);
               }
            }

         }
      }
   }

   public static void appendTooltip(ItemStack stack, List<Component> tooltip) {
      if (stack != null && !stack.isEmpty() && EmotionDynamics.isBlade(stack)) {
         CompoundTag arts = artsOrNull(stack);
         if (arts != null) {
            ListTag list = arts.getList("records", 10);
            boolean header = false;
            int dormant = 0;

            for(int i = 0; i < list.size(); ++i) {
               CompoundTag r = list.getCompound(i);
               if (r.getByte("unlocked") != 0) {
                  if (r.getByte("active") != 0) {
                     if (!header) {
                        tooltip.add(Component.translatable("tooltip.contract_spirit.arts_header").withStyle(ChatFormatting.GOLD));
                        header = true;
                     }

                     String id = r.getString("id");
                     int pct = (int)Math.round((double)r.getInt("progress") * (double)100.0F / (double)1000.0F);
                     tooltip.add(Component.translatable("tooltip.contract_spirit.art_entry", new Object[]{Component.translatable("art.contract_spirit." + id), pct}).withStyle(ChatFormatting.GRAY));
                  } else if ("dormant".equals(r.getString("state"))) {
                     ++dormant;
                  }
               }
            }

            if (dormant > 0) {
               tooltip.add(Component.translatable("tooltip.contract_spirit.art_dormant", new Object[]{dormant}).withStyle(ChatFormatting.DARK_GRAY));
            }

            CompoundTag hist = arts.getCompound("history");
            ListTag forms = hist.getList("forms", 8);
            if (forms.size() > 1) {
               StringBuilder sb = new StringBuilder();

               for(int i = 0; i < forms.size(); ++i) {
                  String f = forms.getString(i);
                  if (!f.isEmpty()) {
                     if (sb.length() > 0) {
                        sb.append(" → ");
                     }

                     sb.append(Component.translatable("art.contract_spirit.form." + f).getString());
                  }
               }

               if (sb.length() > 0) {
                  tooltip.add(Component.translatable("tooltip.contract_spirit.art_history", new Object[]{sb.toString()}).withStyle(ChatFormatting.DARK_GRAY));
               }
            }

         }
      }
   }

   private static int clamp(int v, int lo, int hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   private static boolean bit(int mask, int i) {
      return (mask & 1 << i) != 0;
   }

   static {
      EMO_KEYS = EmotionDynamics.KEYS;
      FORMS = new String[]{"loyalty", "love", "yearning", "obsession", "fear", "dread", "joy", "twin", "gluttony", "mad", "supreme", "slain"};
   }
}
