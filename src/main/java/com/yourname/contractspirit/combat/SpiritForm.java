package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class SpiritForm {
   public static final int NONE = 0;
   public static final int BLADE = 1;
   public static final int MOON = 2;
   public static final int SOUL = 3;
   public static final String KEY_BLADE_DANCE = "blade_dance";
   public static final String KEY_MOON_WATCH = "moon_watch";
   public static final String KEY_SOUL_MERCY = "soul_mercy";

   private SpiritForm() {
   }

   public static String nbtKey(int form) {
      String var10000;
      switch (form) {
         case 1 -> var10000 = "blade_dance";
         case 2 -> var10000 = "moon_watch";
         case 3 -> var10000 = "soul_mercy";
         default -> var10000 = "";
      }

      return var10000;
   }

   public static int fromKey(String key) {
      if (key != null && !key.isEmpty()) {
         byte var10000;
         switch (key) {
            case "blade_dance":
            case "blade":
               var10000 = 1;
               break;
            case "moon_watch":
            case "moon":
               var10000 = 2;
               break;
            case "soul_mercy":
            case "soul":
               var10000 = 3;
               break;
            default:
               var10000 = 0;
         }

         return var10000;
      } else {
         return 0;
      }
   }

   public static String key(int form) {
      String var10000;
      switch (form) {
         case 1 -> var10000 = "blade";
         case 2 -> var10000 = "moon";
         case 3 -> var10000 = "soul";
         default -> var10000 = "none";
      }

      return var10000;
   }

   public static int expOf(IContractWeapon cw, int form) {
      if (cw == null) {
         return 0;
      } else {
         int var10000;
         switch (form) {
            case 1 -> var10000 = cw.getExpBattle();
            case 2 -> var10000 = cw.getExpGuard();
            case 3 -> var10000 = cw.getExpSoul();
            default -> var10000 = 0;
         }

         return var10000;
      }
   }

   public static int highest(IContractWeapon cw) {
      return cw == null ? 0 : Math.max(cw.getExpBattle(), Math.max(cw.getExpGuard(), cw.getExpSoul()));
   }

   public static int decide(IContractWeapon cw) {
      if (cw == null) {
         return 0;
      } else {
         int battle = cw.getExpBattle();
         int guard = cw.getExpGuard();
         int soul = cw.getExpSoul();
         int cur = cw.getForm();
         int max = Math.max(battle, Math.max(guard, soul));
         if (max <= 0) {
            return cur;
         } else if (cur == 1 && battle == max) {
            return cur;
         } else if (cur == 2 && guard == max) {
            return cur;
         } else if (cur == 3 && soul == max) {
            return cur;
         } else if (battle == max) {
            return 1;
         } else {
            return guard == max ? 2 : 3;
         }
      }
   }

   public static boolean settle(IContractWeapon cw, int spiritLevel) {
      if (cw == null) {
         return false;
      } else {
         int cur = cw.getForm();
         int decided = decide(cw);
         boolean changed = false;
         if (decided != 0 && decided != cur && spiritLevel >= 2 && (cur == 0 || highest(cw) > expOf(cw, cur))) {
            if (cur != 0) {
               cw.addFormerForm(nbtKey(cur));
            }

            cw.setForm(decided);
            changed = true;
         }

         if (cw.getForm() != 0) {
            int stage = Math.max(1, Math.min(5, spiritLevel));
            if (cw.getFormStage() <= 0 || stage > cw.getFormStage()) {
               cw.setFormStage(stage);
            }

            cw.addSpiritImprint(nbtKey(cw.getForm()));
            cw.setFormPassiveSuppressed(false);
         }

         return changed;
      }
   }

   public static void onEmotionLevelChange(ItemStack stack, IContractWeapon cw, int oldLvl, int newLvl) {
      if (cw != null && cw.getForm() != 0) {
         if (newLvl < oldLvl) {
            cw.setFormPassiveSuppressed(true);
         } else if (newLvl > oldLvl) {
            cw.setFormPassiveSuppressed(false);
         }

      }
   }

   public static int stage(IContractWeapon cw) {
      if (cw != null && cw.getForm() != 0 && !cw.isFormPassiveSuppressed()) {
         int st = cw.getFormStage();
         if (st <= 0) {
            return 0;
         } else {
            int lvl = Math.max(1, Math.min(5, cw.getSpiritLevel()));
            return Math.min(5, Math.min(st, lvl));
         }
      } else {
         return 0;
      }
   }

   public static int branchBonus(ItemStack stack, int form) {
      if (stack != null && !stack.isEmpty()) {
         String[] var10000;
         switch (form) {
            case 1 -> var10000 = new String[]{"obsession", "joy", "hatred"};
            case 2 -> var10000 = new String[]{"loyalty", "fear"};
            case 3 -> var10000 = new String[]{"love", "yearning"};
            default -> var10000 = new String[0];
         }

         String[] keys = var10000;
         int n = 0;

         for(String k : keys) {
            if (EmotionEnchantHandler.lvl(stack, k) >= 4) {
               ++n;
            }
         }

         return n;
      } else {
         return 0;
      }
   }

   private static IContractWeapon cwOf(ItemStack stack) {
      return stack != null && !stack.isEmpty() ? (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null) : null;
   }

   public static float bladeOutgoingMultiplier(ItemStack stack) {
      IContractWeapon cw = cwOf(stack);
      if (cw != null && cw.getForm() == 1) {
         int st = stage(cw);
         if (st <= 0) {
            return 1.0F;
         } else {
            float base = st >= 5 ? 0.26F : (st == 4 ? 0.19F : 0.12F);
            base *= 1.0F + 0.05F * (float)branchBonus(stack, 1);
            return 1.0F + base;
         }
      } else {
         return 1.0F;
      }
   }

   public static float moonIncomingFactor(ItemStack stack) {
      IContractWeapon cw = cwOf(stack);
      if (cw != null && cw.getForm() == 2) {
         int st = stage(cw);
         if (st <= 0) {
            return 1.0F;
         } else {
            float red = st >= 5 ? 0.18F : 0.08F;
            red *= 1.0F + 0.05F * (float)branchBonus(stack, 2);
            red = Math.min(0.4F, red);
            return 1.0F - red;
         }
      } else {
         return 1.0F;
      }
   }

   public static int moonRegenTicks(IContractWeapon cw) {
      int st = stage(cw);
      return st >= 5 ? 200 : (st == 4 ? 140 : 80);
   }

   public static float soulVamp(ItemStack stack) {
      IContractWeapon cw = cwOf(stack);
      if (cw != null && cw.getForm() == 3) {
         int st = stage(cw);
         if (st <= 0) {
            return 0.0F;
         } else {
            float base = st >= 5 ? 0.2F : (st == 4 ? 0.15F : 0.1F);
            base *= 1.0F + 0.05F * (float)branchBonus(stack, 3);
            return Math.min(0.35F, base);
         }
      } else {
         return 0.0F;
      }
   }

   public static float soulHeal(ItemStack stack) {
      IContractWeapon cw = cwOf(stack);
      if (cw != null && cw.getForm() == 3) {
         int st = stage(cw);
         if (st <= 0) {
            return 0.0F;
         } else {
            float base = st >= 5 ? 0.5F : (st == 4 ? 0.35F : 0.25F);
            return base * (1.0F + 0.05F * (float)branchBonus(stack, 3));
         }
      } else {
         return 0.0F;
      }
   }

   public static float soulMaidHeal(ItemStack stack) {
      IContractWeapon cw = cwOf(stack);
      if (cw != null && cw.getForm() == 3) {
         int st = stage(cw);
         if (st <= 0) {
            return 0.0F;
         } else {
            float base = st >= 5 ? 1.0F : (st == 4 ? 0.7F : 0.5F);
            return base * (1.0F + 0.05F * (float)branchBonus(stack, 3));
         }
      } else {
         return 0.0F;
      }
   }

   public static int soulResonanceDiscount(ItemStack stack, IContractWeapon cw) {
      if (cw != null && cw.getForm() == 3) {
         int st = stage(cw);
         if (st <= 0) {
            return 0;
         } else {
            return st >= 5 ? 8 : 5;
         }
      } else {
         return 0;
      }
   }

   public static void preserveOnRoot(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag root = stack.getOrCreateTag();
         CompoundTag ct = root.getCompound("ContractTetra");
         if (!ct.isEmpty()) {
            CompoundTag keep = new CompoundTag();
            if (ct.contains("form")) {
               int f = ct.contains("form", 8) ? fromKey(ct.getString("form")) : Math.max(0, Math.min(3, ct.getInt("form")));
               keep.putString("form", nbtKey(f));
            }

            for(String k : new String[]{"form_stage", "exp_battle", "exp_guard", "exp_soul", "former_forms", "spirit_imprints"}) {
               if (ct.contains(k)) {
                  keep.put(k, ct.get(k).copy());
               }
            }

            if (!keep.isEmpty()) {
               root.put("CTFormKeep", keep);
            }

         }
      }
   }
}
