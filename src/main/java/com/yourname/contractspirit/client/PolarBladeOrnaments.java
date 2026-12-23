package com.yourname.contractspirit.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yourname.contractspirit.combat.SoulAppearance;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import mods.flammpfeil.slashblade.client.renderer.model.obj.Face;
import mods.flammpfeil.slashblade.client.renderer.model.obj.GroupObject;
import mods.flammpfeil.slashblade.client.renderer.model.obj.Vertex;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import mods.flammpfeil.slashblade.event.client.RenderOverrideEvent;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

final class PolarBladeOrnaments {
   private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/misc/white.png");
   private static final Map<WavefrontObject, Map<String, Mount>> MOUNTS = new WeakHashMap();

   private PolarBladeOrnaments() {
   }

   static void render(RenderOverrideEvent event) {
      String part = event.getTarget();
      if (part != null) {
         boolean var10000;
         switch (part) {
            case "item_blade":
            case "item_damaged":
            case "item_bladens":
            case "item_blade1":
               var10000 = true;
               break;
            default:
               var10000 = false;
         }

         boolean icon = var10000;
         if (event.isEnableEffect() && (icon || "blade".equals(part) || "blade_damaged".equals(part) || "sheath".equals(part))) {
            SoulAppearance.Polar polar = SoulAppearance.polarOf(event.getStack());
            if (polar != null) {
               Map<String, Mount> byPart = (Map)MOUNTS.computeIfAbsent(event.getOriginalModel(), (model) -> new HashMap());
               if (!byPart.containsKey(part)) {
                  byPart.put(part, locate(event.getOriginalModel(), part, icon));
               }

               Mount mount = (Mount)byPart.get(part);
               if (mount != null) {
                  VertexConsumer out = event.getBuffer().getBuffer(RenderType.entityCutoutNoCull(WHITE));
                  PoseStack.Pose pose = event.getPoseStack().last();
                  boolean sheath = "sheath".equals(part);
                  int light = event.getPackedLightIn();

                  for(int face = 1; face >= (mount.icon ? 1 : -1); face -= 2) {
                     Artist art = new Artist(out, pose, face, mount.angle, mount.size, light, polar.color());
                     art.gem(mount.base, 0.0F, 0.0F, 1.8F, 5.2F, 0.35F);
                     if (polar.stage() >= 2) {
                        art.gem(mount.base, -3.4F, 0.0F, 0.8F, 4.5F, 0.3F);
                        art.gem(mount.base, 3.4F, 0.0F, 0.8F, 4.5F, 0.3F);
                     }

                     if (polar.stage() >= 3) {
                        art.gem(mount.detail, 0.0F, 0.0F, 4.7F, 3.0F, 0.85F);
                     }

                     if (polar.stage() < 4 || !sheath && !icon) {
                        if (polar.stage() >= 4) {
                           art.gem(mount.detail, -6.4F, 0.0F, 1.1F, 1.5F, 0.45F);
                           art.gem(mount.detail, 6.4F, 0.0F, 1.1F, 1.5F, 0.45F);
                        }
                     } else {
                        art.gem(mount.charm, 0.0F, -2.0F, 1.0F, 2.4F, 0.5F);
                        art.gem(mount.charm, 0.0F, -5.2F, 1.2F, 2.3F, 0.55F);
                        art.gem(mount.charm, 0.0F, -10.0F, 3.1F, 4.1F, 1.15F);
                     }

                     if (polar.stage() == 5) {
                        art.spark(mount.detail, 0.0F, 0.0F, 1.25F, 2.2F);
                        if (sheath || icon) {
                           art.spark(mount.charm, 0.0F, -10.0F, 1.2F, 2.1F);
                        }
                     }
                  }

               }
            }
         }
      }
   }

   private static Mount locate(WavefrontObject model, String part, boolean icon) {
      if (model == null) {
         return null;
      } else {
         for(GroupObject group : model.groupObjects) {
            if (part.equalsIgnoreCase(group.name) && !group.faces.isEmpty()) {
               if (icon) {
                  boolean broken = "item_damaged".equals(part);
                  Point band = broken ? probe(group, -8.0F, -31.0F, true) : probe(group, -61.0F, 49.0F, true);
                  Point detail = broken ? probe(group, -18.0F, -22.0F, true) : probe(group, -51.0F, 41.0F, true);
                  Point charm = broken ? probe(group, 0.0F, -38.0F, true) : probe(group, -69.0F, 57.0F, true);
                  if (band != null) {
                     return new Mount(band, detail, charm, -0.62F, 0.87F, true);
                  }

                  return null;
               }

               float minX = Float.MAX_VALUE;
               float maxX = -Float.MAX_VALUE;

               for(Face face : group.faces) {
                  for(Vertex v : face.vertices) {
                     minX = Math.min(minX, v.x);
                     maxX = Math.max(maxX, v.x);
                  }
               }

               float span = maxX - minX;
               if (Float.isFinite(span) && !(span < 40.0F) && !(span > 1200.0F)) {
                  boolean sheath = "sheath".equals(part);
                  Point band = probe(group, maxX - span * (sheath ? 0.1F : 0.14F), 0.0F, false);
                  Point detail = probe(group, maxX - span * (sheath ? 0.24F : 0.27F), 0.0F, false);
                  Point charm = sheath ? probe(group, maxX - span * 0.17F, -4.0F, false) : null;
                  return band == null ? null : new Mount(band, detail, charm, 0.0F, Math.min(1.15F, Math.max(0.65F, span / 260.0F)), false);
               }

               return null;
            }
         }

         return null;
      }
   }

