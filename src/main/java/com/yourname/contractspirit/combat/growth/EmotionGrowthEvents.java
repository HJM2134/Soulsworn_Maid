package com.yourname.contractspirit.combat.growth;

import com.yourname.contractspirit.combat.EmotionDynamics;
import com.yourname.contractspirit.combat.GluttonyHandler;
import com.yourname.contractspirit.util.Msg;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class EmotionGrowthEvents {
   private EmotionGrowthEvents() {
   }

   @SubscribeEvent
   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         EmotionDynamics.onPlayerTick(event);
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      EmotionDynamics.onLivingDeath(event);
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onLivingHurt(LivingHurtEvent event) {
      EmotionDynamics.onLivingHurt(event);
   }

   @SubscribeEvent
   public static void onToss(ItemTossEvent event) {
      Player player = event.getPlayer();
      if (player instanceof ServerPlayer sp) {
         if (!sp.level().isClientSide()) {
            ItemStack stack = event.getEntity().getItem();
            if (EmotionDynamics.isBlade(stack) && EmotionDynamics.hasSpirit(stack)) {
               EmotionDynamics.onBladeDropped(sp, stack);
            }

         }
      }
   }

   @SubscribeEvent
   public static void onPickup(EntityItemPickupEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         if (!player.level().isClientSide()) {
            ItemEntity item = event.getItem();
            ItemStack picked = item.getItem();
            if (EmotionDynamics.isBlade(picked) && EmotionDynamics.hasSpirit(picked) && !EmotionDynamics.isPinned(picked)) {
               EmotionDynamics.onBladePickedUp(player, picked);
            } else {
               ItemStack held = player.getMainHandItem();
               if (isActive(held)) {
                  EmotionDynamics.grantEvent(player, held, "joy_loot", 1);
               }

            }
         }
      }
   }

   @SubscribeEvent
   public static void onAdvancement(AdvancementEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         if (!player.level().isClientSide()) {
            if (event.getAdvancement() != null && event.getAdvancement().getDisplay() != null) {
               ItemStack held = player.getMainHandItem();
               if (isActive(held)) {
                  EmotionDynamics.grantEvent(player, held, "joy_goal", 1);
               }

            }
         }
      }
   }

   @SubscribeEvent
   public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         if (!player.level().isClientSide()) {
            ItemStack held = player.getMainHandItem();
            if (isActive(held)) {
               long now = player.level().getGameTime();
               EmotionDynamics.grantEvent(player, held, "yearning_new_place", 1);
               CompoundTag g = EmotionGateState.peek(held);
               if (g != null) {
                  long journey = g.getLong("journeyStart");
                  if (!g.getBoolean("journeyBroken") && journey > 0L && now - journey >= 72000L) {
                     EmotionDynamics.grantEvent(player, held, "loyalty_full_journey", 1);
                  }

               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW,
      receiveCanceled = true
   )
   public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
      handleFeed(event);
   }

   @SubscribeEvent(
      priority = EventPriority.LOW,
      receiveCanceled = true
   )
   public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
      handleFeed(event);
   }

   private static boolean isActive(ItemStack stack) {
      return stack != null && !stack.isEmpty() && EmotionDynamics.isBlade(stack) && EmotionDynamics.hasSpirit(stack) && !EmotionDynamics.isPinned(stack);
   }

   private static boolean isFeedable(ItemStack stack) {
      return isActive(stack) && !GluttonyHandler.isGluttony(stack);
   }

   private static boolean isFood(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.isEdible();
   }

   private static void handleFeed(PlayerInteractEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         if (!player.level().isClientSide()) {
            ItemStack main = player.getMainHandItem();
            ItemStack off = player.getOffhandItem();
            ItemStack blade;
            ItemStack food;
            InteractionHand foodHand;
            if (isFeedable(main) && isFood(off)) {
               blade = main;
               food = off;
               foodHand = InteractionHand.OFF_HAND;
            } else {
               if (!isFeedable(off) || !isFood(main)) {
                  return;
               }

               blade = off;
               food = main;
               foodHand = InteractionHand.MAIN_HAND;
            }

            long now = player.level().getGameTime();
            CompoundTag pd = player.getPersistentData();
            if (pd.getLong("cti_emo_fedtick") == now) {
               event.setCanceled(true);
            } else {
               pd.putLong("cti_emo_fedtick", now);
               FoodProperties fp = food.isEdible() ? food.getItem().getFoodProperties() : null;
               boolean advanced = fp != null && (fp.getNutrition() >= 6 || !fp.getEffects().isEmpty());
               EmotionDynamics.grantEvent(player, blade, advanced ? "loyalty_feed_advanced" : "loyalty_feed", 1);
               EmotionDynamics.grantEvent(player, blade, "love_gift", 1);
               event.setCanceled(true);
               ItemStack name = food.copy();
               if (!player.getAbilities().instabuild) {
                  ItemStack left = food.copy();
                  left.shrink(1);
                  player.setItemInHand(foodHand, left);
               }

               Msg.action(player, "message.contract_spirit.emo_fed", name.getHoverName());
            }
         }
      }
   }
}
