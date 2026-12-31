package com.github.yzqdev.pethome.platform;

import com.github.yzqdev.pethome.PetHomeConfig;
import com.github.yzqdev.pethome.recall.RecallSettings;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

import java.util.Set;

/** 直接读取配置加载时已解析的字段，避免每次判断重新读取配置或构建集合。 */
final class NeoForgeConfig implements PlatformConfig {
    @Override public boolean protectPetsFromOwner() { return PetHomeConfig.protectPetsFromOwner; }
    @Override public boolean protectPetsFromPets() { return PetHomeConfig.protectPetsFromPets; }
    @Override public boolean protectChildren() { return PetHomeConfig.protectChildren; }
    @Override public boolean reflectDamage() { return PetHomeConfig.reflectDamage; }
    @Override public boolean displayHitWarning() { return PetHomeConfig.displayHitWarning; }
    @Override public boolean protectTeamMembers() { return PetHomeConfig.protectTeamMembers; }
    @Override public boolean respectTeamRules() { return PetHomeConfig.respectTeamRules; }
    @Override public Set<EntityType<?>> noProtectionEntity() { return PetHomeConfig.noProtectionEntity; }
    @Override public Set<EntityType<?>> otherShouldProtectionEntity() { return PetHomeConfig.otherShouldProtectionEntity; }
    @Override public Set<EntityType<?>> playerCantHurtEntity() { return PetHomeConfig.playerCantHurtEntity; }
    @Override public Set<Item> canHurtPetItem() { return PetHomeConfig.canHurtPetItem; }
    @Override public Set<Item> canHurtAllItem() { return PetHomeConfig.canHurtAllItem; }
    @Override public boolean mobcatcherOnlyTamableAnimal() { return PetHomeConfig.mobcatcherOnlyTamableAnimal; }
    @Override public boolean tameableAxolotl() { return PetHomeConfig.tameableAxolotl; }
    @Override public boolean tameableFox() { return PetHomeConfig.tameableFox; }
    @Override public boolean tameableFrog() { return PetHomeConfig.tameableFrog; }
    @Override public boolean tameableRabbit() { return PetHomeConfig.tameableRabbit; }
    @Override public boolean trinaryCommandSystem() { return PetHomeConfig.trinaryCommandSystem; }
    @Override public RecallSettings recallSettings() { return PetHomeConfig.recallSettings; }
    @Override public boolean petBedRespawns() { return PetHomeConfig.petBedRespawns; }
    @Override public boolean petCompassEnable() { return PetHomeConfig.petCompassEnable; }
    @Override public boolean petCompassTeleportPlayerToPet() { return PetHomeConfig.petCompassTeleportPlayerToPet; }
    @Override public boolean petCompassTeleportPetToPlayer() { return PetHomeConfig.petCompassTeleportPetToPlayer; }
    @Override public boolean debugMode() { return PetHomeConfig.debugMode; }
    @Override public Set<EntityType<?>> mobcatcherBlackList() { return PetHomeConfig.mobcatcherBlackList; }
}
