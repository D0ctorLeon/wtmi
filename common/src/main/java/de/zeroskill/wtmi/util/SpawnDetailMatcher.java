package de.zeroskill.wtmi.util;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Species;

public class SpawnDetailMatcher {

    /**
     * Prüft, ob ein SpawnDetail einem bestimmten Elementartyp entspricht.
     */
    public static boolean matchesType(SpawnDetail detail, ElementalType targetType) {
        // 1. Ist es überhaupt ein Pokémon?
        if (!(detail instanceof PokemonSpawnDetail)) {
            return false;
        }

        PokemonSpawnDetail pokemonDetail = (PokemonSpawnDetail) detail;
        PokemonProperties properties = pokemonDetail.getPokemon();

        // 2. Spezies-String aus den Properties holen
        String speciesName = properties.getSpecies(); // Zugriff auf das Feld 'species' in PokemonProperties

        if (speciesName == null || speciesName.equalsIgnoreCase("random")) {
            // "Random" Spawns können wir schwer vorhersagen, im Zweifel false oder true je nach Design-Entscheidung.
            // Für Encounter Power ist false sicherer, um keine falschen Typen zu boosten.
            return false;
        }

        // 3. Spezies über die Registry auflösen (API Nutzung)
        // PokemonSpecies.INSTANCE.getByName(...) ist der Kotlin-Weg, in Java greifen wir auf das Singleton zu.
        Species species = PokemonSpecies.getByName(speciesName);

        if (species == null) {
            return false;
        }

        // 4. Typen abgleichen (Primary & Secondary)
        // Hinweis: Die Species-Klasse hat methoden für Typen. Da der Code für 'Species' oben nicht explizit war,
        // nutzen wir den Standard Cobblemon Weg (primaryType / secondaryType).
        boolean matchPrimary = species.getPrimaryType().equals(targetType);
        boolean matchSecondary = species.getSecondaryType() != null && species.getSecondaryType().equals(targetType);

        return matchPrimary || matchSecondary;
    }
}