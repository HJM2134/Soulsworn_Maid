package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Advancements;
import com.yourname.contractspirit.util.Msg;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Component.Serializer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.IItemHandler;

public final class BloodSacrificeManager {
   public static final String ALTAR_BLOCK_ID = "touhou_little_maid:altar";
   public static final String SOUL_SLAB_ID = "touhou_little_maid:smart_slab_has_maid";
   public static final String ID_PROUDSOUL_CRYSTAL = "slashblade:proudsoul_crystal";
   public static final String ID_CYING_OBSIDIAN = "minecraft:crying_obsidian";
   public static final String ID_SPIRIT_EMBER = "contract_spirit:spirit_ember";
   public static final String ID_CAKE = "minecraft:cake";
   private static final int CHECK_DELAY = 2;
   private static final double BLADE_RADIUS = (double)6.0F;
   private static final Map<UUID, Pending> PENDING = new HashMap();

   private BloodSacrificeManager() {
   }

   public static boolean isActive(ServerPlayer player) {
      return false;
   }

   public static boolean isAltar(ServerLevel level, BlockPos pos) {
      return level != null && pos != null ? "touhou_little_maid:altar".equals(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString()) : false;
   }

   private static IContractWeapon resolve(ItemStack stack) {
      return stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack) ? (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null) : null;
   }

   private static Object call(Object target, String name, Class<?>... types) {
      if (target == null) {
         return null;
      } else {
         try {
            Method m = target.getClass().getMethod(name, types);
            m.setAccessible(true);
            return m.invoke(target);
         } catch (Throwable var4) {
            return null;
         }
      }
   }

   private static boolean isAltarTe(BlockEntity be) {
      return be != null && be.getClass().getName().endsWith("tileentity.TileEntityAltar");
   }

   private static Object findAltarTe(ServerLevel level, BlockPos pos) {
      for(int dx = -4; dx <= 4; ++dx) {
         for(int dz = -4; dz <= 4; ++dz) {
            for(int dy = 0; dy <= 3; ++dy) {
               BlockEntity be = level.getBlockEntity(pos.offset(dx, dy, dz));
               if (isAltarTe(be)) {
                  return be;
               }
            }
         }
      }

      return null;
   }

   private static IItemHandler handlerOf(Object te) {
      if (te == null) {
         return null;
      } else {
         try {
            Field f = te.getClass().getField("handler");
            Object h = f.get(te);
            if (h instanceof IItemHandler) {
               IItemHandler ih = (IItemHandler)h;
               return ih;
            }
         } catch (Throwable var4) {
         }

         return null;
      }
   }

   private static List<BlockPos> posList(Object te, String method) {
      Object data = call(call(te, method), "getData");
      if (data instanceof List<?> list) {
         List<BlockPos> out = new ArrayList();

         for(Object o : list) {
            if (o instanceof BlockPos bp) {
               out.add(bp);
            }
         }

         return out;
      } else {
         return null;
      }
   }

   private static Vec3 centerOf(BlockPos fallback, Object te) {
      List<BlockPos> blocks = posList(te, "getBlockPosList");
      if (blocks != null && !blocks.isEmpty()) {
         double sx = (double)0.0F;
         double sy = (double)0.0F;
         double sz = (double)0.0F;

         for(BlockPos bp : blocks) {
            sx += (double)bp.getX();
            sy += (double)bp.getY();
            sz += (double)bp.getZ();
         }

         return new Vec3(sx / (double)blocks.size(), sy / (double)blocks.size(), sz / (double)blocks.size());
      } else {
         return Vec3.atCenterOf(fallback);
      }
   }

   public static boolean isAltarCenter(ServerLevel level, BlockPos pos) {
      if (level != null && pos != null) {
         BlockEntity be = level.getBlockEntity(pos);
         if (!isAltarTe(be)) {
            return false;
         } else {
            Object r = call(be, "isRender");
            boolean var10000;
            if (r instanceof Boolean) {
               Boolean b = (Boolean)r;
               if (b) {
                  var10000 = true;
                  return var10000;
               }
            }

            var10000 = false;
            return var10000;
         }
      } else {
         return false;
      }
   }

   private static List<Slot> pillarSlots(ServerLevel level, Object te) {
      List<Slot> out = new ArrayList();
      List<BlockPos> slots = posList(te, "getCanPlaceItemPosList");
      if (slots == null) {
         return out;
      } else {
         for(BlockPos p : slots) {
            BlockEntity be = level.getBlockEntity(p);
            IItemHandler h = handlerOf(be);
            if (h != null) {
               out.add(new Slot(be, h, h.getStackInSlot(0)));
            }
         }

         return out;
      }
   }

   private static CompoundTag maidDataOf(ItemStack slab) {
      if (slab != null && !slab.isEmpty()) {
         try {
            Class<?> c = Class.forName("com.github.tartaricacid.touhoulittlemaid.item.AbstractStoreMaidItem");
            Method m = c.getMethod("getMaidData", ItemStack.class);
            Object o = m.invoke((Object)null, slab);
            if (o instanceof CompoundTag) {
               CompoundTag t = (CompoundTag)o;
               return t;
            }
         } catch (Throwable var5) {
         }

         return slab.getTag() != null && slab.getTag().contains("MaidInfo", 10) ? slab.getTag().getCompound("MaidInfo") : null;
      } else {
         return null;
      }
   }

   private static String maidNameOf(CompoundTag data, ItemStack slab) {
      try {
         if (data != null && data.contains("CustomName", 8)) {
            Component c = Serializer.fromJson(data.getString("CustomName"));
            if (c != null) {
               return c.getString();
            }
         }
      } catch (Throwable var3) {
      }

      return slab == null ? "" : slab.getHoverName().getString();
   }

   private static boolean ownedBy(ServerPlayer player, ItemStack slab, CompoundTag data) {
      try {
         if (slab.getTag() != null && slab.getTag().hasUUID("InitMaidOwner")) {
            return player.getUUID().equals(slab.getTag().getUUID("InitMaidOwner"));
         }

         if (data != null && data.hasUUID("Owner")) {
            return player.getUUID().equals(data.getUUID("Owner"));
         }
      } catch (Throwable var4) {
      }

      return true;
   }

   private static ItemEntity findBlade(ServerLevel level, Vec3 center) {
      AABB box = new AABB(center.x - (double)6.0F, center.y - (double)6.0F, center.z - (double)6.0F, center.x + (double)6.0F, center.y + (double)6.0F, center.z + (double)6.0F);
      ItemEntity best = null;
      double bestD = Double.MAX_VALUE;

      for(ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, box)) {
         if (ie.isAlive() && ItemCompat.isContractBlade(ie.getItem())) {
            double d = ie.position().distanceToSqr(center);
            if (d < bestD) {
               bestD = d;
               best = ie;
            }
         }
      }

      return best;
   }

   public static boolean tryStart(ServerPlayer player, BlockPos altarPos, ItemStack coreStack) {
      return attempt(player, altarPos, coreStack, true);
   }

   public static void scheduleCheck(ServerPlayer player, BlockPos altarPos) {
      if (player != null && altarPos != null) {
         PENDING.put(player.getUUID(), new Pending(altarPos.immutable(), player.level().getGameTime() + 2L));
      }
   }

   private static boolean attempt(ServerPlayer player, BlockPos altarPos, ItemStack coreStack, boolean manual) {
      if (player != null && altarPos != null) {
         ServerLevel level = player.serverLevel();
         Object te = isAltar(level, altarPos) ? findAltarTe(level, altarPos) : null;
         if (te == null) {
            if (manual) {
               Msg.important(player, "message.contract_spirit.sacrifice_need_altar");
            }

            return false;
         } else {
            Vec3 center = centerOf(altarPos, te);
            ItemEntity bladeEntity = findBlade(level, center);
            if (bladeEntity == null) {
               if (manual) {
                  Msg.important(player, "message.contract_spirit.sacrifice_need_blade");
               }

               return false;
            } else {
               IContractWeapon cw = resolve(bladeEntity.getItem());
               if (EternalBond.isForeignBlade(player, cw)) {
                  if (manual) {
                     Msg.important(player, "message.contract_spirit.love_token_no_second");
                  }

                  return false;
               } else if (cw == null) {
                  return false;
               } else if (!cw.hasInjectedSpirit()) {
                  if (manual) {
                     Msg.important(player, "message.contract_spirit.sacrifice_need_spirit");
                  }

                  return false;
               } else if (cw.getSpiritLevel() >= 2) {
                  if (manual) {
                     Msg.important(player, "message.contract_spirit.sacrifice_only_lv2");
                  }

                  return false;
               } else if (cw.isRealMaidOut()) {
                  if (manual) {
                     Msg.important(player, "message.contract_spirit.sacrifice_recall_maid");
                  }

                  return false;
               } else {
                  List<Slot> slots = pillarSlots(level, te);
                  int slabs = 0;
                  int crystals = 0;
                  int obsidian = 0;
                  int embers = 0;
                  int cakes = 0;
                  int others = 0;
                  Slot slabSlot = null;
                  Slot crystalSlot = null;
                  Slot obsidianSlot = null;
                  Slot emberSlot = null;
                  Slot cakeSlot = null;

                  for(Slot s : slots) {
                     if (s.stack != null && !s.stack.isEmpty()) {
                        String id = ItemCompat.id(s.stack);
                        if ("touhou_little_maid:smart_slab_has_maid".equals(id)) {
                           ++slabs;
                           slabSlot = s;
                        } else if ("slashblade:proudsoul_crystal".equals(id)) {
                           ++crystals;
                           crystalSlot = s;
                        } else if ("minecraft:crying_obsidian".equals(id)) {
                           ++obsidian;
                           obsidianSlot = s;
                        } else if ("contract_spirit:spirit_ember".equals(id)) {
                           ++embers;
                           emberSlot = s;
                        } else if ("minecraft:cake".equals(id)) {
                           ++cakes;
                           cakeSlot = s;
                        } else {
                           ++others;
                        }
                     }
                  }

                  if (slabs >= 1 && slabSlot != null) {
                     if (slabs > 1) {
                        if (manual) {
                           Msg.important(player, "message.contract_spirit.sacrifice_one_slab");
                        }

                        return false;
                     } else {
                        CompoundTag maidData = maidDataOf(slabSlot.stack);
                        if (maidData != null && !maidData.isEmpty()) {
                           if (!ownedBy(player, slabSlot.stack, maidData)) {
                              if (manual) {
                                 Msg.important(player, "message.contract_spirit.sacrifice_need_maid_own");
                              }

                              return false;
                           } else if (others <= 0 && crystals >= 1 && obsidian >= 1 && embers >= 1 && cakes >= 1) {
                              ItemStack slabStack = slabSlot.stack;
                              String maidName = maidNameOf(maidData, slabStack);
                              UUID maidUuid = null;

                              try {
                                 if (maidData.hasUUID("UUID")) {
                                    maidUuid = maidData.getUUID("UUID");
                                 }
                              } catch (Throwable var28) {
                              }

                              CompoundTag stored = maidData.copy();
                              stored.remove("UUID");
                              clearSlots(new Slot[]{slabSlot, crystalSlot, obsidianSlot, emberSlot, cakeSlot});
                              if (coreStack != null && !coreStack.isEmpty()) {
                                 coreStack.shrink(1);
                              }

                              if (cw.getStoredMaidData().isEmpty()) {
                                 cw.setStoredMaidData(stored);
                                 if (maidUuid != null) {
                                    cw.setBoundMaidUuid(maidUuid);
                                 }

                                 cw.setBoundMaidName(maidName);
                              } else if (cw.getBoundMaidName() == null || cw.getBoundMaidName().isEmpty()) {
                                 cw.setBoundMaidName(maidName);
                              }

                              cw.setSpiritLevel(2);
                              Advancements.award(player, "spirit_2");
                              Advancements.award(player, "blood_altar");
                              int prevForm = cw.getForm();
                              SpiritForm.settle(cw, 2);
                              int form = cw.getForm();
                              if (form > 0) {
                                 Advancements.award(player, "form_" + SpiritForm.key(form));
                                 if (form != prevForm) {
                                    Msg.important(player, "message.contract_spirit.form_set_" + SpiritForm.key(form));
                                 }

                                 if (form != prevForm) {
                                    AppearanceFx.formSettled(player, bladeEntity.getItem(), form);
                                 }
                              }

                              level.playSound((Player)null, center.x, center.y + (double)1.0F, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.2F);
                              level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, center.x, center.y + (double)1.0F, center.z, 60, 0.9, 0.9, 0.9, 0.2);
                              level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.x, center.y + 1.2, center.z, 40, 0.9, 0.9, 0.9, 0.02);
                              level.sendParticles(ParticleTypes.SOUL, center.x, center.y + 1.4, center.z, 24, 0.7, 0.6, 0.7, 0.03);
                              Msg.important(player, "message.contract_spirit.sacrifice_complete", maidName != null && !maidName.isEmpty() ? maidName : "她", 2);
                              Msg.important(player, "message.contract_spirit.spirit_rise_2");
                              Msg.important(player, "message.contract_spirit.sacrifice_more_hint");
                              Msg.sync(player);
                              return true;
                           } else {
                              if (manual) {
                                 Msg.important(player, "message.contract_spirit.sacrifice_need_materials", crystals, obsidian, embers, cakes);
                              }

                              return false;
                           }
                        } else {
                           if (manual) {
                              Msg.important(player, "message.contract_spirit.sacrifice_need_slab");
                           }

                           return false;
                        }
                     }
                  } else {
                     if (manual) {
                        Msg.important(player, "message.contract_spirit.sacrifice_need_slab");
                     }

                     return false;
                  }
               }
            }
         }
      } else {
         return false;
      }
   }

   private static void clearSlots(Slot[] slots) {
      for(Slot s : slots) {
         if (s != null) {
            s.handler.extractItem(0, 64, false);
            s.be.setChanged();
            call(s.be, "refresh");
         }
      }

   }

   public static void placeBladeAtCenter(ServerPlayer player, BlockPos altarPos, ItemStack blade) {
      if (player != null && blade != null && !blade.isEmpty()) {
         ServerLevel level = player.serverLevel();
         ItemStack main = player.getMainHandItem();
         ItemStack off = player.getOffhandItem();
         ItemStack drop;
         if (main == blade) {
            drop = main.split(1);
         } else if (off == blade) {
            drop = off.split(1);
         } else {
            drop = blade.copyWithCount(1);
         }

         ItemEntity ie = new ItemEntity(level, (double)altarPos.getX() + (double)0.5F, (double)altarPos.getY() + 1.05, (double)altarPos.getZ() + (double)0.5F, drop);
         ie.setDefaultPickUpDelay();
         level.addFreshEntity(ie);
         level.playSound((Player)null, (double)altarPos.getX() + (double)0.5F, (double)altarPos.getY() + (double)1.0F, (double)altarPos.getZ() + (double)0.5F, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 0.8F);
         Msg.important(player, "message.contract_spirit.blade_placed");
         scheduleCheck(player, altarPos);
      }
   }

   public static void tick(ServerPlayer player) {
      if (player != null) {
         Pending p = (Pending)PENDING.get(player.getUUID());
         if (p != null) {
            if (player.level().getGameTime() >= p.due) {
               PENDING.remove(player.getUUID());
               attempt(player, p.pos, ItemStack.EMPTY, false);
            }
         }
      }
   }

   private static final class Pending {
      final BlockPos pos;
      final long due;

      Pending(BlockPos pos, long due) {
         this.pos = pos;
         this.due = due;
      }
   }

   private static final class Slot {
      final BlockEntity be;
      final IItemHandler handler;
      final ItemStack stack;

      Slot(BlockEntity be, IItemHandler handler, ItemStack stack) {
         this.be = be;
         this.handler = handler;
         this.stack = stack;
      }
   }
}
