package com.yourname.contractspirit.combat.arts;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

public final class ArtScheduler {
   private static final List<Job> JOBS = new ArrayList();
   private static final int MAX_AGE = 400;
   private static int seqGen = 0;

   private ArtScheduler() {
   }

   public static void schedule(ServerPlayer owner, int delayTicks, Task task) {
      if (owner != null && task != null) {
         long now = owner.level().getGameTime();
         JOBS.add(new Job(owner.getUUID(), owner, now + (long)Math.max(0, delayTicks), seqGen++, task));
      }
   }

   public static void tick(ServerPlayer player) {
      if (player != null) {
         long now = player.level().getGameTime();
         List<Job> due = null;
         int i = 0;

         while(i < JOBS.size()) {
            Job j = (Job)JOBS.get(i);
            boolean mine = j.owner.equals(player.getUUID());
            if (!mine) {
               ++i;
            } else if (now - j.due > 400L) {
               JOBS.remove(i);
            } else if (j.due <= now) {
               if (due == null) {
                  due = new ArrayList();
               }

               due.add(j);
               JOBS.remove(i);
            } else {
               ++i;
            }
         }

         if (due != null) {
            for(Job j : due) {
               if (player.isAlive() && !player.isRemoved()) {
                  try {
                     j.task.run(player);
                  } catch (RuntimeException var7) {
                  }
               }
            }

         }
      }
   }

   public static void clear() {
      JOBS.clear();
   }

   public static void clearFor(UUID owner) {
      if (owner != null) {
         JOBS.removeIf((j) -> j.owner.equals(owner));
      }
   }

   public static int pending() {
      return JOBS.size();
   }

   public static UUID ownerAt(int index) {
      return index >= 0 && index < JOBS.size() ? ((Job)JOBS.get(index)).owner : null;
   }

   private static final class Job {
      final UUID owner;
      final ServerPlayer player;
      final long due;
      final int seq;
      final Task task;

      Job(UUID owner, ServerPlayer player, long due, int seq, Task task) {
         this.owner = owner;
         this.player = player;
         this.due = due;
         this.seq = seq;
         this.task = task;
      }
   }

   public interface Task {
      void run(ServerPlayer var1);
   }
}
