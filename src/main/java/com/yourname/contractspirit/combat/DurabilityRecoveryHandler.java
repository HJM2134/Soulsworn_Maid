package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.combat.arts.ArtDurability;
import com.yourname.contractspirit.combat.arts.ArtState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class DurabilityRecoveryHandler {
   private static final String CD_KEY = "cti_durability_cd";
   private static final int PERIOD_TICKS = 1200;

   private DurabilityRecoveryHandler() {
   }

   @SubscribeEvent
   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player var2 = event.player;
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (!player.level().isClientSide()) {
               long now = player.level().getGameTime();
               CompoundTag pd = player.getPersistentData();
               if (now - pd.getLong("cti_durability_cd") >= 1200L) {
                  pd.putLong("cti_durability_cd", now);
                  boolean combat = inCombat(player);
                  Inventory inv = player.getInventory();

                  for(int i = 0; i < inv.items.size(); ++i) {
                     recover(player, (ItemStack)inv.items.get(i), combat);
                  }

                  recover(player, player.getOffhandItem(), combat);
               }
            }
         }
      }
   }

   private static boolean inCombat(ServerPlayer player) {
      if (player.hurtTime > 0) {
         return true;
      } else {
         return !player.level().getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate((double)8.0F), (e) -> true).isEmpty();
      }
   }

   private static void recover(ServerPlayer player, ItemStack stack, boolean combat) {
      if (stack != null && !stack.isEmpty() && stack.isDamageableItem()) {
         String form = ExtremeBladeHandler.formOf(stack);
         if (!form.isEmpty()) {
            IContractWeapon cw = ArtState.weapon(stack);
            if (cw != null && ArtState.artsAllowed(form, cw)) {
               int before = stack.getDamageValue();
               int delta = ArtDurability.maintain(player, stack, form, combat);
               if (delta != 0) {
                  int after = stack.getDamageValue();
                  if (after != before) {
                     if (after < before) {
                        Level var9 = player.level();
                        if (var9 instanceof ServerLevel) {
                           ServerLevel level = (ServerLevel)var9;
                           if (player.getRandom().nextInt(4) == 0) {
                              level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + (double)1.0F, player.getZ(), 2, 0.3, 0.3, 0.3, 0.01);
                           }
                        }
                     }

                  }
               }
            }
         }
      }
   }
}
