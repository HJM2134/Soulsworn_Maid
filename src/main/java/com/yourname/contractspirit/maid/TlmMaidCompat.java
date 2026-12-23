package com.yourname.contractspirit.maid;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class TlmMaidCompat {
   public static final String MAID_CLASS = "com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid";
   private static Class<?> maidClass;
   private static boolean resolved;
   public static final String[] DISPLAY_STRIP_KEYS = new String[]{"Owner", "OwnerUUID", "OwnerName", "Tame", "Sitting", "Leash", "Passengers", "HandItems", "ArmorItems", "ActiveEffects", "MaidInventory", "MaidBaubleInventory", "MaidTaskInventory", "MaidHideInventory", "MaidBackpackData", "MaidTask", "MaidTaskId", "MaidScheduleMode", "MaidHomeMode", "MaidRestrictCenter", "MaidRestrictVariant"};

   private TlmMaidCompat() {
   }

   public static Class<?> maidClass() {
      if (!resolved) {
         resolved = true;

         try {
            maidClass = Class.forName("com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid");
         } catch (Throwable var1) {
            maidClass = null;
         }
      }

      return maidClass;
   }

   public static boolean isMaidEntity(Entity e) {
      Class<?> c = maidClass();
      return c != null && e != null && c.isInstance(e);
   }

   public static boolean isOwnedBy(Entity maid, Player player) {
      if (maid != null && player != null) {
         try {
            Method m = maid.getClass().getMethod("getOwner");
            Object owner = m.invoke(maid);
            if (owner instanceof Entity) {
               Entity e = (Entity)owner;
               return player.getUUID().equals(e.getUUID());
            }
         } catch (Throwable var6) {
         }

         try {
            Method m = maid.getClass().getMethod("getOwnerUUID");
            Object owner = m.invoke(maid);
            if (owner instanceof UUID) {
               UUID id = (UUID)owner;
               return player.getUUID().equals(id);
            }
         } catch (Throwable var5) {
         }

         return false;
      } else {
         return false;
      }
   }

   public static int favorability(Entity maid) {
      if (maid == null) {
         return 0;
      } else {
         try {
            Method m = maid.getClass().getMethod("getFavorability");
            Object r = m.invoke(maid);
            if (r instanceof Number) {
               Number n = (Number)r;
               return n.intValue();
            }
         } catch (Throwable var4) {
         }

         return favorabilityFromTag(capture(maid));
      }
   }

   public static int favorabilityLevel(Entity maid) {
      return tierFromFavorValue(favorability(maid));
   }

   public static int favorabilityFromTag(CompoundTag tag) {
      return tag == null ? 0 : tag.getInt("MaidFavorability");
   }

   public static int tierFromFavorValue(int value) {
      if (value >= 800) {
         return 5;
      } else if (value >= 500) {
         return 4;
      } else if (value >= 250) {
         return 3;
      } else {
         return value >= 100 ? 2 : 1;
      }
   }

   public static CompoundTag capture(Entity maid) {
      CompoundTag tag = new CompoundTag();
      if (maid == null) {
         return tag;
      } else {
         try {
            maid.saveWithoutId(tag);
         } catch (Throwable var3) {
         }

         return tag;
      }
   }

   public static Entity spawnFromTag(ServerLevel level, Player player, CompoundTag tag, Vec3 pos) {
      if (level != null && tag != null) {
         try {
            Entity maid = create(level);
            if (maid == null) {
               return null;
            } else {
               CompoundTag copy = tag.copy();
               copy.remove("UUID");
               maid.load(copy);
               float yaw = player != null ? player.getYRot() : 0.0F;
               maid.moveTo(pos.x, pos.y, pos.z, yaw, 0.0F);
               if (player != null && maid instanceof LivingEntity) {
                  LivingEntity living = (LivingEntity)maid;
                  living.setYBodyRot(yaw);
                  living.setYHeadRot(player.getYHeadRot());
               }

               return !level.addFreshEntity(maid) ? null : maid;
            }
         } catch (Throwable var8) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static CompoundTag stripCarriedItems(CompoundTag tag) {
      if (tag == null) {
         return new CompoundTag();
      } else {
         for(String key : DISPLAY_STRIP_KEYS) {
            tag.remove(key);
         }

         return tag;
      }
   }

   public static CompoundTag displayCopy(CompoundTag tag) {
      CompoundTag copy = tag == null ? new CompoundTag() : tag.copy();
      copy.remove("UUID");
      return stripCarriedItems(copy);
   }

   public static Entity spawnDisplayFromTag(ServerLevel level, Player player, CompoundTag tag, Vec3 pos) {
      return level != null && tag != null ? spawnFromTag(level, player, displayCopy(tag), pos) : null;
   }

   public static boolean isDisplayMaid(Entity e) {
      if (e == null) {
         return false;
      } else if (!e.getTags().contains("cti_spirit_projection") && !e.getTags().contains("cti_union_avatar")) {
         CompoundTag pd = e.getPersistentData();
         return pd.getBoolean("cti_spirit_projection") || pd.getBoolean("cti_shadow_projection") || pd.getBoolean("cti_union_avatar");
      } else {
         return true;
      }
   }

   public static Entity spawnNewMaid(ServerLevel level, Vec3 pos) {
      if (level == null) {
         return null;
      } else {
         try {
            Entity maid = create(level);
            if (maid == null) {
               return null;
            } else {
               maid.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
               return !level.addFreshEntity(maid) ? null : maid;
            }
         } catch (Throwable var3) {
            return null;
         }
      }
   }

   private static Entity create(ServerLevel level) throws Exception {
      Class<?> c = maidClass();
      if (c == null) {
         return null;
      } else {
         Constructor<?> ctor = c.getConstructor(Level.class);
         Object o = ctor.newInstance(level);
         Entity var10000;
         if (o instanceof Entity) {
            Entity e = (Entity)o;
            var10000 = e;
         } else {
            var10000 = null;
         }

         return var10000;
      }
   }

   public static String nameOf(Entity maid) {
      try {
         return maid != null ? maid.getName().getString() : "女仆";
      } catch (Throwable var2) {
         return "女仆";
      }
   }
}
