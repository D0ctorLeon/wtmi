package de.zeroskill.wtmi.mixin;

import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import de.zeroskill.wtmi.compat.CobbreedingCompat;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Optional, narrow hook into Cobblemon's {@link PokemonPastureBlockEntity} ticker for
 * Cobbreeding pasture egg-generation rate acceleration when a player has active Egg Power.
 * <p>
 * Guarded by {@link WtmiMixinPlugin} — this mixin is NEVER applied unless Cobbreeding's
 * {@code PastureBreedingData} class is present at runtime. Uses {@code require = 0} so
 * future Cobblemon refactors cannot crash startup.
 */
@Mixin(value = PokemonPastureBlockEntity.class, remap = false)
public abstract class CobbreedingPastureTickMixin {
    @Inject(method = {"TICKER$lambda$11", "TICKER$lambda$0"}, at = @At("TAIL"), require = 0)
    private static void wtmi$onPastureTick(
            World world,
            BlockPos pos,
            BlockState state,
            PokemonPastureBlockEntity blockEntity,
            CallbackInfo ci
    ) {
        CobbreedingCompat.onPastureTick(world, pos, state, blockEntity);
    }
}
