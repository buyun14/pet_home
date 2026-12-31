package com.github.yzqdev.pethome.platform;

import com.github.yzqdev.pethome.registry.*;
import com.github.yzqdev.pethome.server.block.*;
import com.github.yzqdev.pethome.server.entity.*;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** 通过既有注册句柄取值，避免提前解析或在 Tick 中按字符串查询注册表。 */
final class FabricRegistry implements PlatformRegistry {
    @Override public BlockEntityType<DrumBlockEntity> drumBlockEntity() { return PHTileEntityRegistry.DRUM; }
    @Override public BlockEntityType<PetBedBlockEntity> petBedBlockEntity() { return PHTileEntityRegistry.PET_BED; }
    @Override public BlockEntityType<WaywardLanternBlockEntity> waywardLanternBlockEntity() { return PHTileEntityRegistry.WAYWARD_LANTERN; }
    @Override public DataComponentType<Boolean> releaseMode() { return PHDataComponents.RELEASE_MODE; }
    @Override public DataComponentType<CompoundTag> boundPet() { return PHDataComponents.BOUND_PET; }
    @Override public DataComponentType<CompoundTag> entityHolder() { return PHDataComponents.ENTITY_HOLDER; }
    @Override public EntityType<ChainLightningEntity> chainLightningEntity() { return PHEntityRegistry.CHAIN_LIGHTNING; }
    @Override public EntityType<FeatherEntity> featherEntity() { return PHEntityRegistry.FEATHER; }
    @Override public EntityType<FollowingJukeboxEntity> followingJukeboxEntity() { return PHEntityRegistry.FOLLOWING_JUKEBOX; }
    @Override public EntityType<GiantBubbleEntity> giantBubbleEntity() { return PHEntityRegistry.GIANT_BUBBLE; }
    @Override public EntityType<HighlightedBlockEntity> highlightedBlockEntity() { return PHEntityRegistry.HIGHLIGHTED_BLOCK; }
    @Override public EntityType<NetEntity> netEntity() { return PHEntityRegistry.NET_ENTITY; }
    @Override public EntityType<PsychicWallEntity> psychicWallEntity() { return PHEntityRegistry.PSYCHIC_WALL; }
    @Override public EntityType<RecallBallEntity> recallBallEntity() { return PHEntityRegistry.RECALL_BALL; }
    @Override public Holder<MobEffect> drunkEffect() { return PHEffects.DRUNK; }
    @Override public Item collarTag() { return PHItemRegistry.COLLAR_TAG; }
    @Override public Item deedOfOwnership() { return PHItemRegistry.DEED_OF_OWNERSHIP; }
    @Override public Item filledNet() { return PHItemRegistry.NET_HAS_ITEM; }
    @Override public Item freedomBell() { return PHItemRegistry.FREEDOM_BELL; }
    @Override public Item netItem() { return PHItemRegistry.NET_ITEM; }
    @Override public Item petCompass() { return PHItemRegistry.PET_COMPASS; }
    @Override public Item rottenApple() { return PHItemRegistry.ROTTEN_APPLE; }
    @Override public Item sinisterCarrot() { return PHItemRegistry.SINISTER_CARROT; }
    @Override public SimpleParticleType blightParticle() { return PHParticleRegistry.BLIGHT; }
    @Override public SimpleParticleType deflectionShieldParticle() { return PHParticleRegistry.DEFLECTION_SHIELD; }
    @Override public SimpleParticleType giantPopParticle() { return PHParticleRegistry.GIANT_POP; }
    @Override public SimpleParticleType intimidationParticle() { return PHParticleRegistry.INTIMIDATION; }
    @Override public SimpleParticleType lanternBugsParticle() { return PHParticleRegistry.LANTERN_BUGS; }
    @Override public SimpleParticleType magnetParticle() { return PHParticleRegistry.MAGNET; }
    @Override public SimpleParticleType psychicWallParticle() { return PHParticleRegistry.PSYCHIC_WALL; }
    @Override public SimpleParticleType questionMarkParticle() { return PHParticleRegistry.QUESTION_MARK_PARTICLE_TYPE; }
    @Override public SimpleParticleType simpleBubbleParticle() { return PHParticleRegistry.SIMPLE_BUBBLE; }
    @Override public SimpleParticleType sniffParticle() { return PHParticleRegistry.SNIFF; }
    @Override public SimpleParticleType vampireParticle() { return PHParticleRegistry.VAMPIRE; }
    @Override public SimpleParticleType zzzParticle() { return PHParticleRegistry.ZZZ; }
    @Override public SoundEvent blazingProtectionSound() { return PHSoundRegistry.BLAZING_PROTECTION; }
    @Override public SoundEvent chainLightningSound() { return PHSoundRegistry.CHAIN_LIGHTNING; }
    @Override public SoundEvent collarTagSound() { return PHSoundRegistry.COLLAR_TAG; }
    @Override public SoundEvent drumSound() { return PHSoundRegistry.DRUM; }
    @Override public SoundEvent giantBubbleInflateSound() { return PHSoundRegistry.GIANT_BUBBLE_INFLATE; }
    @Override public SoundEvent giantBubblePopSound() { return PHSoundRegistry.GIANT_BUBBLE_POP; }
    @Override public SoundEvent magnetLoopSound() { return PHSoundRegistry.MAGNET_LOOP; }
    @Override public SoundEvent psychicWallDeflectSound() { return PHSoundRegistry.PSYCHIC_WALL_DEFLECT; }
    @Override public SoundEvent psychicWallSound() { return PHSoundRegistry.PSYCHIC_WALL; }
    @Override public Activity axolotlFollow() { return PHActivityRegistry.AXOLOTL_FOLLOW; }
    @Override public Activity axolotlStay() { return PHActivityRegistry.AXOLOTL_STAY; }
    @Override public Activity frogFollow() { return PHActivityRegistry.FROG_FOLLOW; }
    @Override public Activity frogStay() { return PHActivityRegistry.FROG_STAY; }
    @Override public Item deflectionShield() { return PHItemRegistry.DEFLECTION_SHIELD; }
    @Override public Item featherOnAStick() { return PHItemRegistry.FEATHER_ON_A_STICK; }
    @Override public Item magnet() { return PHItemRegistry.MAGNET; }
}
