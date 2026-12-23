package com.yourname.contractspirit.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.yourname.contractspirit.ContractSpirit;
import com.yourname.contractspirit.combat.SoulAppearance;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public final class SoulTextureFactory {
   private static final int MAX_CACHE = 160;
   private static final int MAX_PENDING = 64;
   private static final Panel PANEL_A = new Panel(0.59375F, 0.8515625F, 0.6230469F, 0.75390625F, false);
   private static final Panel PANEL_B = new Panel(0.46753F, 0.87031F, 0.64018F, 0.84157F, false);
   private static final Panel PANEL_C = new Panel(0.03125F, 0.96875F, 0.015625F, 0.484375F, true);
   private static final Panel PANEL_D = new Panel(0.0625F, 0.9375F, 0.140625F, 0.359375F, true);
   private static final Map<String, ResourceLocation> CACHE = new LinkedHashMap<String, ResourceLocation>(32, 0.75F, true) {
      protected boolean removeEldestEntry(Map.Entry<String, ResourceLocation> eldest) {
         if (this.size() <= 160) {
            return false;
         } else {
            TextureManager tm = Minecraft.getInstance().getTextureManager();
            if (tm != null) {
               tm.release((ResourceLocation)eldest.getValue());
            }

            return true;
         }
      }
   };
   private static final Map<String, ResourceLocation> FALLBACK = new LinkedHashMap();
   private static final Set<String> FALLBACK_FAILED = new HashSet();
   private static final Map<String, Pending> DEFAULT_WAIT = new LinkedHashMap();
   private static final Map<String, Pending> PENDING = new LinkedHashMap();
   private static final Set<String> FAILED = new HashSet();
   private static final Map<String, Layer> LAYERS = new HashMap();
   private static final Set<String> LAYER_MISSING = new HashSet();

   private SoulTextureFactory() {
   }

   @Nullable
   private static Layer layer(String name) {
      if (name == null) {
         return null;
      } else {
         Layer l = (Layer)LAYERS.get(name);
         if (l != null) {
            return l;
         } else if (LAYER_MISSING.contains(name)) {
            return null;
         } else {
            ResourceManager rm = Minecraft.getInstance().getResourceManager();
            if (rm == null) {
               return null;
            } else {
               NativeImage img = readResourceImage(rm, new ResourceLocation("contract_spirit", "textures/entity/soul_layer/" + name + ".png"));
               if (img == null) {
                  LAYER_MISSING.add(name);
                  return null;
               } else {
                  Layer var18;
                  try {
                     int w = img.getWidth();
                     int h = img.getHeight();
                     int[] argb = new int[w * h];

                     for(int y = 0; y < h; ++y) {
                        for(int x = 0; x < w; ++x) {
                           int p = img.getPixelRGBA(x, y);
                           int a = p >>> 24 & 255;
                           int r = p & 255;
                           int g = p >>> 8 & 255;
                           int b = p >>> 16 & 255;
                           argb[y * w + x] = a << 24 | r << 16 | g << 8 | b;
                        }
                     }

                     l = new Layer(w, h, argb);
                     LAYERS.put(name, l);
                     var18 = l;
                  } finally {
                     img.close();
                  }

                  return var18;
               }
            }
         }
      }
   }

   @Nullable
   private static float[] sampleLayer(@Nullable Layer l, float nx, float ny, float alphaScale) {
      if (l == null) {
         return null;
      } else {
         int sx = (int)Math.floor((double)((nx + 1.0F) * 0.5F * (float)l.w));
         int sy = (int)Math.floor((double)((1.0F - ny) * 0.5F * (float)l.h));
         if (sx >= 0 && sx < l.w && sy >= 0 && sy < l.h) {
            int c = l.argb[sy * l.w + sx];
            int a = c >>> 24 & 255;
            if (a <= 2) {
               return null;
            } else {
               float alpha = (float)a / 255.0F * alphaScale;
               return alpha <= 0.002F ? null : new float[]{(float)(c >>> 16 & 255), (float)(c >>> 8 & 255), (float)(c & 255), alpha};
            }
         } else {
            return null;
         }
      }
   }

   @Nullable
   public static ResourceLocation textureFor(SoulAppearance.Spec spec, @Nullable ResourceLocation originalTexture) {
      if (spec == null) {
         return null;
      } else {
         Panel panel = panelFor(spec.variant);
         if (panel == null) {
            return null;
         } else {
            String var10000 = spec.key;
            String key = var10000 + "|" + String.valueOf(originalTexture);
            ResourceLocation cached = (ResourceLocation)CACHE.get(key);
            if (cached != null) {
               return cached;
            } else if (spec.portraitOk && !FAILED.contains(key)) {
               if (!PENDING.containsKey(key) && PENDING.size() < 64) {
                  PENDING.put(key, new Pending(spec, originalTexture));
                  SoulMaidPortrait.request(spec.portraitKey, spec.modelId, spec.maidTag);
               }

               return panel.doubled ? defaultPanel(key, spec, originalTexture) : null;
            } else {
               return panel.doubled ? defaultPanel(key, spec, originalTexture) : null;
            }
         }
      }
   }

   @Nullable
   private static ResourceLocation defaultPanel(String key, SoulAppearance.Spec spec, @Nullable ResourceLocation originalTexture) {
      ResourceLocation rl = (ResourceLocation)FALLBACK.get(key);
      if (rl != null) {
         return rl;
      } else if (FALLBACK_FAILED.contains(key)) {
         return null;
      } else {
         if (!DEFAULT_WAIT.containsKey(key) && DEFAULT_WAIT.size() < 64) {
            DEFAULT_WAIT.put(key, new Pending(spec, originalTexture));
         }

         return null;
      }
   }

   public static void tick() {
      SoulMaidPortrait.tick();
      if (!DEFAULT_WAIT.isEmpty() || !PENDING.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.getResourceManager() != null) {
            int budget = 2;
            Iterator<Map.Entry<String, Pending>> it = DEFAULT_WAIT.entrySet().iterator();

            while(it.hasNext() && budget > 0) {
               Map.Entry<String, Pending> en = (Map.Entry)it.next();
               it.remove();
               --budget;
               Pending pd = (Pending)en.getValue();

               try {
                  ResourceLocation rl = build(mc, pd.spec, pd.originalTexture, (SoulMaidPortrait.Portrait)null, (String)en.getKey());
                  if (rl != null) {
                     FALLBACK.put((String)en.getKey(), rl);
                  } else {
                     FALLBACK_FAILED.add((String)en.getKey());
                  }
               } catch (Throwable t) {
                  FALLBACK_FAILED.add((String)en.getKey());
                  ContractSpirit.LOGGER.warn("[contract_spirit] default soul panel '{}' failed: {}", pd.spec.key, t.toString());
               }
            }

            it = PENDING.entrySet().iterator();

            while(it.hasNext() && budget > 0) {
               Map.Entry<String, Pending> en = (Map.Entry)it.next();
               Pending pd = (Pending)en.getValue();
               String portraitKey = pd.spec.portraitKey;
               if (SoulMaidPortrait.isFailed(portraitKey)) {
                  FAILED.add((String)en.getKey());
                  it.remove();
                  Panel panel = panelFor(pd.spec.variant);
                  if (panel != null && panel.doubled && !FALLBACK.containsKey(en.getKey()) && !FALLBACK_FAILED.contains(en.getKey())) {
                     DEFAULT_WAIT.put((String)en.getKey(), pd);
                  }
               } else {
                  SoulMaidPortrait.Portrait portrait = SoulMaidPortrait.get(portraitKey);
                  if (portrait != null) {
                     it.remove();
                     --budget;

                     try {
                        ResourceLocation rl = build(mc, pd.spec, pd.originalTexture, portrait, (String)en.getKey());
                        if (rl != null) {
                           CACHE.put((String)en.getKey(), rl);
                           FALLBACK.remove(en.getKey());
                        } else {
                           FAILED.add((String)en.getKey());
                        }
                     } catch (Throwable t) {
                        FAILED.add((String)en.getKey());
                        ContractSpirit.LOGGER.warn("[contract_spirit] soul panel texture '{}' failed: {}", pd.spec.key, t.toString());
                     }
                  }
               }
            }

         }
      }
   }

   public static void clear() {
      TextureManager tm = Minecraft.getInstance().getTextureManager();
      if (tm != null) {
         Set<ResourceLocation> seen = new HashSet();

         for(ResourceLocation rl : CACHE.values()) {
            if (seen.add(rl)) {
               tm.release(rl);
            }
         }

         for(ResourceLocation rl : FALLBACK.values()) {
            if (seen.add(rl)) {
               tm.release(rl);
            }
         }
      }

      CACHE.clear();
      FALLBACK.clear();
      FALLBACK_FAILED.clear();
      DEFAULT_WAIT.clear();
      PENDING.clear();
      FAILED.clear();
      SoulMaidPortrait.clear();
   }

   @Nullable
   private static Panel panelFor(String variant) {
      if (variant == null) {
         return null;
      } else {
         switch (variant) {
            case "extreme_love":
            case "extreme_loyalty":
            case "extreme_joy":
            case "extreme_fear":
            case "extreme_dread":
            case "extreme_hatred":
            case "extreme_supreme":
            case "extreme_slain":
            case "trine":
            case "mad":
               return PANEL_A;
            case "extreme_obsession":
            case "gluttony":
            case "oath":
               return PANEL_B;
            case "extreme_yearning":
            case "moon":
            case "twin":
               return PANEL_C;
            case "guide":
               return PANEL_D;
            default:
               return null;
         }
      }
   }

   @Nullable
   private static ResourceLocation build(Minecraft mc, SoulAppearance.Spec spec, @Nullable ResourceLocation originalTexture, @Nullable SoulMaidPortrait.Portrait portrait, String cacheKey) {
      ResourceManager rm = mc.getResourceManager();
      if (rm == null) {
         return null;
      } else {
         Panel panel = panelFor(spec.variant);
         if (panel == null) {
            return null;
         } else {
            NativeImage base = loadBase(rm, originalTexture, spec.variant);
            if (base == null) {
               return null;
            } else {
               NativeImage composed;
               try {
                  if (panel.doubled) {
                     NativeImage doubled = doubleHeight(base);
                     base.close();
                     base = doubled;
                  }

                  composed = compose(base, portrait, spec, panel);
               } finally {
                  base.close();
               }

               DynamicTexture texture = new DynamicTexture(composed);
               ResourceLocation rl = new ResourceLocation("contract_spirit", "dynamic/soul_blade/" + Integer.toHexString(cacheKey.hashCode()));
               TextureManager tm = mc.getTextureManager();
               tm.release(rl);
               tm.register(rl, texture);
               return rl;
            }
         }
      }
   }

   private static NativeImage doubleHeight(NativeImage src) {
      int w = src.getWidth();
      int h = src.getHeight();
      NativeImage out = new NativeImage(w, h * 2, false);

      for(int y = 0; y < h; ++y) {
         for(int x = 0; x < w; ++x) {
            out.setPixelRGBA(x, y, src.getPixelRGBA(x, y));
         }
      }

      return out;
   }

   private static NativeImage compose(NativeImage base, @Nullable SoulMaidPortrait.Portrait p, SoulAppearance.Spec spec, Panel panel) {
      int W = base.getWidth();
      int H = base.getHeight();
      NativeImage out = new NativeImage(W, H, false);

      for(int y = 0; y < H; ++y) {
         for(int x = 0; x < W; ++x) {
            out.setPixelRGBA(x, y, base.getPixelRGBA(x, y));
         }
      }

      int x0 = Math.round(panel.u0 * (float)W);
      int x1 = Math.round(panel.u1 * (float)W);
      int y0 = Math.round((1.0F - panel.v1) * (float)H);
      int y1 = Math.round((1.0F - panel.v0) * (float)H);
      float cx = (float)(x0 + x1) * 0.5F;
      float cy = (float)(y0 + y1) * 0.5F;
      float hx = (float)(x1 - x0) * 0.5F;
      float hy = (float)(y1 - y0) * 0.5F;
      if (!(hx <= 0.0F) && !(hy <= 0.0F)) {
         int glow = spec.glowColor;
         float gr = (float)(glow >>> 16 & 255);
         float gg = (float)(glow >>> 8 & 255);
         float gb = (float)(glow & 255);
         int stage = Math.max(1, Math.min(5, spec.stage));
         int bg = panelBackground(base, x0, x1, y0, y1, cx, cy, hx, hy);
         boolean hasBg = bg >>> 24 != 0;
         float bgr;
         float bgg;
         float bgb;
         if (hasBg) {
            bgr = (float)(bg >>> 16 & 255);
            bgg = (float)(bg >>> 8 & 255);
            bgb = (float)(bg & 255);
         } else {
            bgr = 16.0F + gr * 0.1F;
            bgg = 12.0F + gg * 0.1F;
            bgb = 24.0F + gb * 0.1F;
         }

         float r = p == null ? 0.0F : (float)p.w / (float)p.h;
         float pa = r / (1.0F + r);
         float pb = 1.0F / (1.0F + r);
         int sub = 4;
         float inv = 1.0F / (float)(sub * sub);
         float subNx = 1.0F / hx;
         float subNy = 1.0F / hy;

         for(int y = y0; y < y1; ++y) {
            for(int x = x0; x < x1; ++x) {
               float nx = ((float)x + 0.5F - cx) / hx;
               float ny = (cy - ((float)y + 0.5F)) / hy;
               float d = Math.abs(nx) + Math.abs(ny);
               if (!(d > 1.0F)) {
                  float sr = 0.0F;
                  float sg = 0.0F;
                  float sb = 0.0F;
                  float sa = 0.0F;
                  if (p != null) {
                     for(int j = 0; j < sub; ++j) {
                        float oy = (((float)j + 0.5F) / (float)sub - 0.5F) * subNy;

                        for(int i = 0; i < sub; ++i) {
                           float ox = (((float)i + 0.5F) / (float)sub - 0.5F) * subNx;
                           float sx = (nx + ox) / pa;
                           float sy = (ny + oy) / pb;
                           if (!(sx < -1.0F) && !(sx > 1.0F) && !(sy < -1.0F) && !(sy > 1.0F)) {
                              float u = (sx + 1.0F) * 0.5F;
                              float v = (1.0F - sy) * 0.5F;
                              int px = Math.max(0, Math.min(p.w - 1, (int)(u * (float)p.w)));
                              int py = Math.max(0, Math.min(p.h - 1, (int)(v * (float)p.h)));
                              int c = p.argb[py * p.w + px];
                              float pAlpha = (float)(c >>> 24 & 255) / 255.0F;
                              sr += (float)(c >>> 16 & 255) * pAlpha;
                              sg += (float)(c >>> 8 & 255) * pAlpha;
                              sb += (float)(c & 255) * pAlpha;
                              sa += pAlpha;
                           }
                        }
                     }

                     sr *= inv;
                     sg *= inv;
                     sb *= inv;
                     sa *= inv;
                  }

                  float cr = bgr * (1.0F - sa) + sr;
                  float cg = bgg * (1.0F - sa) + sg;
                  float cb = bgb * (1.0F - sa) + sb;
                  int o = base.getPixelRGBA(x, y);
                  float oa = (float)(o >>> 24 & 255) / 255.0F;
                  if (oa > 0.02F) {
                     float or = (float)(o & 255);
                     float og = (float)(o >>> 8 & 255);
                     float ob = (float)(o >>> 16 & 255);
                     float dist = Math.max(Math.abs(or - bgr), Math.max(Math.abs(og - bgg), Math.abs(ob - bgb)));
                     float t = Math.min(1.0F, Math.max(0.0F, (dist - 10.0F) / 70.0F));
                     float fa = oa * t * 0.2F;
                     if (fa > 0.002F) {
                        cr = cr * (1.0F - fa) + or * fa;
                        cg = cg * (1.0F - fa) + og * fa;
                        cb = cb * (1.0F - fa) + ob * fa;
                     }
                  }

                  if (stage >= 2) {
                     float rimW = 0.05F + 0.02F * (float)(stage - 2);
                     float edge = d - (1.0F - rimW);
                     if (edge > 0.0F) {
                        float t = Math.min(1.0F, edge / rimW) * 0.55F;
                        cr = cr * (1.0F - t) + Math.min(255.0F, gr * 1.15F + 30.0F) * t;
                        cg = cg * (1.0F - t) + Math.min(255.0F, gg * 1.15F + 30.0F) * t;
                        cb = cb * (1.0F - t) + Math.min(255.0F, gb * 1.15F + 30.0F) * t;
                     }
                  }

                  if (stage >= 3) {
                     float rimW = 0.05F + 0.02F * (float)(stage - 2);
                     float line = 1.0F - rimW - 0.05F;
                     if (Math.abs(d - line) < 0.018F) {
                        cr = cr * 0.7F + gr * 0.3F;
                        cg = cg * 0.7F + gg * 0.3F;
                        cb = cb * 0.7F + gb * 0.3F;
                     }
                  }

                  if (stage >= 5) {
                     int hash = x * 7919 + y * 104729 & 255;
                     if (hash < 2) {
                        cr = Math.min(255.0F, cr * 0.35F + 190.0F);
                        cg = Math.min(255.0F, cg * 0.35F + 190.0F);
                        cb = Math.min(255.0F, cb * 0.35F + 200.0F);
                     }
                  }

                  if (spec.form >= 1 && spec.form <= 3) {
                     String layerName = spec.form == 1 ? "blade" : (spec.form == 2 ? "moon" : "soul");
                     float[] la = sampleLayer(layer(layerName), nx, ny, 0.38F + 0.04F * (float)(stage - 1));
                     if (la != null) {
                        cr = cr * (1.0F - la[3]) + la[0] * la[3];
                        cg = cg * (1.0F - la[3]) + la[1] * la[3];
                        cb = cb * (1.0F - la[3]) + la[2] * la[3];
                     }
                  }

                  if (spec.union) {
                     float[] la = sampleLayer(layer("union"), nx, ny, 0.62F);
                     if (la != null) {
                        cr = cr * (1.0F - la[3]) + la[0] * la[3];
                        cg = cg * (1.0F - la[3]) + la[1] * la[3];
                        cb = cb * (1.0F - la[3]) + la[2] * la[3];
                     }
                  }

                  out.setPixelRGBA(x, y, (int)cr | (int)cg << 8 | (int)cb << 16 | -16777216);
               }
            }
         }

         return out;
      } else {
         return out;
      }
   }

   private static int panelBackground(NativeImage base, int x0, int x1, int y0, int y1, float cx, float cy, float hx, float hy) {
      Map<Integer, Integer> counts = new HashMap();
      int best = 0;
      int bestCount = 0;

      for(int y = y0; y < y1; ++y) {
         for(int x = x0; x < x1; ++x) {
            float nx = ((float)x + 0.5F - cx) / hx;
            float ny = (cy - ((float)y + 0.5F)) / hy;
            if (!(Math.abs(nx) + Math.abs(ny) > 1.0F)) {
               int o = base.getPixelRGBA(x, y);
               if ((o >>> 24 & 255) >= 20) {
                  int rgb = (o >>> 16 & 255) << 16 | (o >>> 8 & 255) << 8 | o & 255;
                  int key = rgb & 16579836;
                  int n = (Integer)counts.merge(key, 1, Integer::sum);
                  if (n > bestCount) {
                     bestCount = n;
                     best = -16777216 | key;
                  }
               }
            }
         }
      }

      return best;
   }

   @Nullable
   private static NativeImage loadBase(ResourceManager rm, @Nullable ResourceLocation originalTexture, String variant) {
      if (originalTexture != null) {
         NativeImage img = readResourceImage(rm, originalTexture);
         if (img != null) {
            return img;
         }
      }

      ResourceLocation fb = fallbackBase(variant);
      if (fb != null) {
         NativeImage img = readResourceImage(rm, fb);
         if (img != null) {
            return img;
         }
      }

      return null;
   }

   @Nullable
   private static ResourceLocation fallbackBase(String variant) {
      String ns = "contract_spirit";
      switch (variant) {
         case "extreme_yearning" -> {
            return new ResourceLocation(ns, "model/named/extreme_yearning.png");
         }
         case "extreme_love" -> {
            return new ResourceLocation(ns, "model/named/extreme_love.png");
         }
         case "extreme_obsession" -> {
            return new ResourceLocation(ns, "model/named/extreme_obsession.png");
         }
         case "extreme_loyalty" -> {
            return new ResourceLocation(ns, "model/named/extreme_loyalty.png");
         }
         case "extreme_joy" -> {
            return new ResourceLocation(ns, "model/named/extreme_joy.png");
         }
         case "extreme_fear" -> {
            return new ResourceLocation(ns, "model/named/extreme_fear.png");
         }
         case "extreme_dread" -> {
            return new ResourceLocation(ns, "model/named/extreme_dread.png");
         }
         case "extreme_hatred" -> {
            return new ResourceLocation(ns, "model/named/hatred.png");
         }
         case "extreme_slain" -> {
            return new ResourceLocation(ns, "model/named/hatred_slain.png");
         }
         case "extreme_supreme" -> {
            return new ResourceLocation(ns, "model/named/supreme.png");
         }
         case "guide" -> {
            return new ResourceLocation(ns, "model/named/guide.png");
         }
         case "moon" -> {
            return new ResourceLocation(ns, "model/named/moon.png");
         }
         case "oath" -> {
            return new ResourceLocation(ns, "model/named/oath.png");
         }
         case "trine" -> {
            return new ResourceLocation(ns, "model/named/trine.png");
         }
         case "gluttony" -> {
            return new ResourceLocation(ns, "model/named/gluttony.png");
         }
         case "mad" -> {
            return new ResourceLocation(ns, "model/named/mad.png");
         }
         case "twin" -> {
            return new ResourceLocation(ns, "model/named/twin.png");
         }
         default -> {
            return new ResourceLocation("slashblade", "model/blade.png");
         }
      }
   }

   @Nullable
   private static NativeImage readResourceImage(ResourceManager rm, ResourceLocation rl) {
      try {
         Optional<Resource> res = rm.getResource(rl);
         if (res.isEmpty()) {
            return null;
         } else {
            InputStream in = ((Resource)res.get()).open();

            NativeImage var4;
            try {
               var4 = NativeImage.read(in);
            } catch (Throwable var7) {
               if (in != null) {
                  try {
                     in.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (in != null) {
               in.close();
            }

            return var4;
         }
      } catch (Throwable var8) {
         return null;
      }
   }

   private static final class Panel {
      final float u0;
      final float u1;
      final float v0;
      final float v1;
      final boolean doubled;

      Panel(float u0, float u1, float v0, float v1, boolean doubled) {
         this.u0 = u0;
         this.u1 = u1;
         this.v0 = v0;
         this.v1 = v1;
         this.doubled = doubled;
      }
   }

   private static final class Pending {
      final SoulAppearance.Spec spec;
      @Nullable
      final ResourceLocation originalTexture;

      Pending(SoulAppearance.Spec spec, @Nullable ResourceLocation originalTexture) {
         this.spec = spec;
         this.originalTexture = originalTexture;
      }
   }

   private static final class Layer {
      final int w;
      final int h;
      final int[] argb;

      Layer(int w, int h, int[] argb) {
         this.w = w;
         this.h = h;
         this.argb = argb;
      }
   }
}
