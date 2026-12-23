package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.compat.ItemCompat;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class SoulAppearance {
   public static final String N_TEXTURE = "soul_texture";
   public static final String N_STAGE = "appearance_stage";
   public static final String N_VARIANT = "blade_variant";
   public static final String N_EMOTION = "soul_emotion";
   public static final String N_GLOW = "glow_color";
   public static final String N_ATTACH = "attachment_id";
   public static final String N_TEX_VARIANT = "texture_variant";
   public static final String DEFAULT_MODEL = "touhou_little_maid:hakurei_reimu";
   public static final String[] EMOTIONS = new String[]{"love", "yearning", "loyalty", "obsession", "hatred", "fear", "joy"};
   private static final String[] DYNAMICS_KEYS = new String[]{"yearning", "love", "obsession", "loyalty", "hatred", "fear", "joy"};

   private SoulAppearance() {
   }

   public static boolean hasSoulTexture(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag root = stack.getTag();
         return root != null && root.contains("soul_texture", 8) && !root.getString("soul_texture").isEmpty();
      } else {
         return false;
      }
   }

   @Nullable
   public static Spec specOf(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag root = stack.getTag();
         if (root == null) {
            return null;
         } else {
            CompoundTag ct = root.getCompound("ContractTetra");
            boolean inside = ct.getInt("spirit") >= 1 && !ct.getCompound("stored_maid").isEmpty();
            if (root.getString("soul_texture").isEmpty() && !inside) {
               return null;
            } else {
               return !root.contains("soul_texture", 8) && !inside ? null : buildSpec(root, stack);
            }
         }
      } else {
         return null;
      }
   }

   private static Spec buildSpec(CompoundTag root, ItemStack stack) {
      String model = root.getString("soul_texture");
      String variant = variantOf(root, stack);
      int[] levels = levelsOf(root, stack);
      int max = 0;
      String dominant = "";

      for(int i = 0; i < EMOTIONS.length; ++i) {
         int lv = levels[dynamicsIndex(EMOTIONS[i])];
         if (lv > max) {
            max = lv;
            dominant = EMOTIONS[i];
         }
      }

      int stage = stageOf(variant, max);
      int glow = glowColor(variant, dominant);
      String attach = variant + ":" + stage + ":" + (dominant.isEmpty() ? "none" : dominant);
      CompoundTag ct = root.getCompound("ContractTetra");
      CompoundTag maidTag = ct.getCompound("stored_maid").copy();
      boolean alive = ct.getInt("spirit") >= 1;
      String maidModel = maidTag.getString("ModelId");
      boolean ysmOk = !maidTag.getBoolean("IsYsmModel") || !maidTag.getString("YsmModelId").isEmpty();
      boolean portraitOk = alive && !maidTag.isEmpty() && ysmOk && model.contains(":") && !maidModel.isEmpty() && maidModel.contains(":");
      CompoundTag norm = maidTag.copy();
      norm.remove("YsmRouletteAnim");
      norm.remove("YsmRoamingVars");
      norm.remove("YsmRoamingUpdateFlag");
      StringBuilder pk = new StringBuilder(model);
      if (!norm.isEmpty()) {
         pk.append("|maid=").append(norm.hashCode());
         if (norm.getBoolean("IsYsmModel")) {
            pk.append("|ysm=").append(norm.getString("YsmModelId")).append(':').append(norm.getString("YsmModelTexture")).append(':').append(norm.getString("YsmModelName"));
         }
      }

      String portraitKey = pk.toString();
      int form = ct.getInt("form");
      if (form < 0 || form > 3) {
         form = 0;
      }

      boolean union = ct.getBoolean("union_active");
      String key = portraitKey + "|" + variant + "|" + stage + "|" + (dominant.isEmpty() ? "none" : dominant) + "|f=" + form + "|u=" + (union ? "1" : "0");
      return new Spec(model, variant, dominant, attach, stage, glow, key, maidTag, portraitKey, portraitOk, form, union);
   }

   @Nullable
   public static Polar polarOf(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && stack.getTag() != null) {
         switch (ExtremeBladeHandler.formOf(stack)) {
            case "love":
            case "yearning":
            case "loyalty":
            case "obsession":
            case "hatred":
            case "fear":
            case "dread":
            case "joy":
               return new Polar(5, glowColor("extreme_" + ExtremeBladeHandler.formOf(stack), ""));
            case "supreme":
            case "slain":
               return null;
            default:
               if (!EmotionDynamics.hasSpirit(stack)) {
                  return null;
               } else {
                  int highest = 0;
                  String dominant = "";

                  for(String emotion : EMOTIONS) {
                     int progress = EmotionDynamics.progress(stack, dynamicsIndex(emotion));
                     if (progress > highest) {
                        highest = progress;
                        dominant = emotion;
                     }
                  }

                  return new Polar(Math.max(1, Math.min(4, EmotionDynamics.levelOf(highest))), dominantColor(dominant));
               }
         }
      } else {
         return null;
      }
   }

   public static String variantOf(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.getTag() != null ? variantOf(stack.getTag(), stack) : "plain";
   }

   private static String variantOf(CompoundTag root, ItemStack stack) {
      String form = root.getString("ExtremeForm");
      String model = root.getCompound("bladeState").getString("ModelName");
      if (!"supreme".equals(form) && !"slain".equals(form)) {
         if (!form.isEmpty()) {
            String var10001 = "hatred".equals(form) ? "hatred" : "extreme_" + form;
            if (model.equals("contract_spirit:model/named/" + var10001 + ".obj")) {
               return "extreme_" + form;
            }
         }

         String sk = SpiritBlades.shortKey(stack);
         if (!"none".equals(sk)) {
            return sk;
         } else if (MadBladeHandler.isMad(stack)) {
            return "mad";
         } else if (GluttonyHandler.isGluttony(stack)) {
            return "gluttony";
         } else if (TwinBladeHandler.isTwin(stack)) {
            return "twin";
         } else {
            return "plain";
         }
      } else {
         return "extreme_" + form;
      }
   }

   public static int[] levelsOf(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.getTag() != null ? levelsOf(stack.getTag(), stack) : new int[7];
   }

   private static int[] levelsOf(CompoundTag root, ItemStack stack) {
      int[] lv = new int[7];
      CompoundTag ct = root.getCompound("ContractTetra");
      boolean inside = ct.getInt("spirit") >= 1 && !ct.getCompound("stored_maid").isEmpty();
      lv[0] = inside ? Math.max(0, Math.min(5, ct.getInt("spirit"))) : 0;

      for(int i = 1; i < DYNAMICS_KEYS.length; ++i) {
         lv[i] = stack != null && !stack.isEmpty() ? EmotionDynamics.levelOf(EmotionDynamics.progress(stack, i)) : 0;
      }

      return lv;
   }

   public static int stageOf(String variant, int maxEmotionLevel) {
      if (variant.startsWith("extreme_")) {
         return 5;
      } else {
         switch (variant) {
            case "oath":
               return 4;
            case "trine":
               return 5;
            case "guide":
               return 2;
            case "moon":
               return 3;
            case "gluttony":
            case "mad":
            case "twin":
               return 4;
            default:
               return maxEmotionLevel <= 1 ? 1 : Math.min(5, maxEmotionLevel);
         }
      }
   }

   public static int dominantColor(String dominant) {
      switch (dominant) {
         case "love" -> {
            return 16735370;
         }
         case "yearning" -> {
            return 5224134;
         }
         case "loyalty" -> {
            return 16766044;
         }
         case "obsession" -> {
            return 8077284;
         }
         case "hatred" -> {
            return 10491944;
         }
         case "fear" -> {
            return 12572650;
         }
         case "joy" -> {
            return 16769126;
         }
         default -> {
            return 15263984;
         }
      }
   }

   private static int glowColor(String variant, String dominant) {
      switch (variant) {
         case "extreme_love" -> {
            return 16735370;
         }
         case "extreme_yearning" -> {
            return 5224134;
         }
         case "extreme_obsession" -> {
            return 8077284;
         }
         case "extreme_loyalty" -> {
            return 16766044;
         }
         case "extreme_joy" -> {
            return 16769126;
         }
         case "extreme_fear" -> {
            return 12572650;
         }
         case "extreme_dread" -> {
            return 7240587;
         }
         case "extreme_supreme" -> {
            return 16771232;
         }
         case "extreme_slain" -> {
            return 11542576;
         }
         case "extreme_hatred" -> {
            return 9441312;
         }
         case "guide" -> {
            return 16773280;
         }
         case "moon" -> {
            return 12572650;
         }
         case "oath" -> {
            return 16766044;
         }
         case "trine" -> {
            return 14729471;
         }
         case "gluttony" -> {
            return 16752704;
         }
         case "mad" -> {
            return 12595264;
         }
         case "twin" -> {
            return 8446207;
         }
         default -> {
            return dominantColor(dominant);
         }
      }
   }

   private static int dynamicsIndex(String emotion) {
      for(int i = 0; i < DYNAMICS_KEYS.length; ++i) {
         if (DYNAMICS_KEYS[i].equals(emotion)) {
            return i;
         }
      }

      return 0;
   }

   public static void capture(ItemStack stack, CompoundTag storedMaid) {
      if (stack != null && !stack.isEmpty()) {
         String model = storedMaid == null ? "" : storedMaid.getString("ModelId");
         CompoundTag root = stack.getOrCreateTag();
         if (!model.isEmpty() && model.contains(":")) {
            root.putString("soul_texture", model);
         } else {
            root.remove("soul_texture");
         }

         refresh(stack);
      }
   }

   public static boolean refresh(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && EmotionDynamics.isBlade(stack) && ItemCompat.isContractBlade(stack)) {
         CompoundTag root = stack.getOrCreateTag();
         CompoundTag ct = root.getCompound("ContractTetra");
         boolean inside = ct.getInt("spirit") >= 1 && !ct.getCompound("stored_maid").isEmpty();
         if (!root.contains("soul_texture", 8) && inside) {
            String model = ct.getCompound("stored_maid").getString("ModelId");
            if (!model.isEmpty() && model.contains(":")) {
               root.putString("soul_texture", model);
            }
         }

         if (root.contains("soul_texture", 8) && !root.getString("soul_texture").isEmpty()) {
            Spec spec = buildSpec(root, stack);
            if (spec == null) {
               return clear(root);
            } else {
               boolean changed = false;
               changed |= putInt(root, "appearance_stage", spec.stage);
               changed |= putString(root, "blade_variant", spec.variant);
               changed |= putString(root, "soul_emotion", spec.dominant);
               changed |= putInt(root, "glow_color", spec.glowColor);
               changed |= putString(root, "attachment_id", spec.attachmentId);
               changed |= putString(root, "texture_variant", spec.key);
               return changed;
            }
         } else {
            return clear(root);
         }
      } else {
         return false;
      }
   }

   private static boolean clear(CompoundTag root) {
      boolean changed = false;

      for(String k : new String[]{"soul_texture", "appearance_stage", "blade_variant", "soul_emotion", "glow_color", "attachment_id", "texture_variant"}) {
         if (root.contains(k)) {
            root.remove(k);
            changed = true;
         }
      }

      return changed;
   }

   private static boolean putInt(CompoundTag root, String key, int val) {
      if (root.contains(key, 3) && root.getInt(key) == val) {
         return false;
      } else {
         root.putInt(key, val);
         return true;
      }
   }

   private static boolean putString(CompoundTag root, String key, String val) {
      if (root.contains(key, 8) && val.equals(root.getString(key))) {
         return false;
      } else {
         root.putString(key, val);
         return true;
      }
   }

   public static final class Spec {
      public final String modelId;
      public final String variant;
      public final String dominant;
      public final String attachmentId;
      public final int stage;
      public final int glowColor;
      public final String key;
      public final CompoundTag maidTag;
      public final String portraitKey;
      public final boolean portraitOk;
      public final int form;
      public final boolean union;

      Spec(String modelId, String variant, String dominant, String attachmentId, int stage, int glowColor, String key, CompoundTag maidTag, String portraitKey, boolean portraitOk, int form, boolean union) {
         this.modelId = modelId;
         this.variant = variant;
         this.dominant = dominant;
         this.attachmentId = attachmentId;
         this.stage = stage;
         this.glowColor = glowColor;
         this.key = key;
         this.maidTag = maidTag;
         this.portraitKey = portraitKey;
         this.portraitOk = portraitOk;
         this.form = form;
         this.union = union;
      }
   }

   public static record Polar(int stage, int color) {
   }
}
