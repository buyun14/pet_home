package com.github.yzqdev.pethome.enchantment.tick;

import com.github.yzqdev.pethome.recall.PetRecallService;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/** 同维度直接跟随，跨维度请求在主世界统一处理。 */
public final class TetheredTeleport {
    private TetheredTeleport() {}

    private record TeleportingPet(Entity entity, ServerLevel targetLevel, UUID ownerUUID) {}

    private static final List<TeleportingPet> teleportingPets = new ArrayList<>();

    public static void clear() {
        teleportingPets.clear();
    }

    public static void tick() {
        if (teleportingPets.isEmpty()) return;
        var pending = List.copyOf(teleportingPets);
        teleportingPets.clear();
        for (var request : pending) {
            Entity pet = request.entity();
            ServerLevel destination = request.targetLevel();
            Player owner = destination.getPlayerByUUID(request.ownerUUID());
            if (owner == null || !pet.isAlive() || !TameableUtils.isPetOf(owner, pet)) continue;
            Vec3 safe = PetRecallService.findSafeSpot(destination, pet, owner.position());
            Entity arrived = pet.teleport(new TeleportTransition(destination, safe, Vec3.ZERO,
                    pet.getYRot(), pet.getXRot(), TeleportTransition.DO_NOTHING));
            if (arrived != null) {
                arrived.fallDistance = 0;
                arrived.setPortalCooldown();
            }
        }
    }

    /** 筛选 owner 的 {@code isValidTeleporter} 宠物，同维度安全点直传（打 PORTAL 票据），跨维度进 {@link #teleportingPets} 队列。 */
    public static void teleportNearbyPets(Player owner, Vec3 fromPos, Vec3 toPos, Level fromLevel, Level toLevel) {
        double dist = 20;
        boolean removeAndReadd = fromLevel.dimension() != toLevel.dimension();
        Predicate<Entity> enchantedPet = (animal) -> animal instanceof Mob && TameableUtils.isPetOf(owner, animal) && TameableUtils.isValidTeleporter(owner, (Mob) animal);
        for (Mob entity : fromLevel.getEntitiesOfClass(Mob.class, new AABB(fromPos.x - dist, fromPos.y - dist, fromPos.z - dist, fromPos.x + dist, fromPos.y + dist, fromPos.z + dist), EntitySelector.NO_SPECTATORS.and(enchantedPet))) {
            if (removeAndReadd) {
                // toLevel 来自 server.getLevel()，跨维度时必为 ServerLevel
                teleportingPets.add(new TeleportingPet(entity, (ServerLevel) toLevel, owner.getUUID()));
            } else {
                Vec3 safe = PetRecallService.findSafeSpot((ServerLevel) toLevel, entity, toPos);
                entity.fallDistance = 0.0F;
                ChunkPos chunkpos = ChunkPos.containing(BlockPos.containing(safe));
                ServerLevel entityLevel = (ServerLevel) entity.level();
                entityLevel.getChunkSource().addTicketWithRadius(TicketType.PORTAL, chunkpos, 0);
                entity.level().getChunk(chunkpos.x(), chunkpos.z());
                entity.teleportTo(safe.x, safe.y, safe.z);
                entity.setPortalCooldown();
            }
        }
    }
}
