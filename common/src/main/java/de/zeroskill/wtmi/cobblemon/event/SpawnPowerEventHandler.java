package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.entity.SpawnEvent;
import com.cobblemon.mod.common.api.mark.Mark;
import com.cobblemon.mod.common.api.mark.Marks;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.util.SandwichPowerUtils;
import kotlin.Unit;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.List;
import java.util.Random;

public class SpawnPowerEventHandler {

    private static final Random RANDOM = new Random();

    // Scale constants (0-255 mapping to Cobblemon float modifiers)
    // Assuming standard Cobblemon distribution: 0 = ~0.5f scale, 255 = ~1.5f scale (Verify config mapping)
    private static final float MIN_SCALE_MOD = 0.6f;
    private static final float MAX_SCALE_MOD = 1.4f;

    public static void register(Priority priority) {
        CobblemonEvents.POKEMON_ENTITY_SPAWN.subscribe(priority, e -> {
            handleSpawn(e);
            return Unit.INSTANCE;
        });
    }

    private static void handleSpawn(SpawnEvent<PokemonEntity> event) {
        PokemonEntity entity = event.getEntity();
        Pokemon pokemon = entity.getPokemon();

        // Only apply if spawned near a player (Natural spawning)
        if (!(event.getSpawnablePosition().getSpawner() instanceof PlayerSpawner playerSpawner)) return;

        ServerPlayerEntity player = PlayerExtensionsKt.getPlayer(playerSpawner.getUuid());
        if (player == null) return;

        // 1. Handle Size (Humungo / Teensy)
        int humungoLv = SandwichPowerUtils.getPowerLevel(player, PowerType.HUMUNGO_POWER, pokemon.getPrimaryType(), pokemon.getSecondaryType());
        int teensyLv = SandwichPowerUtils.getPowerLevel(player, PowerType.TEENSY_POWER, pokemon.getPrimaryType(), pokemon.getSecondaryType());

        if (humungoLv > 0 || teensyLv > 0) {
            int scaleValue = calculateScale0to255(humungoLv, teensyLv);
            float scaleMod = convertScaleToModifier(scaleValue);
            pokemon.setScaleModifier(scaleMod);
            // Required to visually update the entity immediately
            pokemon.updateAspects();
            pokemon.updateForm();
        }

        // 2. Handle Title Power (Marks)
        // Only valid for wild pokemon that don't already have a mark
        if (pokemon.isWild() && pokemon.getMarks().isEmpty()) {
            int titleLv = SandwichPowerUtils.getPowerLevel(player, PowerType.TITLE_POWER, pokemon.getPrimaryType(), pokemon.getSecondaryType());
            if (titleLv > 0) {
                // Lv 1: +1 roll, Lv 2: +2 rolls, Lv 3: +3 rolls
                // Base chance for a mark is usually ~1/50 for personality marks.
                // We simulate extra rolls.
                int rolls = titleLv;
                boolean success = false;

                // Fetch valid marks (filtering for simple personality marks logic for simplicity)
                // In a robust impl, check if the mark is applicable to this pokemon/condition
                List<Mark> availableMarks = Marks.all().stream()
                        .filter(m -> m.getChance() > 0) // Only random marks
                        .toList();

                if (!availableMarks.isEmpty()) {
                    for (int i = 0; i < rolls; i++) {
                        // Standard mark roll simulation logic
                        // If specific rates are needed, use Mark.chance
                        // Here we attempt to apply based on general logic
                        if (pokemon.applyPotentialMarks()) {
                            success = true;
                            break;
                        }
                    }
                }
            }
        }
    }

    // Logic based on Serebii/Bulbapedia Gen 9 tables
    private static int calculateScale0to255(int humungoLv, int teensyLv) {
        int r = RANDOM.nextInt(100); // 0-99

        if (teensyLv > 0) {
            if (teensyLv == 1) {
                if (r < 1) return 0; // 0.78% -> 0
                if (r < 19) return rand(1, 24); // 18.75%
                if (r < 46) return rand(25, 59); // 27.34%
                if (r < 77) return rand(60, 99); // 31.25%
                return rand(100, 127); // Remainder
            } else if (teensyLv == 2) {
                if (r < 1) return 0;
                if (r < 26) return rand(1, 24);
                if (r < 62) return rand(25, 59);
                return rand(60, 95);
            } else if (teensyLv == 3) {
                if (r < 2) return 0; // ~1.5%
                if (r < 39) return rand(1, 24); // ~37.5%
                if (r < 94) return rand(25, 59); // ~54.6%
                return rand(60, 63); // ~6.25%
            }
        }

        if (humungoLv > 0) {
            if (humungoLv == 1) {
                if (r < 1) return 255;
                if (r < 19) return rand(231, 254);
                if (r < 46) return rand(196, 230);
                if (r < 77) return rand(156, 195);
                return rand(128, 155);
            } else if (humungoLv == 2) {
                if (r < 1) return 255;
                if (r < 26) return rand(231, 254);
                if (r < 62) return rand(196, 230);
                return rand(160, 195);
            } else if (humungoLv == 3) {
                if (r < 2) return 255;
                if (r < 39) return rand(231, 254);
                if (r < 94) return rand(196, 230);
                return rand(192, 195);
            }
        }

        // Standard distribution (Hardcoded bell curve approximation for standard)
        if (r < 1) return 0; // ~0%
        if (r < 3) return rand(1, 24); // ~2%
        if (r < 12) return rand(25, 59); // ~9%
        if (r < 32) return rand(60, 99); // ~20%
        if (r < 68) return rand(100, 155); // ~38% (Mid range)
        if (r < 88) return rand(156, 195);
        if (r < 97) return rand(196, 230);
        if (r < 99) return rand(231, 254);
        return 255;
    }

    private static int rand(int min, int max) {
        return RANDOM.nextInt((max - min) + 1) + min;
    }

    private static float convertScaleToModifier(int scale0to255) {
        // Map 0-255 to MIN_SCALE_MOD - MAX_SCALE_MOD
        return MIN_SCALE_MOD + ((float)scale0to255 / 255.0f) * (MAX_SCALE_MOD - MIN_SCALE_MOD);
    }
}
