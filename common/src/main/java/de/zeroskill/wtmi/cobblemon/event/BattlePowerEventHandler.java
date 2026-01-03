package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokeball.PokemonCatchRateEvent;
import com.cobblemon.mod.common.api.events.pokemon.ExperienceGainedEvent;
import com.cobblemon.mod.common.api.pokemon.experience.BattleExperienceSource;
import com.cobblemon.mod.common.pokemon.Pokemon;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.util.SandwichPowerUtils;
import kotlin.Unit;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public class BattlePowerEventHandler {

    public static void register(Priority priority) {
        CobblemonEvents.POKEMON_CATCH_RATE.subscribe(priority, e -> {
            handleCatchRate(e);
            return Unit.INSTANCE;
        });

        CobblemonEvents.EXPERIENCE_GAINED_EVENT_PRE.subscribe(priority, e -> {
            handleExperience(e);
            return Unit.INSTANCE;
        });
    }

    private static void handleCatchRate(PokemonCatchRateEvent event) {
        if (!(event.getThrower() instanceof PlayerEntity player)) return;

        Pokemon pokemon = event.getPokemonEntity().getPokemon();
        int level = SandwichPowerUtils.getPowerLevel(player, PowerType.CATCHING_POWER, pokemon.getPrimaryType(), pokemon.getSecondaryType());

        if (level > 0) {
            float multiplier = switch (level) {
                case 1 -> 1.1f;
                case 2 -> 1.25f;
                case 3 -> 2.0f;
                default -> 1.0f;
            };
            event.setCatchRate(event.getCatchRate() * multiplier);
        }
    }

    private static void handleExperience(ExperienceGainedEvent.Pre event) {
        // Only apply to Battle Experience
        if (!(event.getSource() instanceof BattleExperienceSource battleSource)) return;

        // In a battle, we check all players involved to see if they provided the bonus
        // NOTE: Usually only the player who owns the pokemon gets the buff,
        // but for robustness in PvW (Player vs Wild), we check the battle players.

        float maxMultiplier = 1.0f;
        Pokemon pokemon = event.getPokemon();

        for (ServerPlayerEntity player : battleSource.getBattle().getPlayers()) {
            int level = SandwichPowerUtils.getPowerLevel(player, PowerType.EXP_POINT_POWER, pokemon.getPrimaryType(), pokemon.getSecondaryType());
            if (level > 0) {
                float multiplier = switch (level) {
                    case 1 -> 1.1f;
                    case 2 -> 1.3f;
                    case 3 -> 1.5f;
                    default -> 1.0f;
                };
                // Keep the highest multiplier found among players
                if (multiplier > maxMultiplier) maxMultiplier = multiplier;
            }
        }

        if (maxMultiplier > 1.0f) {
            event.setExperience((int) (event.getExperience() * maxMultiplier));
        }
    }
}