package com.yourname.contractspirit.combat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.item.ItemStack;

public final class StoryJournal {
   public static final String P_NODES = "story_progress";
   public static final String P_FLAGS = "cutscene_flags";
   public static final String P_SEEN = "story_seen";
   public static final String[] NODES = new String[]{"bond", "form", "manifest", "divided", "polarized", "branch", "supreme"};
   public static final String[] NODE_KEYS = new String[]{"story.contract_spirit.node.bond", "story.contract_spirit.node.form", "story.contract_spirit.node.manifest", "story.contract_spirit.node.divided", "story.contract_spirit.node.polarized", "story.contract_spirit.node.branch", "story.contract_spirit.node.supreme"};

   private StoryJournal() {
   }

   private static ListTag list(CompoundTag root, String key) {
      if (!root.contains(key, 9)) {
         ListTag l = new ListTag();
         root.put(key, l);
         return l;
      } else {
         return root.getList(key, 8);
      }
   }

   private static boolean addUnique(ListTag l, String v) {
      for(int i = 0; i < l.size(); ++i) {
         if (v.equals(l.getString(i))) {
            return false;
         }
      }

      l.add(StringTag.valueOf(v));
      return true;
   }

   public static boolean hasNode(ItemStack stack, String id) {
      if (stack != null && !stack.isEmpty()) {
         ListTag l = list(stack.getOrCreateTag(), "story_progress");

         for(int i = 0; i < l.size(); ++i) {
            if (id.equals(l.getString(i))) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean advance(ItemStack stack, String id) {
      return stack != null && !stack.isEmpty() ? addUnique(list(stack.getOrCreateTag(), "story_progress"), id) : false;
   }

   public static String progressLine(ItemStack stack) {
      StringBuilder sb = new StringBuilder();

      for(int i = 0; i < NODES.length; ++i) {
         if (i > 0) {
            sb.append(" → ");
         }

         sb.append(hasNode(stack, NODES[i]) ? "●" : "○");
      }

      return sb.toString();
   }

   public static boolean played(ItemStack stack, String scene) {
      if (stack != null && !stack.isEmpty()) {
         ListTag l = list(stack.getOrCreateTag(), "cutscene_flags");

         for(int i = 0; i < l.size(); ++i) {
            if (scene.equals(l.getString(i))) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static void markPlayed(ItemStack stack, String scene) {
      if (stack != null && !stack.isEmpty()) {
         addUnique(list(stack.getOrCreateTag(), "cutscene_flags"), scene);
      }
   }

   public static boolean seen(ItemStack stack, String key) {
      if (stack != null && !stack.isEmpty()) {
         ListTag l = list(stack.getOrCreateTag(), "story_seen");

         for(int i = 0; i < l.size(); ++i) {
            if (key.equals(l.getString(i))) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean markSeen(ItemStack stack, String key) {
      return stack != null && !stack.isEmpty() ? addUnique(list(stack.getOrCreateTag(), "story_seen"), key) : false;
   }

   public static List<String> seenList(ItemStack stack) {
      List<String> out = new ArrayList();
      if (stack != null && !stack.isEmpty()) {
         ListTag l = list(stack.getOrCreateTag(), "story_seen");

         for(int i = 0; i < l.size(); ++i) {
            out.add(l.getString(i));
         }

         return out;
      } else {
         return out;
      }
   }
}
