package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.ModConfigs;
import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Advancements;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class LiberationHandler {
   private LiberationHandler() {
   }

   public static void activate(ServerPlayer player) {
      ItemStack stack = player.getMainHandItem();
      if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         if (cw != null) {
            if (!SpiritPresence.hasMaidInside(cw)) {
               Msg.important(player, "message.contract_spirit.liberation_no_spirit");
            } else if (cw.getSpiritLevel() < 2) {
               Msg.important(player, "message.contract_spirit.liberation_need_awakened");
            } else if (cw.getLiberationTicks() > 0) {
               Msg.action(player, "message.contract_spirit.liberation_already");
            } else if (cw.getLiberationCooldown() > 0) {
               Msg.important(player, "message.contract_spirit.liberation_cooldown", (cw.getLiberationCooldown() + 19) / 20);
            } else {
               boolean maidBond = SpiritBlessingHandler.hasBoundMaid(cw);
               int cost = (Integer)ModConfigs.LIBERATION_RESONANCE_COST.get() - (maidBond ? 5 : 0);
               if (cost < 5) {
                  cost = 5;
               }

               cost = Math.max(1, cost - SpiritForm.soulResonanceDiscount(stack, cw));
               cost = Math.max(1, cost - SpiritBlades.liberationCostReduction(stack));
               if (cw.isEternalBond()) {
                  cost = Math.max(1, cost - 10);
               }

               if (EmotionEnchantHandler.lvl(stack, "loyalty") >= 5) {
                  cost = Math.max(1, cost - 5);
               }

               if (cw.getContractResonance() < cost) {
                  Msg.important(player, "message.contract_spirit.liberation_need_resonance", cost, cw.getContractResonance());
               } else {
                  int ticks = (Integer)ModConfigs.LIBERATION_TICKS.get() + cw.getInscriptionLevel() * 40 + (maidBond ? 40 : 0);
                  if (cw.getSpiritLevel() >= 4) {
                     ticks += 60;
                  }

                  if (cw.getSpiritLevel() >= 5) {
                     ticks += 60;
                  }

                  ticks += SpiritBlades.liberationTicksBonus(stack);
                  if (cw.isEternalBond()) {
                     ticks += 60;
                  }

                  if (EmotionEnchantHandler.lvl(stack, "love") >= 5 || EmotionEnchantHandler.lvl(stack, "loyalty") >= 5) {
                     ticks += 40;
                  }

                  cw.setContractResonance(cw.getContractResonance() - cost);
                  cw.setLiberationTicks(ticks);
                  cw.setLiberationCooldown((Integer)ModConfigs.LIBERATION_COOLDOWN_TICKS.get());
                  ArtSystem.recordActivation(stack, "sa", cost, 5);
                  StoryDirector.artFlourish(player, stack, "sa");
                  player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, cw.getSpiritLevel() >= 5 ? 1 : 0, true, false, true));
                  player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 0, true, false, true));
                  player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 0, true, false, true));
                  Level var9 = player.level();
                  if (var9 instanceof ServerLevel) {
                     ServerLevel level = (ServerLevel)var9;
                     Vec3 look = player.getLookAngle();
                     Vec3 side = new Vec3(-look.z, (double)0.0F, look.x);
                     if (side.lengthSqr() < 1.0E-4) {
                        side = new Vec3((double)1.0F, (double)0.0F, (double)0.0F);
                     }

                     side = side.normalize();
                     Vec3 front = player.position().add(look.scale(1.2));
                     ShadowMaidService.spawnAt(level, player, cw, (LivingEntity)null, front.add(side.scale(1.1)));
                     ShadowMaidService.spawnAt(level, player, cw, (LivingEntity)null, front.add(side.scale(-1.1)));
                     level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + (double)1.0F, player.getZ(), 36, 0.7, 0.9, 0.7, (double)1.0F);
                  }

                  player.level().playSound((Player)null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.75F, 1.45F);
                  SpiritSound.liberationStart(player);
                  Msg.important(player, "message.contract_spirit.liberation_start", ticks / 20);
                  Msg.sync(player);
                  Advancements.award(player, "liberation");
               }
            }
         }
      } else {
         Msg.important(player, "message.contract_spirit.liberation_need_blade");
      }
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         if (event.getEntity() != event.getSource().getEntity()) {
            Entity var2 = event.getSource().getEntity();
            if (var2 instanceof ServerPlayer) {
               ServerPlayer player = (ServerPlayer)var2;
               if (event.getSource().getDirectEntity() == player) {
                  ItemStack stack = player.getMainHandItem();
                  if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
                     IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
                     if (cw != null && cw.getLiberationTicks() > 0) {
                        double bonus = (Double)ModConfigs.LIBERATION_DAMAGE_BONUS.get() + (double)cw.getInscriptionLevel() * 0.04;
                        if (cw.getSpiritLevel() >= 4) {
                           bonus += 0.1;
                        }

                        if (cw.getSpiritLevel() >= 5) {
                           bonus += 0.45;
                        }

                        bonus += SpiritBlades.liberationBonus(stack);
                        if (cw.isEternalBond()) {
                           bonus += (double)0.25F;
                        }

                        float extra = (float)((double)event.getAmount() * Math.max((double)0.0F, bonus));
                        if (extra > 0.0F) {
                           event.setAmount(event.getAmount() + extra);
                           player.heal(extra * 0.5F);
                        }

                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END && !event.player.level().isClientSide) {
         Player var2 = event.player;
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            tickStack(player, player.getMainHandItem());
            tickStack(player, player.getOffhandItem());

            for(ItemStack stack : player.getInventory().items) {
               if (stack != player.getMainHandItem() && stack != player.getOffhandItem()) {
                  tickStack(player, stack);
               }
            }

         }
      }
   }

   private static void tickStack(ServerPlayer player, ItemStack stack) {
      if (stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         if (cw != null) {
            if (cw.getLiberationTicks() > 0) {
               int left = cw.getLiberationTicks() - 1;
               cw.setLiberationTicks(left);
               if (left == 0 && stack == player.getMainHandItem()) {
                  Msg.important(player, "message.contract_spirit.liberation_end");
                  SpiritSound.liberationEnd(player);
               }
            }

            if (cw.getLiberationCooldown() > 0) {
               cw.setLiberationCooldown(cw.getLiberationCooldown() - 1);
            }

         }
      }
   }
}
