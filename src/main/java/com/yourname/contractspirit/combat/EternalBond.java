package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.util.Msg;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class EternalBond {
   public static final String K_BOND_PLAYER = "cti_eternal_bond";
   public static final String K_BOND_BLADE = "cti_bond_weapon";
   public static final float OUTGOING = 1.35F;
   public static final float INCOMING = 0.7F;
   public static final float HEAL_BONUS = 2.0F;
   public static final int RESONANCE_BONUS = 2;
   public static final int LIBERATION_COST_REDUCE = 10;
   public static final int LIBERATION_TICKS_BONUS = 60;
   public static final double LIBERATION_DAMAGE_BONUS = (double)0.25F;

   private EternalBond() {
   }

   public static boolean bonded(Player player) {
      return player != null && player.getPersistentData().getBoolean("cti_eternal_bond");
   }

   public static boolean isBonded(IContractWeapon cw) {
      return cw != null && cw.isEternalBond();
   }

   public static boolean isForeignBlade(ServerPlayer player, IContractWeapon cw) {
      return player != null && bonded(player) && (cw == null || !cw.isEternalBond());
   }

   public static boolean blockIfForeign(ServerPlayer player, IContractWeapon cw, String msgKey) {
      if (!isForeignBlade(player, cw)) {
         return false;
      } else {
         Msg.important(player, "message.contract_spirit." + msgKey);
         return true;
      }
   }

   public static void markBond(ServerPlayer player, IContractWeapon cw) {
      CompoundTag pd = player.getPersistentData();
      pd.putBoolean("cti_eternal_bond", true);
      pd.putString("cti_bond_weapon", cw.ensureWeaponId());
      cw.setEternalBond(true);
   }
}
