package com.yourname.contractspirit.combat.commands;

import com.yourname.contractspirit.block.ModBlocks;
import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Msg;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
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
public final class BladeCommandHandler {
   private BladeCommandHandler() {
   }

   private static boolean isBlade(ItemStack stack) {
      return stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack);
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof ServerPlayer sp) {
         if (!sp.level().isClientSide) {
            long now = sp.level().getGameTime();
            if (BondNamingRitual.isInRitual(sp)) {
               BondNamingRitual.interrupt(sp, sp.getMainHandItem(), now);
            }

         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player var2 = event.player;
         if (var2 instanceof ServerPlayer) {
            ServerPlayer sp = (ServerPlayer)var2;
            if (sp.isAlive() && !sp.isSpectator()) {
               long now = sp.level().getGameTime();
               BondNamingRitual.tickRitual(sp);
               ItemStack held = sp.getMainHandItem();
               if (isBlade(held)) {
                  IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(held).resolve().orElse(null);
                  if (cw != null) {
                     BondNamingRitual.tickBond(sp, held, cw, now);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onLivingHurt(LivingHurtEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof ServerPlayer sp) {
         if (!sp.level().isClientSide) {
            long now = sp.level().getGameTime();
            if (BondNamingRitual.isInRitual(sp)) {
               BondNamingRitual.interrupt(sp, sp.getMainHandItem(), now);
            }

            if (!event.isCanceled() && !(event.getAmount() <= 0.0F)) {
               ItemStack held = sp.getMainHandItem();
               if (isBlade(held)) {
                  IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(held).resolve().orElse(null);
                  if (cw != null) {
                     float amount = event.getAmount() * BondNamingRitual.incomingMult(held);
                     if (BondNamingRitual.isBondBlade(held) && BondNamingRitual.shareReady(held, now)) {
                        float share = BondNamingRitual.shareAmount(cw);
                        float actual = Math.min(share, Math.max(0.0F, amount - 0.5F));
                        if (actual > 0.0F) {
                           amount -= actual;
                           BondNamingRitual.markShare(held, now);
                           Vec3 p = sp.position().add((double)0.0F, 1.2, (double)0.0F);
                           sp.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.x, p.y, p.z, 10, 0.4, 0.4, 0.4, 0.05);
                           sp.serverLevel().playSound((Player)null, sp.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.7F, 1.2F);
                           Msg.action(sp, "message.contract_spirit.bond_guard", String.format(Locale.ROOT, "%.1f", actual));
                        }
                     }

                     event.setAmount(Math.max(0.0F, amount));
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onOutgoingHurt(LivingHurtEvent event) {
      if (!event.isCanceled() && !event.getEntity().level().isClientSide) {
         Entity src = event.getSource().getEntity();
         if (src instanceof ServerPlayer) {
            ServerPlayer sp = (ServerPlayer)src;
            if (event.getSource().getDirectEntity() == sp) {
               ItemStack held = sp.getMainHandItem();
               if (isBlade(held) && BondNamingRitual.isBondBlade(held)) {
                  float m = BondNamingRitual.outgoingMult(held);
                  if (m != 1.0F) {
                     event.setAmount(event.getAmount() * m);
                  }

                  return;
               }

               return;
            }
         }

      }
   }

   @SubscribeEvent
   public static void onTooltip(ItemTooltipEvent event) {
      ItemStack stack = event.getItemStack();
      if (stack != null && !stack.isEmpty()) {
         BondNamingRitual.appendHoverText(stack, event.getToolTip());
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer sp) {
         BondNamingRitual.onLogout(sp);
      }

   }
}
