package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokemon.ExperienceGainedPostEvent;
import com.cobblemon.mod.common.api.events.pokemon.ExperienceGainedPreEvent;
import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.api.pokemon.experience.BattleExperienceSource;
import com.cobblemon.mod.common.api.pokemon.experience.ExperienceSource;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import de.zeroskill.wtmi.Wtmi;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import kotlin.Unit;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.List;
import java.util.Set;

public class ExperienceEvents {

    // Method to register ExperiencePreEvent
    public static void registerExperiencePreEvent(Priority priority) {
        // Register the ExperiencePreEvent handler
        CobblemonEvents.EXPERIENCE_GAINED_EVENT_PRE.subscribe(priority, // Use the appropriate priority
                event -> {
                    onExperiencePreGained(event);
                    return Unit.INSTANCE; // Explicitly return Unit.INSTANCE for Kotlin's Unit type
                }
        );
    }

    // Method to register ExperiencePostEvent
    public static void registerExperiencePostEvent(Priority priority) {
        // Register the ExperiencePostEvent handler
        CobblemonEvents.EXPERIENCE_GAINED_EVENT_POST.subscribe(priority, // Use the appropriate priority
                event -> {
                    onExperiencePostGained(event);
                    return Unit.INSTANCE; // Explicitly return Unit.INSTANCE for Kotlin's Unit type
                }
        );
    }

    // Method to register both events
    public static void registerAllExperienceEvents(Priority priority) {
        registerExperiencePreEvent(priority);
        registerExperiencePostEvent(priority);
    }

    // Handler for ExperiencePreEvent
    private static void onExperiencePreGained(ExperienceGainedPreEvent event) {
        Pokemon pokemon = event.getPokemon();
        ExperienceSource source = event.getSource();
        int experience = event.getExperience(); // Use primitive int to avoid null handling

        System.out.println("Debug: Event received for Pokemon=" + pokemon.getDisplayName() +
                ", Initial Experience=" + experience + ", Source=" + source);

        // Check if the source is a BattleExperienceSource and if the battle is PvW
        if (source instanceof BattleExperienceSource battleExperienceSource) {
            if (battleExperienceSource.getBattle().isPvW()) {
                List<BattlePokemon> facedPokemon = battleExperienceSource.getFacedPokemon();

                System.out.println("Debug: Battle is PvW, facedPokemon count=" + facedPokemon.size()); //Should be 1 every time ?

                boolean experienceModified = false; // Track if experience has been modified

                // Iterate over faced Pokemon(1?) to apply post-battle operations
                for (BattlePokemon battlePokemon : facedPokemon) {

                    Pokemon effectedPokemon = battlePokemon.getEffectedPokemon();

                    // Debugging message for non-null entity
                    System.out.println("Debug: Entity is not null" + effectedPokemon.getDisplayName());

                    ElementalType primaryType = effectedPokemon.getPrimaryType();
                    System.out.println("Debug: PokemonEntity primaryType=" + primaryType.getName());
                    ElementalType secondaryType = effectedPokemon.getSecondaryType();
                    if (secondaryType != null) {
                        System.out.println("Debug: PokemonEntity secondaryType=" + secondaryType.getName());
                    }

                    // Retrieve the list of players involved in the battle
                    List<ServerPlayerEntity> players = battleExperienceSource.getBattle().getPlayers();

                    System.out.println("Debug: Number of players in battle=" + players.size());

                    for (ServerPlayerEntity player : players) {
                        // Check if the player has any relevant status effect
                        for (StatusEffectInstance effectInstance : player.getStatusEffects()) {
                            RegistryEntry<StatusEffect> effectEntry = effectInstance.getEffectType();
                            StatusEffect effect = effectEntry.value();

                            if (effect instanceof SandwichPowerEffect sandwichPowerEffect) {
                                System.out.println("Debug: Player has SandwichPowerEffect, checking power type...");

                                // Check if the effect is EXP_POINT_POWER and matches the Pokemon's type
                                if (sandwichPowerEffect.getPowerType() == PowerType.EXP_POINT_POWER &&
                                        (sandwichPowerEffect.getElementalType() == primaryType ||
                                                sandwichPowerEffect.getElementalType() == secondaryType)) {

                                    // Debugging message for matching power type
                                    System.out.println("Debug: Matching EXP_POINT_POWER found for player, applying multiplier...");

                                    // Get the amplifier level and calculate the experience multiplier
                                    int amplifier = effectInstance.getAmplifier();
                                    float multiplier; // Use ConfigManager

                                    switch (amplifier) {
                                        case 0:
                                            multiplier = Wtmi.configData.experiencePower.additionalExpAmplifier0;; // 10% increase
                                            break;
                                        case 1:
                                            multiplier = Wtmi.configData.experiencePower.additionalExpAmplifier1;; // 30% increase
                                            break;
                                        case 2:
                                            multiplier = Wtmi.configData.experiencePower.additionalExpAmplifier2;; // 50% increase
                                            break;
                                        default:
                                            multiplier = Wtmi.configData.experiencePower.baseAdditionalExp + (amplifier - 2) * Wtmi.configData.experiencePower.extraExpPerAmplifier; // Increase by 50% for higher stages
                                            break;
                                    }

                                    // Debugging message for experience calculation
                                    System.out.println("Debug: Amplifier=" + amplifier + ", Multiplier=" + multiplier);

                                    // Apply the multiplier to the experience
                                    experience = Math.round(experience * multiplier);

                                    // Debugging message for modified experience
                                    System.out.println("Debug: Experience after applying multiplier=" + experience);

                                    // Set flag to indicate experience was modified
                                    experienceModified = true;

                                    // Exit the loop since the effect has been applied
                                    break;
                                }
                            }
                        }

                        // Stop checking other players if experience is already modified
                        if (experienceModified) {
                            System.out.println("Debug: Experience has been modified, exiting player loop.");
                            break;
                        }
                    }

                    // Stop checking other entities if experience is already modified
                    if (experienceModified) {
                        System.out.println("Debug: Experience has been modified, exiting main loop.");
                        break;
                    }
                }
            }
        }

        // Set the modified experience back to the event
        event.setExperience(experience);

        // Debugging message for final experience set in the event
        System.out.println("Debug: Final experience set for event=" + experience);

        // Example logic to handle the event
        System.out.println("Experience Pre-Gained: Pokemon=" + pokemon.getDisplayName() +
                ", SourceBattle=" + source.isBattle() + ", Experience=" + experience);
    }


    // Handler for ExperiencePostEvent
    private static void onExperiencePostGained(ExperienceGainedPostEvent event) {
        Pokemon pokemon = event.getPokemon();
        ExperienceSource source = event.getSource();
        int experience = event.getExperience();
        int previousLevel = event.getPreviousLevel();
        int currentLevel = event.getCurrentLevel();
        Set<MoveTemplate> learnedMoves = event.getLearnedMoves();

        // Example logic to handle the event
        System.out.println("Experience Post-Gained: Pokemon=" + pokemon.getDisplayName() +
                ", SourceBattle=" + source.isBattle() + ", Experience=" + experience +
                ", Previous Level=" + previousLevel + ", Current Level=" + currentLevel +
                ", Learned Moves=" + learnedMoves.size());
    }
}
