package com.github.yzqdev.pethome.platform;

import com.github.yzqdev.pethome.recall.RecallSettings;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

import java.util.Set;

/** 共享逻辑只读取当前生效的值。配置文件、校验、重载和界面留在平台侧。 */
public interface PlatformConfig {
    boolean protectPetsFromOwner();
    boolean protectPetsFromPets();
    boolean protectChildren();
    boolean reflectDamage();
    boolean displayHitWarning();
    boolean protectTeamMembers();
    boolean respectTeamRules();
    Set<EntityType<?>> noProtectionEntity();
    Set<EntityType<?>> otherShouldProtectionEntity();
    Set<EntityType<?>> playerCantHurtEntity();
    Set<Item> canHurtPetItem();
    Set<Item> canHurtAllItem();
    boolean mobcatcherOnlyTamableAnimal();
    boolean tameableAxolotl();
    boolean tameableFox();
    boolean tameableFrog();
    boolean tameableRabbit();
    boolean trinaryCommandSystem();
    boolean petBedRespawns();
    RecallSettings recallSettings();
    boolean petCompassEnable();
    boolean petCompassTeleportPlayerToPet();
    boolean petCompassTeleportPetToPlayer();
    boolean debugMode();
    Set<EntityType<?>> mobcatcherBlackList();
}
