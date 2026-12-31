package com.github.yzqdev.pethome.enchantment.tick;

import com.github.yzqdev.pethome.enchantment.PetEnchantCache;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.ArrayList;
import java.util.List;

/** 从已解析的附魔构建固定顺序的执行清单。清单不引用实体，也不写入存档。 */
public final class PetTickPlan {
    @FunctionalInterface
    private interface Effect {
        void tick(Mob pet, int level);
    }

    private record Binding(ResourceKey<Enchantment> key, Effect effect) {}
    private record Active(Effect effect, int level) {}

    private static final Binding[] ORDER = {
            new Binding(PHEnchantments.BLAZING_PROTECTION, SurvivalEffects::rechargeShield),
            new Binding(PHEnchantments.IMMUNITY_FRAME, SurvivalEffects::immunity),
            new Binding(PHEnchantments.POISON_RESISTANCE, SurvivalEffects::resistPoison),
            new Binding(PHEnchantments.AMPHIBIOUS, SurvivalEffects::amphibious),
            new Binding(PHEnchantments.HEALING_AURA, SurvivalEffects::healingAura),
            new Binding(PHEnchantments.NIGHT_VISION, UtilityEffects::nightVision),
            new Binding(PHEnchantments.VOID_CLOUD, UtilityEffects::voidCloud),
            new Binding(PHEnchantments.ORE_SCENTING, UtilityEffects::oreScenting),
            new Binding(PHEnchantments.LINKED_INVENTORY, UtilityEffects::linkedInventory),
            new Binding(PHEnchantments.INSIGHT, UtilityEffects::insight),
            new Binding(PHEnchantments.DISC_JOCKEY, UtilityEffects::discJockey),
            new Binding(PHEnchantments.SonicBoom, CombatEffects::sonicBoom),
            new Binding(PHEnchantments.SHADOW_HANDS, CombatEffects::shadowHands),
            new Binding(PHEnchantments.REJUVENATION, CombatEffects::rejuvenation),
            new Binding(PHEnchantments.BLIGHT_CURSE, ControlEffects::blight),
            new Binding(PHEnchantments.INFAMY_CURSE, ControlEffects::infamy),
            new Binding(PHEnchantments.INTIMIDATION, ControlEffects::intimidation),
            new Binding(PHEnchantments.SHEPHERD, ControlEffects::shepherd),
            new Binding(PHEnchantments.PSYCHIC_WALL, ControlEffects::psychicWall),
            new Binding(PHEnchantments.MAGNETIC, ControlEffects::magnetic)
    };
    private static final PetTickPlan PASSIVE = new PetTickPlan(new Active[0]);

    private final Active[] active;

    private PetTickPlan(Active[] active) {
        this.active = active;
    }

    public static PetTickPlan compile(PetEnchantCache cache) {
        List<Active> active = new ArrayList<>();
        for (Binding binding : ORDER) {
            int level = cache.level(binding.key());
            if (level > 0) active.add(new Active(binding.effect(), level));
        }
        return active.isEmpty() ? PASSIVE : new PetTickPlan(active.toArray(Active[]::new));
    }

    public void tick(Mob pet) {
        for (Active entry : active) entry.effect().tick(pet, entry.level());
    }
}
