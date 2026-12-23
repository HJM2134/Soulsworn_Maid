package com.yourname.contractspirit.client;

import com.yourname.contractspirit.ContractSpirit;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class SoulModelRemap {
   private static final float OU0 = 0.67435F;
   private static final float OU1 = 0.76465F;
   private static final float OV0 = 0.66985F;
   private static final float OV1 = 0.715F;
   private static final float NU0 = 0.59375F;
   private static final float NU1 = 0.8515625F;
   private static final float NV0 = 0.6230469F;
   private static final float NV1 = 0.75390625F;
   private static final float CU0 = 0.03125F;
   private static final float CU1 = 0.96875F;
   private static final float CV0 = 0.015625F;
   private static final float CV1 = 0.484375F;
   private static final float DU0 = 0.0625F;
   private static final float DU1 = 0.9375F;
   private static final float DV0 = 0.140625F;
   private static final float DV1 = 0.359375F;
   private static final String[] PANEL_GROUPS = new String[]{"item_blade", "item_damaged", "item_bladens", "item_blade1", "item_blade_luminous"};
   private static final Map<String, WavefrontObject> CACHE = new HashMap();
   private static final Set<String> FAILED = new HashSet();

   private SoulModelRemap() {
   }

   @Nullable
   private static String modelFile(String variant) {
      if (variant == null) {
         return null;
      } else {
         switch (variant) {
            case "extreme_love" -> {
               return "extreme_love";
            }
            case "extreme_loyalty" -> {
               return "extreme_loyalty";
            }
            case "extreme_joy" -> {
               return "extreme_joy";
            }
            case "extreme_fear" -> {
               return "extreme_fear";
            }
            case "extreme_dread" -> {
               return "extreme_dread";
            }
            case "extreme_hatred" -> {
               return "hatred";
            }
            case "extreme_slain" -> {
               return "hatred_slain";
            }
            case "extreme_supreme" -> {
               return "supreme";
            }
            case "trine" -> {
               return "trine";
            }
            case "mad" -> {
               return "mad";
            }
            case "extreme_yearning" -> {
               return "extreme_yearning";
            }
            case "moon" -> {
               return "moon";
            }
            case "twin" -> {
               return "twin";
            }
            case "guide" -> {
               return "guide";
            }
            default -> {
               return null;
            }
         }
      }
   }

   @Nullable
   public static WavefrontObject modelFor(String variant) {
      String file = modelFile(variant);
      if (file == null) {
         return null;
      } else {
         WavefrontObject cached = (WavefrontObject)CACHE.get(variant);
         if (cached != null) {
            return cached;
         } else if (FAILED.contains(variant)) {
            return null;
         } else {
            try {
               Minecraft mc = Minecraft.getInstance();
               ResourceLocation rl = new ResourceLocation("contract_spirit", "model/named/" + file + ".obj");
               Optional<Resource> res = mc.getResourceManager().getResource(rl);
               if (res.isEmpty()) {
                  FAILED.add(variant);
                  return null;
               } else {
                  InputStream in = ((Resource)res.get()).open();

                  String text;
                  try {
                     text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                  } catch (Throwable var11) {
                     if (in != null) {
                        try {
                           in.close();
                        } catch (Throwable var10) {
                           var11.addSuppressed(var10);
                        }
                     }

                     throw var11;
                  }

                  if (in != null) {
                     in.close();
                  }

                  String remapped;
                  switch (variant) {
                     case "extreme_yearning":
                     case "moon":
                     case "twin":
                        remapped = addPanel(text, 0.03125F, 0.96875F, 0.015625F, 0.484375F);
                        break;
                     case "guide":
                        remapped = addPanel(text, 0.0625F, 0.9375F, 0.140625F, 0.359375F);
                        break;
                     default:
                        remapped = remapVt(text);
                  }

                  WavefrontObject obj = new WavefrontObject("soul_blade_" + file, new ByteArrayInputStream(remapped.getBytes(StandardCharsets.UTF_8)));
                  CACHE.put(variant, obj);
                  return obj;
               }
            } catch (Throwable t) {
               FAILED.add(variant);
               ContractSpirit.LOGGER.warn("[contract_spirit] soul panel model remap '{}' failed: {}", variant, t.toString());
               return null;
            }
         }
      }
   }

   private static String remapVt(String text) {
      StringBuilder sb = new StringBuilder(text.length() + 256);
      int start = 0;
      int len = text.length();

      while(true) {
         int nl;
         while(true) {
            if (start >= len) {
               return sb.toString();
            }

            nl = text.indexOf(10, start);
            int end = nl < 0 ? len : nl;
            String line = start == 0 && text.startsWith("\ufeff") ? text.substring(1, end) : text.substring(start, end);
            String trimmed = line.trim();
            if (trimmed.startsWith("vt ")) {
               String[] tok = trimmed.split("\\s+");
               if (tok.length >= 3) {
                  try {
                     float u = Float.parseFloat(tok[1]);
                     float v = Float.parseFloat(tok[2]);
                     if (u >= 0.67375004F && u <= 0.76524997F && v >= 0.66925F && v <= 0.71559995F) {
                        float nu = 0.59375F + (u - 0.67435F) * 0.2578125F / 0.090299964F;
                        float nv = 0.6230469F + (v - 0.66985F) * 0.13085938F / 0.045149982F;
                        sb.append(String.format(Locale.ROOT, "vt %.6f %.6f", nu, nv));
                        if (nl >= 0) {
                           sb.append('\n');
                        }

                        start = nl + 1;
                        continue;
                     }
                  } catch (NumberFormatException var13) {
                  }
               }

               sb.append(trimmed);
               if (nl >= 0) {
                  sb.append('\n');
               }
               break;
            }

            sb.append(line);
            if (nl >= 0) {
               sb.append('\n');
            }
            break;
         }

         start = nl + 1;
      }
   }

   private static String addPanel(String text, float u0, float u1, float v0, float v1) {
      String[] lines = text.split("\n", -1);
      int nv = 0;
      int nvt = 0;
      int nvn = 0;
      int firstG = -1;

      for(int i = 0; i < lines.length; ++i) {
         String t = lines[i].trim();
         if (t.startsWith("v ")) {
            ++nv;
         } else if (t.startsWith("vt ")) {
            ++nvt;
         } else if (t.startsWith("vn ")) {
            ++nvn;
         } else if (t.startsWith("g ") && firstG < 0) {
            firstG = i;
         }
      }

      if (firstG < 0) {
         return text;
      } else {
         float um = (u0 + u1) * 0.5F;
         float vm = (v0 + v1) * 0.5F;
         String add = String.format(Locale.ROOT, "v 0.000000 55.656200 4.000000\nv 55.656200 0.000000 4.000000\nv -55.656100 0.000000 4.000000\nv 0.000000 -55.656100 4.000000\nv 0.000000 55.656200 -4.000000\nv 55.656200 0.000000 -4.000000\nv -55.656100 0.000000 -4.000000\nv 0.000000 -55.656100 -4.000000\nvt %.6f %.6f\nvt %.6f %.6f\nvt %.6f %.6f\nvt %.6f %.6f\nvn 0.000000 0.000000 1.000000\nvn 0.000000 0.000000 -1.000000\n", u0, vm, um, v0, u1, vm, um, v1);
         String faces = String.format(Locale.ROOT, "f %d/%d/%d %d/%d/%d %d/%d/%d\nf %d/%d/%d %d/%d/%d %d/%d/%d\nf %d/%d/%d %d/%d/%d %d/%d/%d\nf %d/%d/%d %d/%d/%d %d/%d/%d\n", nv + 3, nvt + 1, nvn + 1, nv + 4, nvt + 2, nvn + 1, nv + 2, nvt + 3, nvn + 1, nv + 1, nvt + 4, nvn + 1, nv + 3, nvt + 1, nvn + 1, nv + 2, nvt + 3, nvn + 1, nv + 6, nvt + 3, nvn + 2, nv + 8, nvt + 2, nvn + 2, nv + 7, nvt + 1, nvn + 2, nv + 5, nvt + 4, nvn + 2, nv + 6, nvt + 3, nvn + 2, nv + 7, nvt + 1, nvn + 2);
         StringBuilder sb = new StringBuilder(text.length() + 2048);
         String current = null;

         for(int i = 0; i < lines.length; ++i) {
            if (i == firstG) {
               sb.append(add);
            }

            String line = lines[i];
            String t = line.trim();
            if (t.startsWith("g ")) {
               if (current != null && isPanelGroup(current)) {
                  sb.append(faces);
               }

               current = t.substring(2).trim();
               sb.append(line).append('\n');
            } else {
               if (t.startsWith("vt ")) {
                  String[] tok = t.split("\\s+");
                  if (tok.length >= 3) {
                     try {
                        float u = Float.parseFloat(tok[1]);
                        float v = Float.parseFloat(tok[2]);
                        sb.append(String.format(Locale.ROOT, "vt %.6f %.6f", u, 0.5F + 0.5F * v));
                        if (tok.length >= 4) {
                           sb.append(' ').append(tok[3]);
                        }

                        sb.append('\n');
                        continue;
                     } catch (NumberFormatException var25) {
                     }
                  }
               }

               sb.append(line).append('\n');
            }
         }

         if (current != null && isPanelGroup(current)) {
            sb.append(faces);
         }

         return sb.toString();
      }
   }

   private static boolean isPanelGroup(String name) {
      for(String g : PANEL_GROUPS) {
         if (g.equals(name)) {
            return true;
         }
      }

      return false;
   }

   public static void clear() {
      CACHE.clear();
      FAILED.clear();
   }
}
