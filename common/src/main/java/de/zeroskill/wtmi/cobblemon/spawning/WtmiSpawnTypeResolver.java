package de.zeroskill.wtmi.cobblemon.spawning;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.spawning.detail.PokemonHerdSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Species;
import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.meal.ElementTypeBridge;
import net.minecraft.util.Identifier;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Resolves the concrete {@link CalcElementType}s of a Cobblemon {@link SpawnDetail},
 * respecting regional/alternate {@link FormData} and {@link PokemonHerdSpawnDetail} members.
 * <p>
 * Does NOT rely on {@link SpawnDetail#getLabels()}, which only reflects base-species types.
 */
public final class WtmiSpawnTypeResolver {
    private static final Map<SpawnDetail, Set<CalcElementType>> CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());

    private WtmiSpawnTypeResolver() {
    }

    public static void clearCache() {
        CACHE.clear();
    }

    public static boolean matchesType(SpawnDetail detail, CalcElementType targetType) {
        if (detail == null || targetType == null) {
            return false;
        }
        return resolveTypes(detail).contains(targetType);
    }

    public static Set<CalcElementType> resolveTypes(SpawnDetail detail) {
        if (detail == null) {
            return Collections.emptySet();
        }
        Set<CalcElementType> cached = CACHE.get(detail);
        if (cached != null) {
            return cached;
        }

        EnumSet<CalcElementType> types = EnumSet.noneOf(CalcElementType.class);
        if (detail instanceof PokemonSpawnDetail pokemonDetail) {
            collectTypesFromProperties(pokemonDetail.getPokemon(), types);
        } else if (detail instanceof PokemonHerdSpawnDetail herdDetail) {
            for (PokemonHerdSpawnDetail.Herdable herdable : herdDetail.getHerdablePokemon()) {
                if (herdable != null) {
                    collectTypesFromProperties(herdable.getPokemon(), types);
                }
            }
        }

        Set<CalcElementType> result = types.isEmpty()
                ? Collections.emptySet()
                : Collections.unmodifiableSet(types);
        CACHE.put(detail, result);
        return result;
    }

    private static void collectTypesFromProperties(PokemonProperties props, EnumSet<CalcElementType> out) {
        if (props == null) {
            return;
        }
        String speciesRaw = props.getSpecies();
        if (speciesRaw == null || speciesRaw.isBlank() || "random".equalsIgnoreCase(speciesRaw)) {
            return;
        }

        Identifier speciesId = speciesRaw.contains(":")
                ? Identifier.tryParse(speciesRaw)
                : Identifier.tryParse("cobblemon:" + speciesRaw);
        if (speciesId == null) {
            return;
        }

        Species species = PokemonSpecies.INSTANCE.getByIdentifier(speciesId);
        if (species == null) {
            return;
        }

        FormData form = resolveForm(species, props);
        if (form == null) {
            form = species.getStandardForm();
        }

        CalcElementType primary = ElementTypeBridge.fromCobblemon(form.getPrimaryType());
        if (primary != null) {
            out.add(primary);
        }
        CalcElementType secondary = ElementTypeBridge.fromCobblemon(form.getSecondaryType());
        if (secondary != null) {
            out.add(secondary);
        }
    }

    private static FormData resolveForm(Species species, PokemonProperties props) {
        String explicitForm = props.getForm();
        if (explicitForm != null && !explicitForm.isBlank()) {
            for (FormData candidate : species.getForms()) {
                if (explicitForm.equalsIgnoreCase(candidate.formOnlyShowdownId())
                        || explicitForm.equalsIgnoreCase(candidate.getName())) {
                    return candidate;
                }
            }
        }
        Set<String> aspects = props.getAspects();
        if (aspects != null && !aspects.isEmpty()) {
            return species.getForm(aspects);
        }
        return species.getStandardForm();
    }
}
