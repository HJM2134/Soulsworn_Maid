package com.yourname.contractspirit.capability;

import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

public interface IContractWeapon {
   UUID getBoundMaidUuid();

   void setBoundMaidUuid(UUID var1);

   int getContractResonance();

   void setContractResonance(int var1);

   SummonMode getSummonMode();

   void setSummonMode(SummonMode var1);

   boolean isRealMaidOut();

   void setRealMaidOut(boolean var1);

   boolean hasInjectedSpirit();

   int getSpiritLevel();

   void setSpiritLevel(int var1);

   boolean isEternalBond();

   void setEternalBond(boolean var1);

   int getTrialMask();

   void setTrialMask(int var1);

   int getSummonCooldown();

   void setSummonCooldown(int var1);

   int getGuardianCooldown();

   void setGuardianCooldown(int var1);

   CompoundTag getStoredMaidData();

   void setStoredMaidData(CompoundTag var1);

   String getBoundMaidName();

   void setBoundMaidName(String var1);

   UUID getDeployedMaidUuid();

   void setDeployedMaidUuid(UUID var1);

   String getWeaponId();

   String ensureWeaponId();

   int getKillCount();

   void addKill();

   int getInscriptionLevel();

   void setInscriptionLevel(int var1);

   int getLiberationTicks();

   void setLiberationTicks(int var1);

   int getLiberationCooldown();

   void setLiberationCooldown(int var1);

   int getForm();

   void setForm(int var1);

   int getFormStage();

   void setFormStage(int var1);

   List<String> getFormerForms();

   void addFormerForm(String var1);

   List<String> getSpiritImprints();

   void addSpiritImprint(String var1);

   boolean isFormPassiveSuppressed();

   void setFormPassiveSuppressed(boolean var1);

   int getExpBattle();

   int getExpGuard();

   int getExpSoul();

   void addExpBattle(int var1);

   void addExpGuard(int var1);

   void addExpSoul(int var1);

   boolean isUnionActive();

   void setUnionActive(boolean var1);

   int getUnionTime();

   void setUnionTime(int var1);

   int getUnionCooldown();

   void setUnionCooldown(int var1);
}
