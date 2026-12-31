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
final class NeoForgeRegistry implements PlatformRegistry {
    @Override public BlockEntityType<DrumBlockEntity> drumBlockEntity() { return PHTileEntityRegistry.DRUM.get(); }
    @Override public BlockEntityType<PetBedBlockEntity> petBedBlockEntity() { return PHTileEntityRegistry.PET_BED.get(); }
    @Override public BlockEntityType<WaywardLanternBlockEntity> waywardLanternBlockEntity() { return PHTileEntityRegistry.WAYWARD_LANTERN.get(); }
    @Override public DataComponentType<Boolean> releaseMode() { return PHDataComponents.RELEASE_MODE.get(); }
    @Override public DataComponentType<CompoundTag> boundPet() { return PHDataComponents.BOUND_PET.get(); }
    @Override public DataComponentType<CompoundTag> entityHolder() { return PHDataComponents.ENTITY_HOLDER.get(); }
    @Override public EntityType<ChainLightningEntity> chainLightningEntity() { return PHEntityRegistry.CHAIN_LIGHTNING.get(); }
    @Override public EntityType<FeatherEntity> featherEntity() { return PHEntityRegistry.FEATHER.get(); }
    @Override public EntityType<FollowingJukeboxEntity> followingJukeboxEntity() { return PHEntityRegistry.FOLLOWING_JUKEBOX.get(); }
    @Override public EntityType<GiantBubbleEntity> giantBubbleEntity() { return PHEntityRegistry.GIANT_BUBBLE.get(); }
    @Override public EntityType<HighlightedBlockEntity> highlightedBlockEntity() { return PHEntityRegistry.HIGHLIGHTED_BLOCK.get(); }
    @Override public EntityType<NetEntity> netEntity() { return PHEntityRegistry.NET_ENTITY.get(); }
    @Override public EntityType<PsychicWallEntity> psychicWallEntity() { return PHEntityRegistry.PSYCHIC_WALL.get(); }
    @Override public EntityType<RecallBallEntity> recallBallEntity() { return PHEntityRegistry.RECALL_BALL.get(); }
    @Override public Holder<MobEffect> drunkEffect() { return PHEffects.DRUNK; }
    @Override public Item collarTag() { return PHItemRegistry.COLLAR_TAG.get(); }
    @Override public Item deedOfOwnership() { return PHItemRegistry.DEED_OF_OWNERSHIP.get(); }
    @Override public Item filledNet() { return PHItemRegistry.NET_HAS_ITEM.get(); }
    @Override public Item freedomBell() { return PHItemRegistry.FREEDOM_BELL.get(); }
    @Override public Item netItem() { return PHItemRegistry.NET_ITEM.get(); }
    @Override public Item petCompass() { return PHItemRegistry.PET_COMPASS.get(); }
    @Override public Item rottenApple() { return PHItemRegistry.ROTTEN_APPLE.get(); }
    @Override public Item sinisterCarrot() { return PHItemRegistry.SINISTER_CARROT.get(); }
    @Override public SimpleParticleType blightParticle() { return PHParticleRegistry.BLIGHT.get(); }
    @Override public SimpleParticleType deflectionShieldParticle() { return PHParticleRegistry.DEFLECTION_SHIELD.get(); }
    @Override public SimpleParticleType giantPopParticle() { return PHParticleRegistry.GIANT_POP.get(); }
    @Override public SimpleParticleType intimidationParticle() { return PHParticleRegistry.INTIMIDATION.get(); }
    @Override public SimpleParticleType lanternBugsParticle() { return PHParticleRegistry.LANTERN_BUGS.get(); }
    @Override public SimpleParticleType magnetParticle() { return PHParticleRegistry.MAGNET.get(); }
    @Override public SimpleParticleType psychicWallParticle() { return PHParticleRegistry.PSYCHIC_WALL.get(); }
    @Override public SimpleParticleType questionMarkParticle() { return PHParticleRegistry.QUESTION_MARK_PARTICLE_TYPE.get(); }
    @Override public SimpleParticleType simpleBubbleParticle() { return PHParticleRegistry.SIMPLE_BUBBLE.get(); }
    @Override public SimpleParticleType sniffParticle() { return PHParticleRegistry.SNIFF.get(); }
    @Override public SimpleParticleType vampireParticle() { return PHParticleRegistry.VAMPIRE.get(); }
    @Override public SimpleParticleType zzzParticle() { return PHParticleRegistry.ZZZ.get(); }
    @Override public SoundEvent blazingProtectionSound() { return PHSoundRegistry.BLAZING_PROTECTION.get(); }
    @Override public SoundEvent chainLightningSound() { return PHSoundRegistry.CHAIN_LIGHTNING.get(); }
    @Override public SoundEvent collarTagSound() { return PHSoundRegistry.COLLAR_TAG.get(); }
    @Override public SoundEvent drumSound() { return PHSoundRegistry.DRUM.get(); }
    @Override public SoundEvent giantBubbleInflateSound() { return PHSoundRegistry.GIANT_BUBBLE_INFLATE.get(); }
    @Override public SoundEvent giantBubblePopSound() { return PHSoundRegistry.GIANT_BUBBLE_POP.get(); }
    @Override public SoundEvent magnetLoopSound() { return PHSoundRegistry.MAGNET_LOOP.get(); }
    @Override public SoundEvent psychicWallDeflectSound() { return PHSoundRegistry.PSYCHIC_WALL_DEFLECT.get(); }
    @Override public SoundEvent psychicWallSound() { return PHSoundRegistry.PSYCHIC_WALL.get(); }
    @Override public Activity axolotlFollow() { return PHActivityRegistry.AXOLOTL_FOLLOW.get(); }
    @Override public Activity axolotlStay() { return PHActivityRegistry.AXOLOTL_STAY.get(); }
    @Override public Activity frogFollow() { return PHActivityRegistry.FROG_FOLLOW.get(); }
    @Override public Activity frogStay() { return PHActivityRegistry.FROG_STAY.get(); }
    @Override public Item deflectionShield() { return PHItemRegistry.DEFLECTION_SHIELD.get(); }
    @Override public Item featherOnAStick() { return PHItemRegistry.FEATHER_ON_A_STICK.get(); }
    @Override public Item magnet() { return PHItemRegistry.MAGNET.get(); }
}
