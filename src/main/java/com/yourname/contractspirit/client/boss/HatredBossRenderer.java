package com.yourname.contractspirit.client.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yourname.contractspirit.entity.HatredBossEntity;
import com.yourname.contractspirit.entity.ModEntities;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class HatredBossRenderer extends EntityRenderer<HatredBossEntity> {
   private final HumanoidModel<LivingEntity> model;

   public HatredBossRenderer(EntityRendererProvider.Context context) {
      super(context);
      this.model = new HumanoidModel(context.bakeLayer(ModelLayers.PLAYER));
      this.shadowRadius = 0.9F;
   }

   @SubscribeEvent
   public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)ModEntities.HATRED_BOSS.get(), HatredBossRenderer::new);
   }

   public ResourceLocation getTextureLocation(HatredBossEntity entity) {
      UUID owner = entity.getOwnerUuid();
      if (owner != null) {
         if (Minecraft.getInstance().level != null) {
            Player var4 = Minecraft.getInstance().level.getPlayerByUUID(owner);
            if (var4 instanceof AbstractClientPlayer) {
               AbstractClientPlayer acp = (AbstractClientPlayer)var4;
               return acp.getSkinTextureLocation();
            }
         }

         return DefaultPlayerSkin.getDefaultSkin(owner);
      } else {
         return DefaultPlayerSkin.getDefaultSkin(entity.getUUID());
      }
   }

   protected boolean shouldShowName(HatredBossEntity entity) {
      return entity.isCustomNameVisible() || super.shouldShowName(entity);
   }

   public void render(HatredBossEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      if (!entity.isDefeatHandled() || entity.isShattering()) {
         boolean shattering = entity.isShattering();
         boolean veiled = entity.isVeiled() && !shattering;
         ResourceLocation skin = this.getTextureLocation(entity);
         float bodyYaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
         float headYaw = Mth.rotLerp(partialTicks, entity.yHeadRotO, entity.yHeadRot) - bodyYaw;
         float headPitch = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());
         float time = (float)entity.tickCount + partialTicks;
         float fade = shattering ? 0.45F + 0.35F * Mth.sin(time * 1.3F) : 1.0F;
         float alpha = (veiled ? 0.22F : 0.62F) * fade;
         float scale = 1.14F;
         poseStack.pushPose();
         poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
         poseStack.scale(-scale, -scale, scale);
         poseStack.translate((double)0.0F, -1.501, (double)0.0F);
         HumanoidModel<LivingEntity> m = this.model;
         m.attackTime = entity.getAttackAnim(partialTicks);
         m.riding = false;
         m.crouching = false;
         m.young = false;
         m.rightArmPose = ArmPose.EMPTY;
         m.leftArmPose = ArmPose.EMPTY;
         m.hat.visible = false;
         m.setupAnim(entity, 0.0F, 0.0F, time, headYaw, headPitch);
         VertexConsumer body = buffer.getBuffer(RenderType.entityTranslucent(skin));
         float br = !veiled && !shattering ? 0.52F : 0.32F;
         float bg = 0.08F;
         float bb = 0.11F;
         m.renderToBuffer(poseStack, body, 15728880, OverlayTexture.NO_OVERLAY, br, bg, bb, alpha);
         VertexConsumer glow = buffer.getBuffer(RenderType.eyes(skin));
         boolean charging = entity.isCharging();
         float gr = charging ? 1.0F : 0.9F;
         float gg = charging ? 0.32F : 0.14F;
         float gb = charging ? 0.26F : 0.16F;
         float ga = (veiled ? 0.18F : 0.48F) * fade;
         m.renderToBuffer(poseStack, glow, 15728880, OverlayTexture.NO_OVERLAY, gr, gg, gb, ga);
         if (charging && !veiled && !shattering) {
            float pulse = 0.5F + 0.5F * Mth.sin(time * 0.9F);
            VertexConsumer pulseBuf = buffer.getBuffer(RenderType.eyes(skin));
            m.renderToBuffer(poseStack, pulseBuf, 15728880, OverlayTexture.NO_OVERLAY, 1.0F, 0.45F + 0.22F * pulse, 0.38F, 0.3F + 0.15F * pulse);
         }

         poseStack.popPose();
         super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
      }
   }
}
