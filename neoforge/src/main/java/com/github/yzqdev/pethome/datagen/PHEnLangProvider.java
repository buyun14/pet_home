package com.github.yzqdev.pethome.datagen;

import com.github.yzqdev.pethome.lang.LangDefinition;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.registry.PHItemRegistry;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.common.data.LanguageProvider;

public class PHEnLangProvider extends LanguageProvider {
    public PHEnLangProvider(PackOutput output, String modid, String locale) {
        super(output, modid, locale);
    }

    @Override
    protected void addTranslations() {
        add("tag.item.pet_home.collar_tag_key", "Collar Tags");
        add("tag.item.pet_home.pet_beds", "Pet Beds");
        add("tag.item.pet_home.tame_frogs_with", "Frog Taming Items");
        add(LangDefinition.message("pet_compass.refresh"), "Refresh");
        add(LangDefinition.message("pet_compass.filter_all"), "All");
        add(LangDefinition.message("pet_compass.filter_follow"), "Follow");
        add(LangDefinition.message("pet_compass.filter_home"), "Homed");
        add(LangDefinition.message("pet_compass.filter_lost"), "Lost");
        add(LangDefinition.message("pet_compass.filter_stored"), "Stored");
        add(LangDefinition.message("pet_compass.filter_dead"), "Fallen");
        add(LangDefinition.message("pet_compass.filter_empty"), "No pets match this filter");
        add(LangDefinition.message("pet_compass.button_track"), "Track");
        add(LangDefinition.message("pet_compass.button_untrack"), "Untrack");
        add(LangDefinition.message("pet_compass.button_rescue"), "Prioritize");
        add(LangDefinition.message("pet_compass.button_resume"), "Resume");
        add(LangDefinition.message("pet_compass.button_pause_rescue"), "Pause");
        add(LangDefinition.message("pet_compass.rescue_requested"), "%s has priority. Lantern requirements still apply.");
        add(LangDefinition.message("pet_compass.rescue_paused"), "Lantern rescue paused for %s");
        add(LangDefinition.message("pet_compass.home"), "Home  %s   %s");
        add(LangDefinition.message("pet_compass.bed_missing"), "Bed removed  %s   %s");
        add(LangDefinition.message("pet_compass.last_command"), "Last order  ");
        add(LangDefinition.message("pet_compass.lost_waiting"), "Lost · Return to your lantern near the pet bed");
        add(LangDefinition.message("pet_compass.lost_dimension"), "Lost · Cross-dimension rescue is off");
        add(LangDefinition.message("pet_compass.lost_unbound"), "Lost · Sneak-use your lantern with an empty hand");
        add(LangDefinition.message("pet_compass.lost_retry"), "Lost · Retry in about %s s");
        add(LangDefinition.message("pet_compass.lost_searching"), "Lost · Lantern searching");
        add(LangDefinition.message("pet_compass.lost_paused"), "Lost · Rescue paused");
        add(LangDefinition.message("lantern.claimed"), "Lantern claimed. Only your pets can be rescued.");
        add(LangDefinition.message("lantern.unclaimed"), "Unclaimed lantern. Sneak-use with an empty hand to claim it.");
        add(LangDefinition.message("lantern.private"), "This lantern belongs to another player");
        add(LangDefinition.message("lantern.paused"), "Lantern paused. Check redstone power and nearby chunks.");
        add(LangDefinition.message("lantern.ready"), "Lantern active for nearby beds. Sneak-use with an empty hand to rescue pets without a bed.");
        add(LangDefinition.message("lantern.manual"), "Looking for lost pets without a bed. Stay near the lantern.");
        add(LangDefinition.message("lantern.idle"), "Lantern active. No lost pets.");
        add(LangDefinition.message("lantern.unsafe"), "No safe landing for %s. Rescue will retry later.");
        add(LangDefinition.message("whistle_lost"), "Missing followers? Check your compass or return to a Wayward Lantern.");
        add(LangDefinition.message("pet_compass.unsafe"), "No safe landing nearby. Teleport cancelled.");
        add("config.pet_home.recall.whistleRange", "Whistle range");
        add("config.pet_home.recall.whistleRange.tooltip", "Gather followers in this dimension within this many blocks. Set to 0 for unlimited range.");
        add("config.pet_home.recall.whistleLoadChunks", "Remote whistle");
        add("config.pet_home.recall.whistleLoadChunks.tooltip", "Allow the whistle to load lost followers. A range of 0 also allows other dimensions.");
        add("config.pet_home.recall.lanternRadius", "Bed coverage");
        add("config.pet_home.recall.lanternRadius.tooltip", "Rescue lost pets bound to a bed within this many blocks of your lantern.");
        add("config.pet_home.recall.lanternOwnerRange", "Owner distance");
        add("config.pet_home.recall.lanternOwnerRange.tooltip", "Your lantern works only when you are within this many blocks.");
        add("config.pet_home.recall.lanternDelaySeconds", "Arrival delay (s)");
        add("config.pet_home.recall.lanternDelaySeconds.tooltip", "Seconds to stay nearby before automatic rescue begins.");
        add("config.pet_home.recall.lanternCrossDimension", "Cross-world rescue");
        add("config.pet_home.recall.lanternCrossDimension.tooltip", "Allow private lanterns to rescue lost pets from other dimensions.");
        add("config.pet_home.recall.recallConcurrency", "Concurrent recalls");
        add("config.pet_home.recall.recallConcurrency.tooltip", "Server-wide limit on simultaneous recalls waiting for source chunks.");
        add("config.pet_home.recall.recallTransfersPerTick", "Moves per tick");
        add("config.pet_home.recall.recallTransfersPerTick.tooltip", "Maximum pet recall transfers per server tick.");
        add("config.pet_home.recall.homeWanderRadius", "Home radius");
        add("config.pet_home.recall.homeWanderRadius.tooltip", "Wandering pets try to walk back to a loaded bed outside this radius. Set to 0 to disable.");
        add("config.pet_home.recall.presets", "Recall presets");
        add("config.pet_home.recall.convenient", "Convenient");
        add("config.pet_home.recall.convenient.tooltip", "Teleport both ways · Global whistle & rescue · Respawn");
        add("config.pet_home.recall.survival", "Survival");
        add("config.pet_home.recall.survival.tooltip", "Locate only · 128 blocks · Global rescue · Respawn");
        add("config.pet_home.recall.hardcore", "Hardcore");
        add("config.pet_home.recall.hardcore.tooltip", "Locate only · 32 blocks · Local rescue · No respawn");
        add(LangDefinition.TOOLTIPS_SUBSTITUTE_FEATHER_DESC, "Lead your pet to the bobber to guide it onto a bed or another spot.");
        add(LangDefinition.TOOLTIPS_SUBSTITUTE_ROTTEN_APPLE_DESC, "Turns your horse or an unowned horse into a zombie horse.");
        add(LangDefinition.TOOLTIPS_SUBSTITUTE_SINISTER_CARROT_DESC, "Turns your rabbit into a killer bunny or a zombie horse into a skeleton horse. Only owners can convert owned pets.");
        add(LangDefinition.TOOLTIPS_WAYWARD_LANTERN_DESC, "[Return home to rescue lost pets bound to nearby beds. Sneak-use with an empty hand for pets without a bed. Redstone pauses rescue.]");
        add(LangDefinition.TOOLTIPS_DRUM_DESC, "Right-click to cycle commands for your pets within 32 blocks. Also works with redstone.");
        add(LangDefinition.TOOLTIPS_SUBSTITUTE_COLLAR_DESC, "Right-click your pet to equip the collar.");
        add(LangDefinition.TOOLTIPS_SUBSTITUTE_PET_BED_DESC, "Guide your pet onto the bed to set its respawn point for the morning after it dies.");
        add(LangDefinition.ITEM_GROUP, "Pet Home");
        add(LangDefinition.ITEM_COLLAR_TAG, "Collar Tag");
        add(LangDefinition.ITEM_ROTTEN_APPLE, "Rotten Apple");
        add(LangDefinition.ITEM_SINISTER_CARROT, "Sinister Carrot");
        add(LangDefinition.ITEM_DEFLECTION_SHIELD, "Deflection Shield Model");
        add(LangDefinition.ITEM_MAGNET, "Magnet Model");
        add(LangDefinition.ITEM_FEATHER_ON_A_STICK, "Feather on a Stick");
        add(LangDefinition.ITEM_DEED_OF_OWNERSHIP, "Pet Contract");
        add(LangDefinition.ITEM_DEED_OF_OWNERSHIP_DESC, "Use on your pet, then give the contract to the new owner to use on the same pet.");
        add(LangDefinition.ITEM_DEED_OF_OWNERSHIP_DESC2, "To set a pet free, use the Freedom Bell.");
        add(LangDefinition.ITEM_DEED_OF_OWNERSHIP_BOUND, "Bound to: %s");
        add(LangDefinition.ITEM_PET_COMPASS, "Pet Compass");
        add(LangDefinition.TOOLTIP_PET_COMPASS_DESC, "Right-click to view your pets.");
        add(LangDefinition.ITEM_WHISTLE, "Pet Whistle");
        add(LangDefinition.TOOLTIP_WHISTLE_DESC, "[Gather following pets. Staying and wandering pets are left in place.]");
        add(LangDefinition.ITEM_FREEDOM_BELL, "Freedom Bell");
        add(LangDefinition.TOOLTIP_FREEDOM_BELL_DESC, "Use twice on your pet to set it free.");
        add(LangDefinition.message("whistle_summary"), "Followers called (including queued recalls): %s");
        add(LangDefinition.message("whistle_none"), "No following pets in range");
        add(LangDefinition.message("pet_compass.title"), "Pet Compass");
        add(LangDefinition.message("pet_compass.empty"), "No trackable pets yet");
        add(LangDefinition.message("pet_compass.position"), "Position: ");
        add(LangDefinition.message("pet_compass.last_known_pos"), "Last known: ");
        add(LangDefinition.message("pet_compass.distance"), "Distance: %s m");
        add(LangDefinition.message("pet_compass.status_loaded"), "Status: loaded");
        add(LangDefinition.message("pet_compass.status_not_loaded"), "Status: not loaded");
        add(LangDefinition.message("pet_compass.status_in_ball"), "In a Recall Orb (right-click to open)");
        add(LangDefinition.message("pet_compass.status_in_net"), "In a Capture Ball (use on a block to release)");
        add(LangDefinition.message("pet_compass.status_wrong_dim"), "Status: in another dimension");
        add(LangDefinition.message("pet_compass.status_dead"), "Status: dead, waiting for pet bed respawn");
        add(LangDefinition.message("pet_compass.button_tp"), "Go to pet");
        add(LangDefinition.message("pet_compass.button_recall"), "Recall");
        add(LangDefinition.message("pet_compass.button_forget"), "Remove");
        add(LangDefinition.message("pet_compass.button_confirm_forget"), "Confirm?");
        add(LangDefinition.message("pet_compass.status_stale"), "Status: record is stale");
        add(LangDefinition.message("pet_compass.forgotten"), "Removed the entry from the pet compass");
        add(LangDefinition.message("pet_compass.disabled"), "The pet compass is disabled in the config");
    add(LangDefinition.message("pet_compass.dim_label"), "Dimension: ");
    add(LangDefinition.message("pet_compass.health"), "HP: %s/%s");
    add(LangDefinition.message("pet_compass.cmd_0"), "Wandering");
    add(LangDefinition.message("pet_compass.cmd_1"), "Staying");
    add(LangDefinition.message("pet_compass.cmd_2"), "Following");
        add(LangDefinition.message("pet_compass.not_loaded_confirm"), "Pet not loaded. Teleporting to its last known location.");
        add(LangDefinition.message("pet_compass.dead_wait_respawn"), "This pet has died and is waiting to respawn at its pet bed");
        add(LangDefinition.message("pet_compass.recall_started"), "Searching for the pet, please wait...");
        add(LangDefinition.message("pet_compass.recall_failed"), "Could not find the pet, please try again later");
        add(LangDefinition.message("pet_compass.teleported"), "Teleported to your pet");
        add(LangDefinition.message("pet_compass.recalled"), "%s has been recalled to you");
        add(LangDefinition.message("pet_compass.ball_recalled"), "The Recall Orb containing %s is here. Right-click to open it.");
        add(LangDefinition.BLOCK_PET_BED_WHITE, "White Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_ORANGE, "Orange Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_MAGENTA, "Magenta Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_LIGHT_BLUE, "Light Blue Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_YELLOW, "Yellow Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_LIME, "Lime Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_PINK, "Pink Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_GRAY, "Gray Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_LIGHT_GRAY, "Light Gray Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_CYAN, "Cyan Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_PURPLE, "Purple Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_BLUE, "Blue Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_BROWN, "Brown Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_GREEN, "Green Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_RED, "Red Pet Bed");
        add(LangDefinition.BLOCK_PET_BED_BLACK, "Black Pet Bed");
        add(LangDefinition.BLOCK_DRUM, "Command Drum");
        add(LangDefinition.BLOCK_WAYWARD_LANTERN, "Wayward Lantern");
        // 26.1：registerItem 注册的 BlockItem 使用 item.* 翻译键，需与方块名保持一致
        add(LangDefinition.ITEM_DRUM, "Command Drum");
        add(LangDefinition.ITEM_WAYWARD_LANTERN, "Wayward Lantern");
        add(LangDefinition.ITEM_PET_BED_WHITE, "White Pet Bed");
        add(LangDefinition.ITEM_PET_BED_ORANGE, "Orange Pet Bed");
        add(LangDefinition.ITEM_PET_BED_MAGENTA, "Magenta Pet Bed");
        add(LangDefinition.ITEM_PET_BED_LIGHT_BLUE, "Light Blue Pet Bed");
        add(LangDefinition.ITEM_PET_BED_YELLOW, "Yellow Pet Bed");
        add(LangDefinition.ITEM_PET_BED_LIME, "Lime Pet Bed");
        add(LangDefinition.ITEM_PET_BED_PINK, "Pink Pet Bed");
        add(LangDefinition.ITEM_PET_BED_GRAY, "Gray Pet Bed");
        add(LangDefinition.ITEM_PET_BED_LIGHT_GRAY, "Light Gray Pet Bed");
        add(LangDefinition.ITEM_PET_BED_CYAN, "Cyan Pet Bed");
        add(LangDefinition.ITEM_PET_BED_PURPLE, "Purple Pet Bed");
        add(LangDefinition.ITEM_PET_BED_BLUE, "Blue Pet Bed");
        add(LangDefinition.ITEM_PET_BED_BROWN, "Brown Pet Bed");
        add(LangDefinition.ITEM_PET_BED_GREEN, "Green Pet Bed");
        add(LangDefinition.ITEM_PET_BED_RED, "Red Pet Bed");
        add(LangDefinition.ITEM_PET_BED_BLACK, "Black Pet Bed");
        add(LangDefinition.MESSAGE_COMMAND_0, "%s is wandering");
        add(LangDefinition.MESSAGE_COMMAND_1, "%s is staying");
        add(LangDefinition.MESSAGE_COMMAND_2, "%s is following");
        add(LangDefinition.MESSAGE_DRUM_COMMAND_0, "Pets ordered to wander: %s");
        add(LangDefinition.MESSAGE_DRUM_COMMAND_1, "Pets ordered to stay: %s");
        add(LangDefinition.MESSAGE_DRUM_COMMAND_2, "Pets ordered to follow: %s");
        add(LangDefinition.MESSAGE_RESPAWN, "%s has respawned at its bed");
        add(LangDefinition.MESSAGE_REMOVE_RESPAWN, "Unlinked the bed for %s");
        add(LangDefinition.MESSAGE_GOODBYE, "%s will not respawn. Goodbye...");
        add(LangDefinition.MESSAGE_ENCHANTMENTS, "Enchantments:");
        add(LangDefinition.MESSAGE_SET_OWNER, "%s is now the owner of %s");
        add(LangDefinition.MESSAGE_DEED_BOUND, "Contract bound to %s");
        add(LangDefinition.MESSAGE_RELEASE_CONFIRM, "Use the Freedom Bell on %s again to confirm release");
        add(LangDefinition.MESSAGE_RELEASED, "Released %s");
        add(LangDefinition.MESSAGE_WAYWARD_LANTERN_RETURN, "%s returned safely and is staying put");
        add(LangDefinition.ENTITY_ANIMAL_TAMER, "Animal Tamer");
        add(LangDefinition.ENTITY_GIANT_BUBBLE, "Giant Bubble");
        add(LangDefinition.ENTITY_HIGHLIGHTED_BLOCK, "Highlighted Block");
        add(LangDefinition.ENTITY_NET_ENTITY, "Capture Ball in Flight");
        add(LangDefinition.ENTITY_CHAIN_LIGHTNING, "Lightning");
        add(LangDefinition.ENTITY_RECALL_BALL, "Recall Orb");
        add(LangDefinition.ENTITY_FEATHER, "Feather");
        add(LangDefinition.ENTITY_FOLLOWING_JUKEBOX, "Floating Jukebox");
        add(LangDefinition.ENTITY_PSYCHIC_WALL, "Psychic Wall");
        addEnchant(PHEnchantments.SonicBoom, "Sonic Boom", "Periodically knocks enemies back with a shock wave during combat.");
        addEnchant(PHEnchantments.HEALTH_BOOST, "Extra Health", "Increases maximum health by 10 per level.");
        addEnchant(PHEnchantments.FIREPROOF, "Fireproof", "Protects the pet from fire and lava.");
        addEnchant(PHEnchantments.IMMUNITY_FRAME, "Immunity Frame", "After a hit, the pet ignores further attacks from living attackers for 1 second plus 1 second per level.");
        addEnchant(PHEnchantments.DEFLECTION, "Deflecting", "Deflects incoming projectiles.");
        addEnchant(PHEnchantments.POISON_RESISTANCE, "Poison Resistance", "Continuously clears Poison from the pet.");
        addEnchant(PHEnchantments.CHAIN_LIGHTNING, "Chain Lightning", "Attacks call down lightning that jumps between enemies. Higher levels add more jumps.");
        addEnchant(PHEnchantments.SPEEDSTER, "Speedster", "Increases the pet's movement speed.");
        addEnchant(PHEnchantments.FROST_FANG, "Frost Fang", "Freezes enemies on hit.");
        addEnchant(PHEnchantments.MAGNETIC, "Magnetic", "Pulls enemies toward the pet.");
        addEnchant(PHEnchantments.LINKED_INVENTORY, "Linked Inventory", "Tries to send items the pet picks up to its owner's inventory.");
        addEnchant(PHEnchantments.TOTAL_RECALL, "Total Recall", "If an attack would leave the pet at 2 health or less, it attempts to enter a recall orb.");
        addEnchant(PHEnchantments.HEALTH_SIPHON, "Health Siphon", "Transfers damage from living attackers to the owner if the owner is alive and less than 100 blocks away.");
        addEnchant(PHEnchantments.BUBBLING, "Bubbling", "Traps a target on the ground, in water or in lava in a floating bubble for 2 seconds plus 2 seconds per level.");
        addEnchant(PHEnchantments.SHEPHERD, "Herding", "Attracts wild animals to follow the pet, up to 3 more per level.");
        addEnchant(PHEnchantments.AMPHIBIOUS, "Amphibious", "Lets the pet breathe on land and underwater, reduces automatic surfacing and helps some aquatic pets move faster on land.");
        addEnchant(PHEnchantments.VAMPIRE, "Vampire's Familiar", "Heals the pet for 50%% of attack damage per level, with a minimum of 1 and a maximum of 10 health per hit.");
        addEnchant(PHEnchantments.VOID_CLOUD, "Void Cloud", "A cloud tries to lift the pet when it falls more than 3 blocks outside water.");
        addEnchant(PHEnchantments.INFAMY_CURSE, "Curse of Infamy", "About every 20 seconds, the nearest eligible hostile mob targets the pet.");
        addEnchant(PHEnchantments.SHADOW_HANDS, "Shadow Hands", "Summons shadow hands to strike enemies. Higher levels add more hands and make them attack faster.");
        addEnchant(PHEnchantments.DEFUSAL, "Defusal", "Prevents explosions within 10 blocks per level.");
        addEnchant(PHEnchantments.WARPING_BITE, "Warping Bite", "Teleports enemies to a random location on hit.");
        addEnchant(PHEnchantments.ORE_SCENTING, "Ore Scenting", "Marks nearby ores. Higher levels increase the search radius.");
        addEnchant(PHEnchantments.GLUTTONOUS, "Gluttonous", "Feed your injured pet any food to heal it. Conversion items take priority on matching targets.");
        addEnchant(PHEnchantments.PSYCHIC_WALL, "Psychic Wall", "Summons a temporary barrier in combat. Higher levels make it larger and longer lasting.");
        addEnchant(PHEnchantments.INTIMIDATION, "Intimidation", "Scares away nearby hostile mobs.");
        addEnchant(PHEnchantments.BLIGHT_CURSE, "Curse of Blight", "About every 10 seconds, the pet may destroy nearby plants or degrade soil, affecting up to 3 blocks.");
        addEnchant(PHEnchantments.TETHERED_TELEPORT, "Tethered Teleport", "Nearby pets set to Follow can teleport with their owner, even across dimensions.");
        addEnchant(PHEnchantments.IMMATURITY_CURSE, "Curse of Immaturity", "Keeps pets that can grow up in their baby form.");
        addEnchant(PHEnchantments.BLAZING_PROTECTION, "Blazing Shield", "Stores 2 rechargeable shield charges per level. Each charge blocks one attack from a living attacker and can knock them back and set them on fire.");
        addEnchant(PHEnchantments.HEALING_AURA, "Healing Aura", "Occasionally grants Regeneration to the owner and nearby pets.");
        addEnchant(PHEnchantments.XP_Transfer, "XP Transfer", "Collects nearby experience orbs and passes the experience to the owner.");
        addEnchant(PHEnchantments.REJUVENATION, "Rejuvenation", "Absorbs nearby experience orbs to heal when injured.");
        addEnchant(PHEnchantments.SHARE, "Share", "When the pet is hit with at least two enemies nearby, each takes 30%% of the original damage. The pet still takes the hit.");
        addEnchant(PHEnchantments.NIGHT_VISION, "Night Vision", "Grants the owner 5 minutes of Night Vision when within about 3 blocks of the pet and without Night Vision.");
        addEnchant(PHEnchantments.INSIGHT, "Insight", "Highlights nearby hostile mobs in the dark.");
        addEnchant(PHEnchantments.CHAOS, "Chaos Mind", "Confuses attackers for 6 seconds. They may turn on nearby mobs.");
        addEnchant(PHEnchantments.PARALYSIS, "Paralysis", "Inflicts Slowness, Mining Fatigue and Weakness on the attacker for 1 second per level.");
        addEnchant(PHEnchantments.TOUGH, "Tough", "Increases armor and knockback resistance.");
        addEnchant(PHEnchantments.VIOLENT, "Violent", "Attacks randomly inflict harmful effects, ignite the target or deal extra damage, with a small chance of a lethal hit.");
        // 3 enchantments backported from 1.20.1
        addEnchant(PHEnchantments.CHARISMA, "Charismatic", "Villagers offer the owner better prices.");
        addEnchant(PHEnchantments.DISC_JOCKEY, "Disc Jockey", "A floating jukebox follows the pet and plays music discs.");
        addEnchant(PHEnchantments.MUFFLED, "Muffled", "Dampens the sounds and vibrations of the pet's footsteps.");
        add(LangDefinition.SOUND_SUBTITLE_COLLAR_TAG, "Collar equipped");
        add(LangDefinition.SOUND_SUBTITLE_MAGNET_LOOP, "Magnet buzzes");
        add(LangDefinition.SOUND_SUBTITLE_CHAIN_LIGHTNING, "Lightning zaps");
        add(LangDefinition.SOUND_SUBTITLE_GIANT_BUBBLE_INFLATE, "Giant Bubble inflates");
        add(LangDefinition.SOUND_SUBTITLE_GIANT_BUBBLE_POP, "Giant Bubble pops");
        add(LangDefinition.SOUND_SUBTITLE_PET_BED_USES, "Pet bed linked");
        add(LangDefinition.SOUND_SUBTITLE_DRUM, "Command Drum beats");
        add(LangDefinition.SOUND_SUBTITLE_PSYCHIC_WALL, "Psychic Wall hums");
        add(LangDefinition.SOUND_SUBTITLE_PSYCHIC_WALL_DEFLECT, "Psychic wall deflects an attack");
        add(LangDefinition.SOUND_SUBTITLE_BLAZING_PROTECTION, "Blazing Shield blocks an attack");
        add(LangDefinition.NOTIF_FRIENDLY_FIRE_PROTECTED, "The %s is protected. Crouch to bypass.");

        add(LangDefinition.JADE_COLLAR_TAG, "Pet Home Info");
        add(LangDefinition.animal_tamer_villager_conf, "Animal Tamer");
        add(LangDefinition.protectChildren_conf_tooltip, "Whether to protect juvenile creatures");
        add(LangDefinition.displayHitWarning_conf_tooltip, "Whether to display protection warnings");
        add(LangDefinition.rotten_apple_conf, "Rotten Apples");
        add(LangDefinition.rotten_apple_conf_tooltip, "Dropped apples may turn into rotten apples when they despawn.");
        add(LangDefinition.sinister_carrot_loot_chance_conf_tooltip, "Chance of finding a Sinister Carrot in woodland mansion chests.");
        add(LangDefinition.sinister_carrot_loot_chance_conf, "Sinister Carrot Chance");
        add(LangDefinition.petstore_village_weight_conf_tooltip, "Sets how often pet shops appear in villages. Set to 0 to disable. Rejoin the world to apply.");
        add(LangDefinition.petstore_village_weight_conf, "Pet Shop Weight");
        add(LangDefinition.protectChildren_conf, "Protect juvenile creatures");
        add(LangDefinition.respectTeamRules_conf, "Respect team rules");
        add(LangDefinition.respectTeamRules_conf_tooltip, "Use the team's friendly fire setting to determine whether teammates are protected.");
        add(LangDefinition.protectPetsFromOwner_conf_tooltip, "Owners cannot harm their pets");
        add(LangDefinition.protectPetsFromOwner_conf, "Owners cannot harm their pets");
        add(LangDefinition.displayHitWarning_conf, "Display protection warnings");
        add(LangDefinition.protectTeamMembers_conf_tooltip, "No damage between creatures in the same team");
        add(LangDefinition.protectTeamMembers_conf, "No damage between teammates");
        add(LangDefinition.protectPetsFromPets_conf_tooltip, "No damage between pets");
        add(LangDefinition.protectPetsFromPets_conf, "No damage between pets");
        add(LangDefinition.reflectDamage_conf, "Reflect damage");
        add(LangDefinition.reflectDamage_conf_tooltip, "Reflect damage (owner takes damage when attacking creatures)");
        add(LangDefinition.petCompassEnable_conf, "Pet Compass");
        add(LangDefinition.petCompassEnable_conf_tooltip, "Whether to enable the pet compass system");
        add(LangDefinition.teleportPlayerToPet_conf, "Teleport Player to Pet");
        add(LangDefinition.teleportPlayerToPet_conf_tooltip, "Whether to allow teleporting the player to the pet");
        add(LangDefinition.teleportPetToPlayer_conf, "Recall Pet");
        add(LangDefinition.teleportPetToPlayer_conf_tooltip, "Whether to allow recalling (teleporting) the pet to the player");
        add(LangDefinition.petInfoOverlay_conf, "Pet Info Panel");
        add(LangDefinition.petInfoOverlay_conf_tooltip, "Show the pet info panel at the top of the screen while looking at your own pet");
        add(LangDefinition.petInfoOverlayRequireShift_conf, "Require Sneak");
        add(LangDefinition.petInfoOverlayRequireShift_conf_tooltip, "Require holding the sneak key while looking at the pet to show the panel (off = just look at the pet)");
        add(LangDefinition.petInfoOverlayIgnoreJade_conf, "Show Even with Jade");
        add(LangDefinition.debugMode_conf, "Debug Logs");

    // —— 自研配置界面（client/gui）——
    add(LangDefinition.GUI_TITLE, "Pet Home Settings");
    add(LangDefinition.GUI_RESET, "Reset");
    add(LangDefinition.GUI_ON, "ON");
    add(LangDefinition.GUI_OFF, "OFF");
    add(LangDefinition.GUI_LIST_ADD, "+");
    add(LangDefinition.GUI_LIST_ELEMENT_INDEX, "%s:");
    add(LangDefinition.GUI_CAT_FRIENDLY_NAME, "Friendly Fire");
    add(LangDefinition.GUI_CAT_GENERAL_NAME, "General");
    add(LangDefinition.GUI_CAT_TAMEABLE_NAME, "Tameable Mobs");
    add(LangDefinition.GUI_CAT_LOOT_NAME, "Loot");
    add(LangDefinition.GUI_F_PROTECT_OWNER, "Protect Pets from Owner");
    add(LangDefinition.GUI_F_PROTECT_OWNER_DESC, "When on, the owner cannot hurt their own pets");
    add(LangDefinition.GUI_F_PROTECT_PETS, "No Damage Between Pets");
    add(LangDefinition.GUI_F_PROTECT_PETS_DESC, "When on, pets cannot hurt other pets");
    add(LangDefinition.GUI_F_PROTECT_CHILDREN, "Protect Baby Animals");
    add(LangDefinition.GUI_F_PROTECT_CHILDREN_DESC, "When on, baby animals cannot be hurt");
    add(LangDefinition.GUI_F_REFLECT_DAMAGE, "Reflect Damage");
    add(LangDefinition.GUI_F_REFLECT_DAMAGE_DESC, "When on, players attacking protected creatures take the damage back");
    add(LangDefinition.GUI_F_DISPLAY_WARNING, "Show Protection Message");
    add(
        LangDefinition.GUI_F_DISPLAY_WARNING_DESC,
        "When on, attacking a protected creature shows a chat message");
    add(LangDefinition.GUI_F_PROTECT_TEAM, "Protect Team Members");
    add(LangDefinition.GUI_F_PROTECT_TEAM_DESC, "When on, pets and players on the same team cannot hurt each other");
    add(LangDefinition.GUI_F_RESPECT_TEAM, "Respect Team Rules");
    add(
        LangDefinition.GUI_F_RESPECT_TEAM_DESC,
        "When on, protection follows the team's friendly fire setting: teams without friendly fire are protected");
    add(LangDefinition.GUI_F_CAN_HURT_PET_ITEMS, "Items That Can Hurt Pets");
    add(
        LangDefinition.GUI_F_CAN_HURT_PET_ITEMS_DESC,
        "These items can hurt pets without sneaking.");
    add(LangDefinition.GUI_F_CAN_HURT_ALL_ITEMS, "Protection-Bypassing Items");
    add(
        LangDefinition.GUI_F_CAN_HURT_ALL_ITEMS_DESC,
        "Items in this list bypass all mod protections and can hurt protected creatures");
    add(LangDefinition.GUI_F_NO_PROTECTION, "Unprotected Entities");
    add(LangDefinition.GUI_F_NO_PROTECTION_DESC, "Entities in this list receive no protection (e.g. piglins)");
    add(LangDefinition.GUI_F_EXTRA_PROTECTED, "Extra Protected Entities");
    add(
        LangDefinition.GUI_F_EXTRA_PROTECTED_DESC,
        "Non-pet entities in this list are protected like pets");
    add(LangDefinition.GUI_F_PLAYER_PROTECTED, "Player-Immune Entities");
    add(LangDefinition.GUI_F_PLAYER_PROTECTED_DESC, "Entities in this list cannot be hurt by players");
    add(LangDefinition.GUI_G_ROTTEN_APPLE, "Rotten Apples");
    add(
        LangDefinition.GUI_G_ROTTEN_APPLE_DESC,
        "Dropped apples may turn into rotten apples when they despawn.");
    add(LangDefinition.GUI_G_PET_BED_RESPAWN, "Pet Bed Respawns");
    add(
        LangDefinition.GUI_G_PET_BED_RESPAWN_DESC,
        "When on, pets respawn in their bound pet bed the next morning after dying");
    add(LangDefinition.GUI_G_RABBITS_RAVAGERS, "Rabbits Scare Ravagers");
    add(
        LangDefinition.GUI_G_RABBITS_RAVAGERS_DESC,
        "When on, rabbits scare ravagers like they used to");
    add(LangDefinition.GUI_G_TRINARY_COMMAND, "Pet Commands");
    add(
        LangDefinition.GUI_G_TRINARY_COMMAND_DESC,
        "When on, pets can be set to wander, stay or follow");
    add(LangDefinition.GUI_G_PETSTORE_WEIGHT, "Pet Store Weight");
    add(
        LangDefinition.GUI_G_PETSTORE_WEIGHT_DESC,
        "Sets how often pet shops appear in villages. Set to 0 to disable. Rejoin the world to apply.");
    add(LangDefinition.GUI_G_MOB_TAMABLE_ONLY, "Catch Tamable Only");
    add(LangDefinition.GUI_G_MOB_TAMABLE_ONLY_DESC, "When on, catchers can only catch tameable animals");
    add(LangDefinition.GUI_G_MOB_BLACKLIST, "Catcher Blacklist");
    add(
        LangDefinition.GUI_G_MOB_BLACKLIST_DESC,
        "Entities in this list cannot be caught");
    add(LangDefinition.GUI_G_PET_COMPASS_ENABLE, "Pet Compass");
    add(LangDefinition.GUI_G_PET_COMPASS_ENABLE_DESC, "Master switch for the pet compass system");
    add(LangDefinition.GUI_G_TELEPORT_PLAYER_TO_PET, "Teleport Player to Pet");
    add(
        LangDefinition.GUI_G_TELEPORT_PLAYER_TO_PET_DESC,
        "When on, the pet compass can teleport the player to the pet");
    add(LangDefinition.GUI_G_RECALL_PET_TO_PLAYER, "Recall Pet to Player");
    add(
        LangDefinition.GUI_G_RECALL_PET_TO_PLAYER_DESC,
        "When on, the pet compass can teleport (recall) the pet to the player");
    add(LangDefinition.GUI_G_PET_INFO_OVERLAY, "Pet Info Panel");
    add(
        LangDefinition.GUI_G_PET_INFO_OVERLAY_DESC,
        "When on, looking at your own pet shows an info panel at the top of the screen");
    add(LangDefinition.GUI_G_PET_INFO_OVERLAY_REQUIRE_SHIFT, "Require Sneak");
    add(
        LangDefinition.GUI_G_PET_INFO_OVERLAY_REQUIRE_SHIFT_DESC,
        "When on, the info panel only shows while sneaking and looking at the pet");
    add(LangDefinition.GUI_G_PET_INFO_OVERLAY_IGNORE_JADE, "Show Even with Jade");
    add(
        LangDefinition.GUI_G_PET_INFO_OVERLAY_IGNORE_JADE_DESC,
        "The panel hides by default when Jade is installed (its tooltip already shows pet info); enable to force it visible");
    add(LangDefinition.GUI_G_DEBUG_MODE, "Debug Logs");
    add(
        LangDefinition.GUI_G_DEBUG_MODE_DESC,
        "When on, prints debug logs for troubleshooting; keep off for normal play");
    add(LangDefinition.GUI_T_AXOLOTL, "Tameable Axolotls");
    add(
        LangDefinition.GUI_T_AXOLOTL_DESC,
        "Tame axolotls with tropical fish or a bucket of tropical fish.");
    add(LangDefinition.GUI_T_FOX, "Tameable Foxes");
    add(
        LangDefinition.GUI_T_FOX_DESC,
        "Breed foxes with sweet berries to raise tame kits.");
    add(LangDefinition.GUI_T_FROG, "Tameable Frogs");
    add(
        LangDefinition.GUI_T_FROG_DESC,
        "When on, frogs can be fully tamed with spider eyes");
    add(LangDefinition.GUI_T_HORSE, "Tameable Horses");
    add(
        LangDefinition.GUI_T_HORSE_DESC,
        "When on, horses, donkeys, llamas, etc. can be enchanted, use pet beds and other pet features");
    add(LangDefinition.GUI_T_RABBIT, "Tameable Rabbits");
    add(
        LangDefinition.GUI_T_RABBIT_DESC,
        "Tame rabbits with hay bales.");
        add(LangDefinition.debugMode_conf_tooltip, "Enable debug logs for troubleshooting (key systems print diagnostic info when on)");
        add(LangDefinition.petInfoOverlayIgnoreJade_conf_tooltip, "Show the panel even when Jade is installed (with Jade present the panel is hidden by default since its tooltip already shows pet info)");
        add(LangDefinition.ore_scenting_loot_chance_conf, "Ore Scenting Book Chance");
        add(LangDefinition.ore_scenting_loot_chance_conf_tooltip, "Chance of finding an enchanted book with Ore Scenting in chest minecarts in mineshafts.");
        add(LangDefinition.bubbling_loot_chance_conf, "Bubbling Book Chance");
        add(LangDefinition.bubbling_loot_chance_conf_tooltip, "Chance of finding an enchanted book with Bubbling in buried treasure.");
        add(LangDefinition.blazing_protection_loot_chance_conf_tooltip, "Chance of finding an enchanted book with Blazing Shield in Nether fortress chests.");
        add(LangDefinition.blazing_protection_loot_chance_conf, "Blazing Shield Book Chance");
        add(LangDefinition.vampirism_loot_chance_conf, "Vampire's Familiar Book Chance");
        add(LangDefinition.vampirism_loot_chance_conf_tooltip, "Chance of finding an enchanted book with Vampire's Familiar in woodland mansion chests.");
        add(LangDefinition.other_should_protect_entity_conf_tooltip, "Entities immune to all attacks");
        add(LangDefinition.other_should_protect_entity_conf, "Entities immune to all attacks");

        add(LangDefinition.no_protection_entity_conf_tooltip, "These mobs receive no protection, even if they would normally qualify.");
        add(LangDefinition.no_protection_entity_conf, "Unprotected Mobs");
        add(LangDefinition.player_cant_hurt_entity_conf_tooltip, "Players cannot hurt mobs on this list.");
        add(LangDefinition.player_cant_hurt_entity_conf, "Mobs Protected from Players");
        add(LangDefinition.can_hurt_pet_item_conf_tooltip, "These items can hurt pets without sneaking.");
        add(LangDefinition.can_hurt_pet_item_conf, "Items That Can Hurt Pets");
        add(LangDefinition.can_hurt_all_conf_tooltip, "These items bypass all protection without sneaking.");
        add(LangDefinition.can_hurt_all_conf, "Items That Bypass Protection");

        add(LangDefinition.effect("drunk"), "Chaos");
        add(LangDefinition.sonic_boom_loot_chance_conf_tooltip, "Chance of finding an enchanted book with Sonic Boom in ancient city chests.");
        add(LangDefinition.sonic_boom_loot_chance_conf, "Sonic Boom Book Chance");
        add(LangDefinition.share_loot_chance_conf_tooltip, "Chance of finding an enchanted book with Share in End city chests.");
        add(LangDefinition.share_loot_chance_conf, "Share Book Chance");
        add(LangDefinition.paralysis_loot_chance_conf_tooltip, "Chance of finding an enchanted book with Paralysis in mineshafts, desert pyramids or bonus chests.");
        add(LangDefinition.paralysis_loot_chance_conf, "Paralysis Book Chance");

        add(LangDefinition.has_pet_bed_at_pos, "Bound pet bed at (%s)");
        add(PHItemRegistry.NET_LAUNCHER_ITEM.get(), "Creature Capture Launcher");
        add(PHItemRegistry.NET_ITEM.get(), "Capture Ball");
        add(PHItemRegistry.NET_HAS_ITEM.get(), "Capture Ball (Occupied)");
        add(LangDefinition.capturing_text, "Capture");
        add(LangDefinition.release_text, "Release");
        add(LangDefinition.health_text, "Health");
        add(LangDefinition.no_net_entity_text, "No creature available to release");
        add(LangDefinition.no_empty_net_text, "No empty Capture Ball available");
        add(LangDefinition.net_launcher_tip, "Sneak and right-click to switch between capture and release.");
        add(LangDefinition.net_launcher_default_only_tamable, "Only tameable mobs can be caught by default. This can be changed in settings.");
        add(LangDefinition.mobcatcherOnlyTamableAnimal_conf, "Only Capture Tameable Mobs");
        add(LangDefinition.mobcatcherOnlyTamableAnimal_conf_tooltip, "Only tameable mobs can be caught. Blacklisted mobs are always excluded.");
        add(LangDefinition.mobcatcherBlacklist_conf, "Capture Blacklist");
        add(LangDefinition.mobcatcherBlacklist_conf_tooltip, "Mobs that are blocked from being captured");
        // 自 1.20 移植的开关翻译
        add(LangDefinition.tameable_axolotls_conf, "Tameable Axolotls");
        add(LangDefinition.tameable_fox_conf, "Tameable Foxes");
        add(LangDefinition.tameable_frog_conf, "Tameable Frogs");
        add(LangDefinition.tameable_horse_conf, "Tameable Horses");
        add(LangDefinition.tameable_rabbit_conf, "Tameable Rabbits");
        add(LangDefinition.trinary_command_system_conf, "Pet Commands");
        add(LangDefinition.pet_bed_respawns_conf, "Pet Bed Respawns");
        add(LangDefinition.rabbits_scare_ravagers_conf, "Rabbits Scare Ravagers");
        add(LangDefinition.tameable_axolotls_conf_tooltip, "Tame axolotls with tropical fish or a bucket of tropical fish.");
        add(LangDefinition.tameable_fox_conf_tooltip, "Breed foxes with sweet berries to raise tame kits.");
        add(LangDefinition.tameable_frog_conf_tooltip, "Whether frogs are fully tameable (tame with a spider eye)");
        add(LangDefinition.tameable_horse_conf_tooltip, "Whether horses are fully tameable");
        add(LangDefinition.tameable_rabbit_conf_tooltip, "Tame rabbits with hay bales.");
        add(LangDefinition.trinary_command_system_conf_tooltip, "Whether the trinary command system (wander/follow/stay) is enabled");
        add(LangDefinition.pet_bed_respawns_conf_tooltip, "Whether pets can respawn in their pet bed the morning after they die");
        add(LangDefinition.rabbits_scare_ravagers_conf_tooltip, "Whether rabbits scare ravagers like they used to");
        add(LangDefinition.mobcatcherBlacklist_conf_button, "Edit...");
        add(LangDefinition.can_hurt_pet_item_conf_button, "Edit...");
        add(LangDefinition.can_hurt_all_conf_button, "Edit...");
        add(LangDefinition.no_protection_entity_conf_button, "Edit...");
        add(LangDefinition.other_should_protect_entity_conf_button, "Edit...");
        add(LangDefinition.player_cant_hurt_entity_conf_button, "Edit...");
        add(LangDefinition.configuration_title, "Pet Home Settings");
        add(LangDefinition.configuration_section_common, "Pet Home Common Config");
        add(LangDefinition.configuration_section_common_title, "Pet Home Common Config");

        add(LangDefinition.tough_loot_chance_conf_tooltip, "Chance of finding an enchanted book with Tough in chest minecarts in mineshafts.");
        add(LangDefinition.tough_loot_chance_conf, "Tough Book Chance");
        add(LangDefinition.muffled_loot_chance_conf_tooltip, "Chance of finding an enchanted book with Muffled in ancient city chests.");
        add(LangDefinition.muffled_loot_chance_conf, "Muffled Book Chance");
        add(LangDefinition.void_cloud_loot_chance_conf_tooltip, "Chance of finding an enchanted book with Void Cloud in End city chests.");
        add(LangDefinition.void_cloud_loot_chance_conf, "Void Cloud Book Chance");
        add(LangDefinition.network_failed,"Connection failed: %s");
        add(LangDefinition.killer_bunny,"Killer Bunny");
    }
    private void addEnchant(ResourceKey<Enchantment> enchantmentResourceKey, String name, String desc) {
        add("enchantment." + PetHomeMod.MODID + "." + enchantmentResourceKey.identifier()
                .getPath(), name);
        add("enchantment." + PetHomeMod.MODID + "." + enchantmentResourceKey.identifier()
                .getPath() + ".desc", desc);
    }
}
