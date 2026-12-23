package com.yourname.contractspirit.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.yourname.contractspirit.ContractSpirit;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class SoulMaidPortrait {
   private static final int SIZE = 256;
   private static final int SCALE = 86;
   private static final int FEET_Y = 222;
   private static final int TICKS = 12;
   private static final Map<String, Portrait> CACHE = new HashMap();
   private static final Set<String> FAILED = new HashSet();
   private static final Map<String, Job> WANTED = new LinkedHashMap();
   private static boolean busy = false;

   private SoulMaidPortrait() {
   }

   public static void request(String key, String modelId, @Nullable CompoundTag maidTag) {
      if (key != null && !key.isEmpty()) {
         if (!CACHE.containsKey(key) && !FAILED.contains(key) && !WANTED.containsKey(key)) {
            WANTED.put(key, new Job(modelId, maidTag == null ? new CompoundTag() : maidTag.copy()));
         }
      }
   }

   @Nullable
   public static Portrait get(String key) {
      return (Portrait)CACHE.get(key);
   }

   public static boolean isFailed(String key) {
      return FAILED.contains(key);
   }

   public static boolean isWanted(String key) {
      return WANTED.containsKey(key);
   }

   public static void clear() {
      CACHE.clear();
      FAILED.clear();
      WANTED.clear();
   }

   public static void tick() {
      if (!WANTED.isEmpty() && !busy) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            busy = true;

            try {
               int budget = 1;
               Iterator<Map.Entry<String, Job>> it = WANTED.entrySet().iterator();

               while(it.hasNext() && budget > 0) {
                  Map.Entry<String, Job> en = (Map.Entry)it.next();
                  it.remove();
                  --budget;

                  try {
                     Portrait p = render(mc, (Job)en.getValue());
                     if (p != null) {
                        CACHE.put((String)en.getKey(), p);
                     } else {
                        FAILED.add((String)en.getKey());
                     }
                  } catch (Throwable t) {
                     FAILED.add((String)en.getKey());
                     ContractSpirit.LOGGER.warn("[contract_spirit] maid portrait '{}' failed: {}", en.getKey(), t.toString());
                  }
               }
            } finally {
               busy = false;
            }

         }
      }
   }

   @Nullable
   private static Portrait render(Minecraft mc, Job job) throws Exception {
      Level level = mc.level;
      if (level == null) {
         return null;
      } else if (job.modelId != null && !job.modelId.isEmpty() && job.modelId.contains(":")) {
         CompoundTag src = job.maidTag;
         if (src.isEmpty()) {
            return null;
         } else {
            CompoundTag tag = src.copy();
            tag.remove("YsmRouletteAnim");
            tag.remove("YsmRoamingVars");
            tag.remove("YsmRoamingUpdateFlag");
            String modelInTag = tag.getString("ModelId");
            if (!modelInTag.isEmpty() && modelInTag.contains(":")) {
               if (tag.getBoolean("IsYsmModel") && tag.getString("YsmModelId").isEmpty()) {
                  return null;
               } else if (!maidModelExists(modelInTag)) {
                  return null;
               } else {
                  Class<?> cls = Class.forName("com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid");
                  Constructor<?> ctor = cls.getConstructor(Level.class);
                  Object obj = ctor.newInstance(level);
                  if (obj instanceof LivingEntity) {
                     LivingEntity maid = (LivingEntity)obj;

                     try {
                        maid.load(tag);
                     } catch (Throwable t) {
                        ContractSpirit.LOGGER.warn("[contract_spirit] maid portrait load failed (model '{}'): {}", modelInTag, t.toString());
                        return null;
                     }

                     Method getModelId = cls.getMethod("getModelId");
                     String loadedModel = (String)getModelId.invoke(maid);
                     if (loadedModel != null && !loadedModel.isEmpty() && loadedModel.contains(":")) {
                        maid.setDeltaMovement((double)0.0F, (double)0.0F, (double)0.0F);
                        maid.hurtTime = 0;
                        maid.deathTime = 0;
                        maid.setPose(Pose.STANDING);
                        maid.setYRot(180.0F);
                        maid.yRotO = 180.0F;
                        maid.setXRot(0.0F);
                        maid.xRotO = 0.0F;
                        maid.setYHeadRot(180.0F);
                        maid.yHeadRotO = 180.0F;
                        maid.setYBodyRot(180.0F);
                        maid.yBodyRotO = 180.0F;
                        maid.tickCount = 12;
                        return capture(mc, maid);
                     } else {
                        return null;
                     }
                  } else {
                     return null;
                  }
               }
            } else {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   private static boolean maidModelExists(String modelId) {
      try {
         Class<?> cpl = Class.forName("com.github.tartaricacid.touhoulittlemaid.client.resource.CustomPackLoader");
         Object models = cpl.getField("MAID_MODELS").get((Object)null);
         Method contains = models.getClass().getMethod("containsInfo", String.class);
         return Boolean.TRUE.equals(contains.invoke(models, modelId));
      } catch (Throwable var4) {
         return true;
      }
   }

   @Nullable
   private static Portrait capture(Minecraft mc, LivingEntity maid) {
      RenderTarget rt = new RenderTarget(true) {
      };

      GuiGraphics gui;
      Portrait portrait = null;
      try {
         rt.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         rt.createBuffers(256, 256, true);
         rt.bindWrite(true);
         Matrix4f prevProj = new Matrix4f(RenderSystem.getProjectionMatrix());
         RenderSystem.disableScissor();
         RenderSystem.colorMask(true, true, true, true);
         rt.clear(Minecraft.ON_OSX);
         RenderSystem.setProjectionMatrix((new Matrix4f()).setOrtho(0.0F, 256.0F, 256.0F, 0.0F, 1000.0F, 21000.0F), VertexSorting.ORTHOGRAPHIC_Z);
         RenderSystem.getModelViewStack().pushPose();
         RenderSystem.getModelViewStack().setIdentity();
         RenderSystem.applyModelViewMatrix();

         try {
            MultiBufferSource.BufferSource buffers = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
            gui = new GuiGraphics(mc, buffers);
            Quaternionf pose = (new Quaternionf()).rotateZ((float)Math.PI);
            Quaternionf camera = new Quaternionf();
            InventoryScreen.renderEntityInInventory(gui, 128, 222, 86, pose, camera, maid);
            buffers.endBatch();
         } finally {
            RenderSystem.getModelViewStack().popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(prevProj, VertexSorting.ORTHOGRAPHIC_Z);
         }

         GlStateManager._bindTexture(rt.getColorTextureId());
         NativeImage img = new NativeImage(256, 256, false);

         try {
            img.downloadTexture(0, false);
            img.flipY();
            portrait = trim(img);
         } finally {
            img.close();
            GlStateManager._bindTexture(0);
         }
      } finally {
         rt.unbindWrite();
         rt.destroyBuffers();
         RenderTarget main = mc.getMainRenderTarget();
         if (main != null) {
            main.bindWrite(true);
         }

         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(true);
         RenderSystem.enableCull();
         RenderSystem.colorMask(true, true, true, true);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.defaultBlendFunc();
      }

      return portrait;
   }

   @Nullable
   private static Portrait trim(NativeImage img) {
      int w = img.getWidth();
      int h = img.getHeight();
      int minX = w;
      int minY = h;
      int maxX = -1;
      int maxY = -1;

      for(int y = 0; y < h; ++y) {
         for(int x = 0; x < w; ++x) {
            int p = img.getPixelRGBA(x, y);
            int a = p >>> 24 & 255;
            if (a > 8) {
               if (x < minX) {
                  minX = x;
               }

               if (y < minY) {
                  minY = y;
               }

               if (x > maxX) {
                  maxX = x;
               }

               if (y > maxY) {
                  maxY = y;
               }
            }
         }
      }

      if (maxX >= minX && maxY >= minY) {
         int bw = maxX - minX + 1;
         int bh = maxY - minY + 1;
         int[] argb = new int[bw * bh];

         for(int y = 0; y < bh; ++y) {
            for(int x = 0; x < bw; ++x) {
               int p = img.getPixelRGBA(minX + x, minY + y);
               int r = p & 255;
               int g = p >>> 8 & 255;
               int b = p >>> 16 & 255;
               int a = p >>> 24 & 255;
               argb[y * bw + x] = a << 24 | r << 16 | g << 8 | b;
            }
         }

         return new Portrait(bw, bh, argb);
      } else {
         return null;
      }
   }

   public static final class Portrait {
      public final int w;
      public final int h;
      public final int[] argb;

      Portrait(int w, int h, int[] argb) {
         this.w = w;
         this.h = h;
         this.argb = argb;
      }
   }

   private static final class Job {
      final String modelId;
      final CompoundTag maidTag;

      Job(String modelId, CompoundTag maidTag) {
         this.modelId = modelId;
         this.maidTag = maidTag;
      }
   }
}
