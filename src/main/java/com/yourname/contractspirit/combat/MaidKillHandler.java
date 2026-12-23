package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.ModConfigs;
import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.maid.FavorabilityHandler;
import com.yourname.contractspirit.maid.MaidEntityManager;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class MaidKillHandler {
   private MaidKillHandler() {
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide) {
         Entity killer = event.getSource().getEntity();
         if (killer instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)killer;
            ItemStack weapon = player.getMainHandItem();
            if (!weapon.isEmpty() && ItemCompat.isContractBlade(weapon)) {
               IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(weapon).resolve().orElse(null);
               if (cw != null && SpiritPresence.hasMaidInside(cw) && cw.getSpiritLevel() >= 2) {
                  cw.addKill();
                  int add = (Integer)ModConfigs.RESONANCE_PER_KILL.get();
                  if (cw.isRealMaidOut()) {
                     Entity maid = MaidEntityManager.getDeployedMaid(player, cw);
                     if (maid != null) {
                        add = (int)Math.round((double)add * FavorabilityHandler.resonanceMultiplier(maid));
                     }
                  }

                  add += (cw.getSpiritLevel() >= 1 ? 1 : 0) + (SpiritBlessingHandler.hasBoundMaid(cw) ? 1 : 0);
                  if (cw.isEternalBond()) {
                     add += 2;
                  }

                  if (add > 0) {
                     cw.setContractResonance(cw.getContractResonance() + add);
                  }

                  Msg.sync(player);
               }
            }
         }
      }
   }
}
