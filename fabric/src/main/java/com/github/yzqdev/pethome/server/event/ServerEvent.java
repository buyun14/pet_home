package com.github.yzqdev.pethome.server.event;

import com.github.yzqdev.pethome.enchantment.combat.DamageEffects;
import com.github.yzqdev.pethome.enchantment.combat.PetDefense;
import com.github.yzqdev.pethome.enchantment.combat.PetOffense;
import com.github.yzqdev.pethome.interaction.PetInteractionService;
import com.github.yzqdev.pethome.pet.PetTicks;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.server.block.PetBedBlockEntity;
import com.github.yzqdev.pethome.util.FriendlyFireCommon;
import com.github.yzqdev.pethome.util.PHAttachments;
import com.github.yzqdev.pethome.util.TameableUtils;
import com.github.yzqdev.pethome.worldgen.PetshopStructurePoolElement;
import com.github.yzqdev.pethome.worldgen.VillageHouseManager;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.gamerules.GameRules;

public final class ServerEvent {
    private ServerEvent() {}

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            VillageHouseManager.addAllHouses(server.registryAccess());
            PetshopStructurePoolElement.preloadMobLists();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PetTicks.serverStopped());
        ServerTickEvents.END_LEVEL_TICK.register(PetTicks::afterLevelTick);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (!(entity instanceof LivingEntity pet)) return;
            PHAttachments.migrateTimers(pet);
            PetLifecycleService.onJoin(pet);
            if (TameableUtils.couldBeTamed(pet) && TameableUtils.hasEnchant(pet, PHEnchantments.HEALTH_BOOST)) {
                pet.setHealth((float) Math.max(pet.getHealth(), TameableUtils.getSafePetHealth(pet)));
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (!(entity instanceof LivingEntity pet)) return;
            PetLifecycleService.onLeave(pet);
            if (TameableUtils.couldBeTamed(pet) && TameableUtils.hasEnchant(pet, PHEnchantments.HEALTH_BOOST)) {
                TameableUtils.setSafePetHealth(pet, pet.getHealth());
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((pet, source) -> {
            if (!(pet.level() instanceof net.minecraft.server.level.ServerLevel level) || !TameableUtils.isTamed(pet)) return;
            PetLifecycleService.onPetDeath(pet);
            if (!(pet instanceof TamableAnimal) && level.getGameRules().get(GameRules.SHOW_DEATH_MESSAGES)
                    && TameableUtils.getOwnerOf(pet) instanceof ServerPlayer owner) {
                owner.sendSystemMessage(pet.getCombatTracker().getDeathMessage());
            }
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (blockEntity instanceof PetBedBlockEntity bed) {
                bed.removeAllRequestsFor(player);
                bed.resetBedsForNearbyPets();
            }
        });
        UseEntityCallback.EVENT.register((player, level, hand, target, hit) ->
                PetInteractionService.interact(player, hand, target, player.getItemInHand(hand)));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(ServerEvent::allowDamage);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, original, taken, blocked) -> {
            if (!blocked) DamageEffects.afterDamage(victim, source, original);
        });
    }

    private static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (FriendlyFireCommon.preventAttack(victim, source, amount)) {
            victim.setLastHurtByMob(null);
            if (source.getEntity() instanceof LivingEntity attacker) attacker.setLastHurtByMob(null);
            return false;
        }
        if (!(source.getEntity() instanceof LivingEntity attacker)) return true;
        if (PetDefense.blocks(victim, attacker, source, amount)) return false;
        PetOffense.apply(victim, attacker, amount);
        return true;
    }
}
