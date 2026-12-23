package com.yourname.contractspirit.entity;

import com.yourname.contractspirit.combat.boss.HatredBladeData;
import com.yourname.contractspirit.combat.boss.HatredBossAI;
import com.yourname.contractspirit.combat.boss.HatredBossManager;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class HatredBossEntity extends Monster {
   public static final String TAG = "cti_hatred_boss";
   public static final int SHATTER_TICKS = 70;
   public static final float ENRAGE_RATIO = 0.35F;
   public static final float PHASE2_RATIO = 0.7F;
   private static final EntityDataAccessor<Integer> DATA_PHASE;
   private static final EntityDataAccessor<Boolean> DATA_VEILED;
   private static final EntityDataAccessor<Boolean> DATA_CHARGING;
   private static final EntityDataAccessor<Boolean> DATA_DYING;
   private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER;
   private final HatredBossAI brain = new HatredBossAI();
   private UUID ownerUuid;
   private CompoundTag bladeTag = new CompoundTag();
   private int invulnerableTicks;
   private int dyingTicks;
   private DamageSource deathSource;
   private boolean defeatHandled;

   public HatredBossEntity(EntityType<? extends HatredBossEntity> type, Level level) {
      super(type, level);
      this.setPersistenceRequired();
      this.xpReward = 0;
      this.setCustomName(Component.translatable("entity.contract_spirit.hatred_boss"));
      this.setCustomNameVisible(true);
      this.addTag("cti_hatred_boss");
   }

   public static AttributeSupplier.Builder createAttributes() {
      return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, (double)500.0F).add(Attributes.FOLLOW_RANGE, (double)48.0F).add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.ATTACK_DAMAGE, (double)10.0F).add(Attributes.KNOCKBACK_RESISTANCE, (double)1.0F).add(Attributes.ARMOR, (double)0.0F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(DATA_PHASE, 1);
      this.entityData.define(DATA_VEILED, false);
      this.entityData.define(DATA_CHARGING, false);
      this.entityData.define(DATA_DYING, false);
      this.entityData.define(DATA_OWNER, Optional.empty());
   }

   public void init(ServerPlayer owner, CompoundTag bladeTagIn) {
      this.ownerUuid = owner.getUUID();
      this.entityData.set(DATA_OWNER, Optional.of(owner.getUUID()));
      this.bladeTag = bladeTagIn == null ? new CompoundTag() : bladeTagIn.copy();
      this.entityData.set(DATA_PHASE, 1);
      this.setHealth(this.getMaxHealth());
      this.brain.reset(this);
   }

   public int getPhase() {
      return (Integer)this.entityData.get(DATA_PHASE);
   }

   public void setPhase(int phase) {
      this.entityData.set(DATA_PHASE, Math.max(1, Math.min(3, phase)));
   }

   public boolean isVeiled() {
      return (Boolean)this.entityData.get(DATA_VEILED);
   }

   public void setVeiled(boolean veiled) {
      this.entityData.set(DATA_VEILED, veiled);
   }

   public boolean isCharging() {
      return (Boolean)this.entityData.get(DATA_CHARGING);
   }

   public void setCharging(boolean charging) {
      this.entityData.set(DATA_CHARGING, charging);
   }

   public boolean isShattering() {
      if (this.level().isClientSide()) {
         return (Boolean)this.entityData.get(DATA_DYING);
      } else {
         return this.dyingTicks > 0;
      }
   }

   public float getShatterProgress() {
      if (this.level().isClientSide()) {
         return (Boolean)this.entityData.get(DATA_DYING) ? 1.0F : 0.0F;
      } else {
         return Math.max(0.0F, Math.min(1.0F, 1.0F - (float)this.dyingTicks / 70.0F));
      }
   }

   public UUID getOwnerUuid() {
      if (this.ownerUuid == null) {
         this.ownerUuid = (UUID)((Optional)this.entityData.get(DATA_OWNER)).orElse(null);
      }

      return this.ownerUuid;
   }

   public HatredBossAI getHatredBrain() {
      return this.brain;
   }

   public CompoundTag getBladeTag() {
      return this.bladeTag;
   }

   public int getInvulnerableTicks() {
      return this.invulnerableTicks;
   }

   public void setInvulnerableTicks(int ticks) {
      this.invulnerableTicks = Math.max(0, ticks);
   }

   public boolean hasWard() {
      return this.invulnerableTicks > 0 || this.isShattering();
   }

   public void recordPhase(int phase) {
      if (this.bladeTag == null) {
         this.bladeTag = new CompoundTag();
      }

      HatredBladeData.markPhase(this.bladeTag, phase);
   }

   public boolean isDefeatHandled() {
      return this.defeatHandled;
   }

   public boolean isDefeated() {
      return this.defeatHandled || this.isShattering();
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide()) {
         if (this.dyingTicks > 0) {
            --this.dyingTicks;
            Level var2 = this.level();
            if (var2 instanceof ServerLevel) {
               ServerLevel level = (ServerLevel)var2;
               Vec3 c = this.position().add((double)0.0F, 1.2, (double)0.0F);
               level.sendParticles(ParticleTypes.SOUL, c.x, c.y, c.z, 3, (double)0.5F, 0.9, (double)0.5F, 0.03);
               level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 2, (double)0.5F, (double)1.0F, (double)0.5F, 0.02);
               level.sendParticles(ParticleTypes.SOUL, c.x, c.y, c.z, 2, 0.6, (double)1.0F, 0.6, 0.02);
               if (this.tickCount % 10 == 0) {
                  level.sendParticles(HatredBossAI.DARK_DUST, c.x, c.y, c.z, 10, 0.7, (double)1.0F, 0.7, 0.1);
               }
            }

            if (this.dyingTicks <= 0) {
               this.finishShatter();
            }
         }

      }
   }

   protected void customServerAiStep() {
      if (!this.isShattering() && !this.defeatHandled) {
         this.brain.tick(this);
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.defeatHandled && !this.isShattering()) {
         if (source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return false;
         } else {
            return this.invulnerableTicks > 0 ? false : super.hurt(source, amount);
         }
      } else {
         return false;
      }
   }

   public void die(DamageSource source) {
      if (this.level().isClientSide()) {
         super.die(source);
      } else if (!this.defeatHandled && this.dyingTicks <= 0) {
         this.deathSource = source;
         this.setHealth(1.0F);
         this.dyingTicks = 70;
         this.entityData.set(DATA_DYING, true);
         this.getHatredBrain().onDeathStart(this);
         Level var3 = this.level();
         if (var3 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var3;
            Vec3 c = this.position().add((double)0.0F, 1.2, (double)0.0F);
            level.sendParticles(ParticleTypes.SOUL, c.x, c.y, c.z, 50, 0.8, (double)1.0F, 0.8, 0.08);
            level.sendParticles(HatredBossAI.DARK_DUST, c.x, c.y, c.z, 60, (double)1.0F, 1.2, (double)1.0F, 0.2);
            level.sendParticles(ParticleTypes.SOUL, c.x, c.y, c.z, 30, 0.7, (double)1.0F, 0.7, 0.05);
            level.playSound((Player)null, this.getX(), this.getY() + (double)1.0F, this.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 1.0F, 0.6F);
            level.playSound((Player)null, this.getX(), this.getY() + (double)1.0F, this.getZ(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.HOSTILE, 0.5F, 0.5F);
         }

      }
   }

   private void finishShatter() {
      if (!this.defeatHandled) {
         this.defeatHandled = true;
         DamageSource src = this.deathSource != null ? this.deathSource : this.damageSources().generic();
         super.die(src);
         if (this.level() instanceof ServerLevel) {
            HatredBossManager.onBossDefeated(this, src);
         }

      }
   }

   protected void dropAllDeathLoot(DamageSource source) {
   }

   public int getExperienceReward() {
      return 0;
   }

   public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
      return false;
   }

   public MobType getMobType() {
      return MobType.UNDEAD;
   }

   public boolean removeWhenFarAway(double distance) {
      return false;
   }

   public void checkDespawn() {
   }

   public boolean requiresCustomPersistence() {
      return true;
   }

   public boolean shouldDespawnInPeaceful() {
      return false;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   protected SoundEvent getAmbientSound() {
      return null;
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return SoundEvents.GLASS_BREAK;
   }

   protected SoundEvent getDeathSound() {
      return SoundEvents.WITHER_DEATH;
   }

   protected float getSoundVolume() {
      return 0.45F;
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putInt("HatePhase", this.getPhase());
      UUID o = this.getOwnerUuid();
      if (o != null) {
         tag.putUUID("HateOwner", o);
      }

      tag.put("HateBlade", this.bladeTag == null ? new CompoundTag() : this.bladeTag.copy());
      tag.putInt("HateWard", this.invulnerableTicks);
      tag.putBoolean("HateSettled", this.defeatHandled);
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.setPhase(tag.contains("HatePhase") ? tag.getInt("HatePhase") : 1);
      this.ownerUuid = tag.hasUUID("HateOwner") ? tag.getUUID("HateOwner") : null;
      this.entityData.set(DATA_OWNER, Optional.ofNullable(this.ownerUuid));
      this.bladeTag = tag.contains("HateBlade", 10) ? tag.getCompound("HateBlade").copy() : new CompoundTag();
      this.defeatHandled = tag.getBoolean("HateSettled");
      this.brain.reset(this);
      this.invulnerableTicks = 0;
   }

   static {
      DATA_PHASE = SynchedEntityData.defineId(HatredBossEntity.class, EntityDataSerializers.INT);
      DATA_VEILED = SynchedEntityData.defineId(HatredBossEntity.class, EntityDataSerializers.BOOLEAN);
      DATA_CHARGING = SynchedEntityData.defineId(HatredBossEntity.class, EntityDataSerializers.BOOLEAN);
      DATA_DYING = SynchedEntityData.defineId(HatredBossEntity.class, EntityDataSerializers.BOOLEAN);
      DATA_OWNER = SynchedEntityData.defineId(HatredBossEntity.class, EntityDataSerializers.OPTIONAL_UUID);
   }
}
