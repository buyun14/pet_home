package com.github.yzqdev.pethome.enchantment.tick;

import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** 每十 tick 在玩家附近吸取经验。多人范围重叠时每只宠物只查询、寻路一次，经验仍归主人。 */
public final class ExperienceTransfer {
    private ExperienceTransfer() {}

    public static void tick(ServerLevel world) {
        var players = world.players();
        Set<Mob> seen = players.size() > 1 ? new HashSet<>() : null;
        for (ServerPlayer player : players) {
            AABB area = player.getBoundingBox().inflate(10.0);
            for (Mob pet : world.getEntitiesOfClass(Mob.class, area, ExperienceTransfer::canCollect)) {
                if (seen == null || seen.add(pet)) collect(world, pet, 10.0, true);
            }
        }
    }

    private static boolean canCollect(Mob pet) {
        return pet.getTarget() == null
                && !(pet instanceof TamableAnimal tamable && tamable.isOrderedToSit())
                && TameableUtils.hasEnchant(pet, PHEnchantments.XP_Transfer)
                && TameableUtils.isTamed(pet);
    }

    static void collect(ServerLevel world, LivingEntity pet, double radius, boolean seek) {
        if (!(TameableUtils.getOwnerOf(pet) instanceof Player player)) return;
        var orbs = world.getEntitiesOfClass(ExperienceOrb.class, pet.getBoundingBox().inflate(radius));
        if (orbs.isEmpty()) return;

        Vec3 targetPos = pet.position().add(0, pet.getEyeHeight() / 2.0D, 0);
        ExperienceOrb follow = null;
        for (ExperienceOrb orb : orbs) {
            if (orb.isRemoved()) continue;
            Vec3 vec3 = targetPos.subtract(orb.position());
            double distSqr = vec3.lengthSqr();

            if (distSqr < 2.0D) {
                int amount = ExperienceOrbStack.take(orb, Integer.MAX_VALUE - Math.max(0, player.totalExperience));
                if (amount > 0) player.giveExperiencePoints(amount);
                continue;
            }

            if (distSqr < 64.0D) {
                double d1 = 1.0D - Math.sqrt(distSqr) / 8.0D;
                // 给经验球施加向宠物的加速度
                orb.setDeltaMovement(orb.getDeltaMovement().add(vec3.normalize().scale(d1 * d1 * 0.5D)));
            }
            if (follow == null) follow = orb;
        }
        if (seek && follow != null && pet instanceof Mob mob) {
            mob.getLookControl().setLookAt(follow, 30.0F, 30.0F);
            mob.getNavigation().moveTo(follow, 1.2D);
        }
    }
}
