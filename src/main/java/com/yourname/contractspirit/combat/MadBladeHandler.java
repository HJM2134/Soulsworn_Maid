package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.ModConfigs;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import java.util.Locale;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public final class MadBladeHandler {
   public static final String BLADE_KEY = "item.contract_spirit.mad_blade";

   private MadBladeHandler() {
   }

   public static boolean isMad(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
         if (id != null && id.toString().equals("slashblade:slashblade")) {
            CompoundTag tag = stack.getTag();
            return tag == null ? false : "item.contract_spirit.mad_blade".equals(tag.getCompound("bladeState").getString("translationKey"));
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static float outgoingMult(ServerPlayer player, ItemStack stack) {
      if (isMad(stack) && SpiritPresence.hasMaidInside(stack)) {
         float min = ((Double)ModConfigs.MAD_MIN_MULT.get()).floatValue();
         float max = Math.max(min, ((Double)ModConfigs.MAD_MAX_MULT.get()).floatValue());
         float roll = min + player.getRandom().nextFloat() * (max - min);
         Msg.action(player, "message.contract_spirit.mad_roll", String.format(Locale.ROOT, "%.2f", roll));
         Level var6 = player.level();
         if (var6 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var6;
            level.sendParticles(ParticleTypes.WITCH, player.getX(), player.getY() + (double)1.0F, player.getZ(), 2, 0.3, 0.4, 0.3, 0.05);
            if (roll > 1.7F) {
               level.playSound((Player)null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITCH_AMBIENT, SoundSource.PLAYERS, 0.7F, 1.6F);
               level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.2, player.getZ(), 10, 0.4, (double)0.5F, 0.4, 0.06);
            } else if (roll < 0.7F) {
               level.playSound((Player)null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITCH_AMBIENT, SoundSource.PLAYERS, 0.5F, 0.6F);
               level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + (double)1.0F, player.getZ(), 4, 0.3, 0.4, 0.3, 0.02);
            }
         }

         return roll;
      } else {
         return 1.0F;
      }
   }
}
