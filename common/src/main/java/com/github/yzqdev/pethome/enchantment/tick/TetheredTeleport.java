package com.github.yzqdev.pethome.enchantment.tick;

import com.github.yzqdev.pethome.enchantment.PetEnchantmentService;
import com.github.yzqdev.pethome.pet.identity.PetIdentity;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.recall.PetRecallService;
import com.github.yzqdev.pethome.recall.SafePetPlacement;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.UUID;
import java.util.function.Function;

/** 等主人实际抵达再跟随。仅使用已加载的实体，正常卸载则交给灯笼。 */
public final class TetheredTeleport {
    private record Follow(UUID owner, int session, UUID petId, ResourceKey<Level> origin, Vec3 from,
                          ResourceKey<Level> destination, long deadline) {
        boolean arrived(Player player) {
            return player.getId() == session && player.level().dimension() == destination
                    && (origin != destination || player.distanceToSqr(from) >= 1);
        }
    }
    private final LinkedHashMap<UUID, Follow> pending = new LinkedHashMap<>();

    public static void teleportNearbyPets(Player owner, Vec3 fromPos, Level toLevel) {
        if (!(owner.level() instanceof ServerLevel fromLevel)
                || owner.isSpectator() || !owner.isAlive()) return;
        PHWorldData data = PHWorldData.get(fromLevel);
        if (data == null) return;
        var area = AABB.ofSize(fromPos, 40, 40, 40);
        for (Mob pet : fromLevel.getEntitiesOfClass(Mob.class, area, animal ->
                TameableUtils.isPetOf(owner, animal) && PetRecallService.canMove(animal)
                        && TameableUtils.isValidTeleporter(owner, animal))) {
            data.followers().pending.put(pet.getUUID(), new Follow(owner.getUUID(), owner.getId(),
                    PetIdentity.ensurePetId(pet), fromLevel.dimension(), fromPos, toLevel.dimension(),
                    fromLevel.getServer().overworld().getGameTime() + 100));
        }
    }

    public boolean isEmpty() {
        return pending.isEmpty();
    }

    public void tick(Function<UUID, ServerPlayer> findOwner, PHWorldData data, long time) {
        int size = Math.min(pending.size(), 32);
        for (int i = 0; i < size; i++) {
            var entry = pending.pollFirstEntry();
            var req = entry.getValue();
            var owner = findOwner.apply(req.owner());
            if (owner == null || !owner.isAlive() || owner.isSpectator() || time > req.deadline()
                    || !req.arrived(owner) || data.recalls().contains(req.petId())) continue;
            var target = owner.level().getEntityInAnyDimension(entry.getKey());
            if (!(target instanceof Mob pet) || !req.petId().equals(PetIdentity.getPetId(pet))
                    || !TameableUtils.isPetOf(owner, pet) || !PetRecallService.canMove(pet)
                    || !TameableUtils.shouldUnloadToLantern(pet)
                    || !PetEnchantmentService.hasEnchant(pet, PHEnchantments.TETHERED_TELEPORT)) continue;
            if (pet.level() == owner.level() && pet.distanceToSqr(owner) < 4) continue;
            if (!data.budget().tryMove(time, PlatformServices.get().config().recallSettings().recallTransfersPerTick())) {
                pending.put(entry.getKey(), req);
                break;
            }
            Vec3 safe = SafePetPlacement.find(owner.level(), pet, owner.blockPosition());
            var lost = data.getLanternRequest(pet.getUUID());
            if (safe != null && PetRecallService.transfer(pet, owner.level(), safe) instanceof Mob arrived) {
                arrived.setPortalCooldown();
                if (lost != null) data.removeLanternRequest(lost);
                PetLifecycleService.updateRecord(arrived);
            }
        }
    }
}