   private static Point probe(GroupObject group, float x, float y, boolean icon) {
      for(int dy : new int[]{0, -3, 3, -6, 6}) {
         for(int dx : new int[]{0, 3, -3, 7, -7}) {
            float px = x + (float)dx;
            float py = y + (float)dy;
            float far = Float.POSITIVE_INFINITY;
            float near = Float.NEGATIVE_INFINITY;

            for(Face f : group.faces) {
               if (f.vertices != null && f.vertices.length >= 3) {
                  Vertex a = f.vertices[0];

                  for(int i = 1; i + 1 < f.vertices.length; ++i) {
                     Vertex b = f.vertices[i];
                     Vertex c = f.vertices[i + 1];
                     float ux = b.x - a.x;
                     float uy = b.y - a.y;
                     float vx = c.x - a.x;
                     float vy = c.y - a.y;
                     float det = ux * vy - uy * vx;
                     if (!(Math.abs(det) < 1.0E-4F)) {
                        float s = ((px - a.x) * vy - (py - a.y) * vx) / det;
                        float t = (ux * (py - a.y) - uy * (px - a.x)) / det;
                        if (!(s < -0.001F) && !(t < -0.001F) && !(s + t > 1.001F)) {
                           float d = a.z + s * (b.z - a.z) + t * (c.z - a.z);
                           if (Float.isFinite(d) && (!icon || !(d <= 5.0F))) {
                              near = Math.max(near, d);
                              far = Math.min(far, d);
                           }
                        }
                     }
                  }
               }
            }

            if (near != Float.NEGATIVE_INFINITY) {
               return new Point(px, py, near, far);
            }
         }
      }

      return null;
   }

   private static int blend(int a, int b, float weight) {
      int r = Math.round((float)(a >> 16 & 255) * (1.0F - weight) + (float)(b >> 16 & 255) * weight);
      int g = Math.round((float)(a >> 8 & 255) * (1.0F - weight) + (float)(b >> 8 & 255) * weight);
      int v = Math.round((float)(a & 255) * (1.0F - weight) + (float)(b & 255) * weight);
      return r << 16 | g << 8 | v;
   }

   static void clear() {
      MOUNTS.clear();
   }

   private static record Point(float x, float y, float front, float back) {
   }

   private static record Mount(Point base, Point detail, Point charm, float angle, float size, boolean icon) {
   }

   private static final class Artist {
      final VertexConsumer out;
      final PoseStack.Pose pose;
      final int side;
      final int light;
      final int color;
      final int edge;
      final int peak;
      final float cosine;
      final float sine;
      final float scale;

      Artist(VertexConsumer out, PoseStack.Pose pose, int side, float angle, float scale, int light, int color) {
         this.out = out;
         this.pose = pose;
         this.side = side;
         this.light = light;
         this.color = color;
         this.edge = PolarBladeOrnaments.blend(color, 2431532, 0.58F);
         this.peak = PolarBladeOrnaments.blend(color, 16774364, 0.72F);
         this.cosine = (float)Math.cos((double)angle);
         this.sine = (float)Math.sin((double)angle);
         this.scale = scale;
      }

      void gem(Point p, float x, float y, float w, float h, float rise) {
         if (p != null) {
            this.diamond(p, x, y, w + 0.65F, h + 0.65F, 0.65F, rise, this.edge, this.edge, this.light);
            this.diamond(p, x, y, w, h, 0.91F, rise, this.color, this.peak, this.light);
         }
      }

      void spark(Point p, float x, float y, float w, float h) {
         if (p != null) {
            this.diamond(p, x, y, w, h, 2.2F, 0.31F, this.color, this.peak, 15728880);
         }
      }

      void diamond(Point p, float x, float y, float w, float h, float z, float rise, int rim, int top, int brightness) {
         this.triangle(p, x, y, x + w, y, x, y + h, z, rise, rim, top, brightness);
         this.triangle(p, x, y, x, y + h, x - w, y, z, rise, rim, top, brightness);
         this.triangle(p, x, y, x - w, y, x, y - h, z, rise, rim, top, brightness);
         this.triangle(p, x, y, x, y - h, x + w, y, z, rise, rim, top, brightness);
      }

      void triangle(Point p, float x, float y, float ax, float ay, float bx, float by, float z, float rise, int rim, int top, int brightness) {
         this.vertex(p, x, y, z + rise, top, brightness);
         this.vertex(p, ax, ay, z, rim, brightness);
         this.vertex(p, bx, by, z, rim, brightness);
         this.vertex(p, bx, by, z, rim, brightness);
      }

      void vertex(Point p, float x, float y, float depth, int rgb, int brightness) {
         float z = (this.side > 0 ? p.front : p.back) + (float)this.side * depth * this.scale;
         this.out.vertex(this.pose.pose(), p.x + (x * this.cosine - y * this.sine) * this.scale, p.y + (x * this.sine + y * this.cosine) * this.scale, z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(brightness).normal(this.pose.normal(), 0.0F, 0.0F, (float)this.side).endVertex();
      }
   }
}
