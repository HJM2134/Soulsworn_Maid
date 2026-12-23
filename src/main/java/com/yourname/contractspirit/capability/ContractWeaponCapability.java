package com.yourname.contractspirit.capability;

import com.yourname.contractspirit.combat.SpiritForm;
import com.yourname.contractspirit.enchantment.ModEnchantments;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public class ContractWeaponCapability implements IContractWeapon {
   public static final String ROOT = "ContractTetra";
   private final ItemStack stack;
   public static final int MAX_RESONANCE = 100;

   public ContractWeaponCapability(ItemStack stack) {
      this.stack = stack;
   }

   private CompoundTag read() {
      CompoundTag root = this.stack.getTag();
      return root != null && root.contains("ContractTetra", 10) ? root.getCompound("ContractTetra") : new CompoundTag();
   }

   private CompoundTag write() {
      CompoundTag root = this.stack.getOrCreateTag();
      if (!root.contains("ContractTetra", 10)) {
         root.put("ContractTetra", new CompoundTag());
      }

      return root.getCompound("ContractTetra");
   }

   private UUID uuidOf(String key) {
      CompoundTag d = this.read();
      if (!d.contains(key)) {
         return null;
      } else {
         try {
            return UUID.fromString(d.getString(key));
         } catch (Exception var4) {
            return null;
         }
      }
   }

   private void setUuid(String key, UUID uuid) {
      if (uuid == null) {
         this.write().remove(key);
      } else {
         this.write().putString(key, uuid.toString());
      }

   }

   public UUID getBoundMaidUuid() {
      return this.uuidOf("bound_maid");
   }

   public void setBoundMaidUuid(UUID uuid) {
      this.setUuid("bound_maid", uuid);
   }

   public int getContractResonance() {
      return Math.max(0, Math.min(100, this.read().getInt("resonance")));
   }

   public void setContractResonance(int val) {
      this.write().putInt("resonance", Math.max(0, Math.min(100, val)));
   }

   public SummonMode getSummonMode() {
      return !this.hasInjectedSpirit() ? SummonMode.OFF : SummonMode.fromName(this.read().getString("summon_mode"));
   }

   public void setSummonMode(SummonMode mode) {
      SummonMode target = mode != null && this.hasInjectedSpirit() ? mode : SummonMode.OFF;
      this.write().putString("summon_mode", target.name());
   }

   public boolean isRealMaidOut() {
      return this.read().getBoolean("real_maid_out");
   }

   public void setRealMaidOut(boolean b) {
      this.write().putBoolean("real_maid_out", b);
   }

   public boolean hasInjectedSpirit() {
      return this.getSpiritLevel() > 0;
   }

   public int getSpiritLevel() {
      return Math.max(0, Math.min(5, this.read().getInt("spirit")));
   }

   public void setSpiritLevel(int level) {
      int clamped = Math.max(0, Math.min(5, level));
      this.write().putInt("spirit", clamped);
   }

   public int getTrialMask() {
      return this.read().getInt("trials") & 63;
   }

   public void setTrialMask(int mask) {
      this.write().putInt("trials", mask & 63);
   }

   public boolean isEternalBond() {
      return this.read().getBoolean("eternal_bond");
   }

   public void setEternalBond(boolean bond) {
      this.write().putBoolean("eternal_bond", bond);
   }

   public int getSummonCooldown() {
      return this.read().getInt("summon_cooldown");
   }

   public void setSummonCooldown(int tick) {
      this.write().putInt("summon_cooldown", Math.max(0, tick));
   }

   public int getGuardianCooldown() {
      return this.read().getInt("guardian_cooldown");
   }

   public void setGuardianCooldown(int tick) {
      this.write().putInt("guardian_cooldown", Math.max(0, tick));
   }

   public CompoundTag getStoredMaidData() {
      CompoundTag d = this.read();
      return !d.contains("stored_maid", 10) ? new CompoundTag() : d.getCompound("stored_maid").copy();
   }

   public void setStoredMaidData(CompoundTag tag) {
      if (tag != null && !tag.isEmpty()) {
         this.write().put("stored_maid", tag.copy());
      } else {
         this.write().remove("stored_maid");
      }

   }

   public String getBoundMaidName() {
      return this.read().getString("bound_maid_name");
   }

   public void setBoundMaidName(String name) {
      if (name != null && !name.isEmpty()) {
         this.write().putString("bound_maid_name", name);
      } else {
         this.write().remove("bound_maid_name");
      }

   }

   public UUID getDeployedMaidUuid() {
      return this.uuidOf("deployed_maid");
   }

   public void setDeployedMaidUuid(UUID uuid) {
      this.setUuid("deployed_maid", uuid);
   }

   public String getWeaponId() {
      return this.read().getString("weapon_id");
   }

   public String ensureWeaponId() {
      String id = this.getWeaponId();
      if (id == null || id.isEmpty()) {
         id = UUID.randomUUID().toString();
         this.write().putString("weapon_id", id);
      }

      return id;
   }

   public int getKillCount() {
      return this.read().getInt("kills");
   }

   public void addKill() {
      this.write().putInt("kills", this.getKillCount() + 1);
   }

   public int getInscriptionLevel() {
      return Math.max(0, Math.min(5, this.read().getInt("inscription")));
   }

   public void setInscriptionLevel(int level) {
      this.write().putInt("inscription", Math.max(0, Math.min(5, level)));
   }

   public int getLiberationTicks() {
      return Math.max(0, this.read().getInt("liberation_ticks"));
   }

   public void setLiberationTicks(int ticks) {
      this.write().putInt("liberation_ticks", Math.max(0, ticks));
   }

   public int getLiberationCooldown() {
      return Math.max(0, this.read().getInt("liberation_cd"));
   }

   public void setLiberationCooldown(int ticks) {
      this.write().putInt("liberation_cd", Math.max(0, ticks));
   }

   public int getForm() {
      CompoundTag d = this.read();
      return d.contains("form", 8) ? SpiritForm.fromKey(d.getString("form")) : Math.max(0, Math.min(3, d.getInt("form")));
   }

   public void setForm(int form) {
      int f = Math.max(0, Math.min(3, form));
      if (f <= 0) {
         this.write().remove("form");
      } else {
         this.write().putString("form", SpiritForm.nbtKey(f));
      }

   }

   public int getFormStage() {
      return Math.max(0, Math.min(5, this.read().getInt("form_stage")));
   }

   public void setFormStage(int stage) {
      this.write().putInt("form_stage", Math.max(1, Math.min(5, stage)));
   }

   public List<String> getFormerForms() {
      return stringList(this.read(), "former_forms");
   }

   public void addFormerForm(String key) {
      addUniqueString(this.read(), this.write(), "former_forms", key);
   }

   public List<String> getSpiritImprints() {
      return stringList(this.read(), "spirit_imprints");
   }

   public void addSpiritImprint(String imprint) {
      addUniqueString(this.read(), this.write(), "spirit_imprints", imprint);
   }

   public boolean isFormPassiveSuppressed() {
      return this.read().getInt("form_passive_off") != 0;
   }

   public void setFormPassiveSuppressed(boolean suppressed) {
      if (suppressed) {
         this.write().putInt("form_passive_off", 1);
      } else {
         this.write().remove("form_passive_off");
      }

   }

   private static List<String> stringList(CompoundTag d, String key) {
      ListTag list = d.getList(key, 8);
      List<String> out = new ArrayList();

      for(int i = 0; i < list.size(); ++i) {
         String s = list.getString(i);
         if (!s.isEmpty() && !out.contains(s)) {
            out.add(s);
         }
      }

      return out;
   }

   private static void addUniqueString(CompoundTag d, CompoundTag w, String key, String value) {
      if (value != null && !value.isEmpty()) {
         ListTag old = d.getList(key, 8);

         for(int i = 0; i < old.size(); ++i) {
            if (value.equals(old.getString(i))) {
               return;
            }
         }

         ListTag list = new ListTag();

         for(int i = 0; i < old.size(); ++i) {
            list.add(StringTag.valueOf(old.getString(i)));
         }

         list.add(StringTag.valueOf(value));
         w.put(key, list);
      }
   }

   public int getExpBattle() {
      return Math.max(0, this.read().getInt("exp_battle"));
   }

   public int getExpGuard() {
      return Math.max(0, this.read().getInt("exp_guard"));
   }

   public int getExpSoul() {
      return Math.max(0, this.read().getInt("exp_soul"));
   }

   public void addExpBattle(int delta) {
      if (delta > 0) {
         this.write().putInt("exp_battle", Math.min(100000, this.getExpBattle() + delta));
      }

   }

   public void addExpGuard(int delta) {
      if (delta > 0) {
         this.write().putInt("exp_guard", Math.min(100000, this.getExpGuard() + delta));
      }

   }

   public void addExpSoul(int delta) {
      if (delta > 0) {
         this.write().putInt("exp_soul", Math.min(100000, this.getExpSoul() + delta));
      }

   }

   public boolean isUnionActive() {
      return this.read().getBoolean("union_active");
   }

   public void setUnionActive(boolean active) {
      if (active) {
         this.write().putBoolean("union_active", true);
      } else {
         this.write().remove("union_active");
      }

   }

   public int getUnionTime() {
      return Math.max(0, this.read().getInt("union_time"));
   }

   public void setUnionTime(int ticks) {
      int t = Math.max(0, ticks);
      if (t == 0) {
         this.write().remove("union_time");
      } else {
         this.write().putInt("union_time", t);
      }

   }

   public int getUnionCooldown() {
      return Math.max(0, this.read().getInt("union_cooldown"));
   }

   public void setUnionCooldown(int ticks) {
      int t = Math.max(0, ticks);
      if (t == 0) {
         this.write().remove("union_cooldown");
      } else {
         this.write().putInt("union_cooldown", t);
      }

   }
}
