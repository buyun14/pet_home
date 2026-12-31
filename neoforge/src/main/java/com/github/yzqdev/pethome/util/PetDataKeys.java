package com.github.yzqdev.pethome.util;

/**
 * citadel tag 键与三态指令编号的<b>唯一归属</b>（package-private）。
 *
 * <p>所有职责类共用同一份键定义，避免同一常量在多处各存副本导致改名时遗漏；
 * {@code TameableUtils} 的 public 常量保留指向此处同名字段的别名（字符串值不变）。
 */
final class PetDataKeys {

    private PetDataKeys() {}
    static final String ENCHANTMENT_TAG = "StoredPetEnchantments";

    static final String COLLAR_TAG = "HasPetCollar";

    static final String IMMUNITY_TIME_TAG = "PetImmunityTimer";

    static final String FROZEN_TIME_TAG = "PetFrozenTime";

    static final String ATTACK_TARGET_ENTITY = "PetAttackTarget";

    static final String SHADOW_PUNCH_TIMES = "PetShadowPunchTimes";

    static final String SHADOW_PUNCH_COOLDOWN = "PetShadowPunchCooldown";

    static final String PSYCHIC_WALL_COOLDOWN = "PetPsychicWallCooldown";

    static final String INTIMIDATION_COOLDOWN = "PetIntimidationCooldown";

    static final String SHADOW_PUNCH_STRIKING = "PetShadowPunchStriking";

    static final String JUKEBOX_FOLLOWER_UUID = "PetJukeboxFollowerUUID";

    static final String JUKEBOX_FOLLOWER_DISC = "PetJukeboxFollowerDisc";

    static final String BLAZING_PROTECTION_BARS = "PetBlazingProtectionBars";

    static final String BLAZING_PROTECTION_COOLDOWN = "PetBlazingProtectionCooldown";

    static final String HEALING_AURA_TIME = "PetHealingAuraTime";

    static final String Sonic_boom_TIME = "PetSonicBoomTime";

    static final String HEALING_AURA_IMPULSE = "PetHealingAuraImpulse";

    static final String HAS_PET_BED = "HasPetBed";

    static final String PET_BED_X = "PetBedX";

    static final String PET_BED_Y = "PetBedY";

    static final String PET_BED_Z = "PetBedZ";

    static final String PET_BED_DIMENSION = "PetBedDimension";

    static final String FALL_DISTANCE_SYNC = "SyncedFallDistance";

    static final String ZOMBIE_PET = "ZombiePet";

    static final String SAFE_PET_HEALTH = "SafePetHealth";

    static final String COLLAR_SWAP_COOLDOWN = "CollarSwapCooldown";

    /** 本模组三态指令编号：0 = 游走，1 = 停留，2 = 跟随 */
    static final int COMMAND_FOLLOW = 2;

    /** 第三方宠物（Alex's Mobs 等）的 Command 编号：1 = 跟随 */
    static final int FOREIGN_COMMAND_FOLLOW = 1;
}
