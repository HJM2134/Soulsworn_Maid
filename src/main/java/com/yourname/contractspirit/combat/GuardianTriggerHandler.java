package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.ModConfigs;
import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.SummonMode;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Advancements;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class GuardianTriggerHandler {
   private GuardianTriggerHandler() {
   }

   @SubscribeEvent
   public static void onLivingDamage(LivingDamageEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         if (!player.level().isClientSide && !player.isDeadOrDying() && !player.isCreative()) {
            if (!(event.getAmount() < player.getHealth())) {
               ItemStack stack = player.getMainHandItem();
               if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
                  ContractWeaponProvider.get(stack).ifPresent((cw) -> {
                     if (SpiritPresence.hasMaidInside(cw) && cw.getSpiritLevel() >= 2) {
                        if (!cw.isRealMaidOut()) {
                           if (cw.getGuardianCooldown() <= 0) {
                              if (cw.getSummonMode() != SummonMode.REAL_MAID) {
                                 boolean paid = false;
                                 int cost = (Integer)ModConfigs.GUARDIAN_RESONANCE_COST.get();
                                 if (EmotionEnchantHandler.lvl(stack, "love") >= 3) {
                                    cost = Math.max(5, cost - 10);
                                 }

                                 if (UnionHandler.isActive(cw)) {
                                    cost = 0;
                                    paid = true;
                                 } else if (cw.getContractResonance() >= cost) {
                                    cw.setContractResonance(cw.getContractResonance() - cost);
                                    paid = true;
                                 } else if (consumeCrystal(player)) {
                                    paid = true;
                                 }

                                 if (paid) {
                                    event.setCanceled(true);
                                    player.setHealth(1.0F);
                                    float shield = ((Double)ModConfigs.GUARDIAN_SHIELD_AMOUNT.get()).floatValue();
                                    if (shield > 0.0F) {
                                       player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), shield));
                                    }

                                    Level patt2853$temp = player.level();
                                    if (patt2853$temp instanceof ServerLevel) {
                                       ServerLevel sl = (ServerLevel)patt2853$temp;
                                       ShadowMaidService.spawnAt(sl, player, cw, (LivingEntity)null, player.position().add(player.getLookAngle().scale(1.2)));
                                    }

                                    cw.setGuardianCooldown(Math.max(200, (Integer)ModConfigs.GUARDIAN_COOLDOWN_TICKS.get() - (EmotionEnchantHandler.lvl(stack, "loyalty") >= 2 ? 300 : 0)));
                                    ArtSystem.recordActivation(stack, "se", cost, 3);
                                    StoryDirector.artFlourish(player, stack, "se");
                                    StoryDirector.play(player, stack, "guard");
                                    SpiritSound.guardian(player);
                                    Msg.important(player, "message.contract_spirit.guardian_triggered");
                                    Advancements.award(player, "guardian");
                                    Msg.sync(player);
                                 }
                              }
                           }
                        }
                     }
                  });
               }
            }
         }
      }
   }

   private static boolean consumeCrystal(ServerPlayer player) {
      Item crystal = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("slashblade", "proudsoul_crystal"));
      if (crystal != null && crystal != Items.AIR) {
         int need = (Integer)ModConfigs.GUARDIAN_CRYSTAL_FALLBACK_COST.get();
         if (need <= 0) {
            return true;
         } else {
            for(ItemStack s : player.getInventory().items) {
               if (s.is(crystal) && s.getCount() >= need) {
                  s.shrink(need);
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }
}
