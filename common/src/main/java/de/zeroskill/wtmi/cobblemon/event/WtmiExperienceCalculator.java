package de.zeroskill.wtmi.cobblemon.event;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.experience.ExperienceCalculator;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.NotNull;

/**
 * Thin delegating wrapper around Cobblemon's {@link ExperienceCalculator}.
 * <p>
 * In Cobblemon 1.8.4 ({@code PokemonBattle.kt:309}), {@link #calculate(BattlePokemon, BattlePokemon, double)}
 * is called with {@code battlePokemon} as the XP recipient (including sidelined Exp. Share holders)
 * and {@code opponentPokemon} as the exact fainted/defeated Pokémon.
 * <p>
 * Per Scarlet &amp; Violet rules, Exp. Point Power checks the <b>recipient's owner's</b> active power
 * against the <b>defeated Pokémon's</b> concrete primary/secondary types.
 */
public final class WtmiExperienceCalculator implements ExperienceCalculator {
    private final ExperienceCalculator delegate;

    private WtmiExperienceCalculator(ExperienceCalculator delegate) {
        this.delegate = delegate;
    }

    public static synchronized void install() {
        ExperienceCalculator current = Cobblemon.INSTANCE.getExperienceCalculator();
        if (containsWtmiWrapper(current)) {
            return;
        }
        Cobblemon.INSTANCE.setExperienceCalculator(new WtmiExperienceCalculator(current));
    }

    public static synchronized void restore() {
        ExperienceCalculator current = Cobblemon.INSTANCE.getExperienceCalculator();
        if (current instanceof WtmiExperienceCalculator wrapped) {
            Cobblemon.INSTANCE.setExperienceCalculator(wrapped.delegate);
        }
    }

    private static boolean containsWtmiWrapper(ExperienceCalculator calc) {
        ExperienceCalculator cursor = calc;
        int depth = 0;
        while (cursor instanceof WtmiExperienceCalculator wrapped && depth < 16) {
            return true;
        }
        return false;
    }

    @Override
    public int calculate(
            @NotNull BattlePokemon battlePokemon,
            @NotNull BattlePokemon opponentPokemon,
            double participationMultiplier
    ) {
        int baseExp = delegate.calculate(battlePokemon, opponentPokemon, participationMultiplier);
        if (baseExp <= 0) {
            return baseExp;
        }

        ServerPlayerEntity owner = battlePokemon.getEffectedPokemon().getOwnerPlayer();
        if (owner == null) {
            return baseExp;
        }

        Pokemon defeated = opponentPokemon.getEffectedPokemon();
        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        int level = ActiveMealManager.getPowerLevel(
                owner.getUuid(),
                CalcPowerType.EXP_POINT_POWER,
                defeated.getPrimaryType(),
                defeated.getSecondaryType(),
                settings
        );
        if (level <= 0) {
            return baseExp;
        }

        double multiplier = settings.expPointMultiplier(level);
        return (int) Math.round(baseExp * multiplier);
    }
}
