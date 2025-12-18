package de.zeroskill.wtmi.mixin;

import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import de.zeroskill.wtmi.util.EncounterPowerManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "addStatusEffect*", at = @At("RETURN"))
    private void wtmi$onEffectAdded(StatusEffectInstance effect,
                                    @Nullable Entity source,
                                    CallbackInfoReturnable<Boolean> cir) {

        if (!cir.getReturnValue()) return;
        if (wtmi$isEncounterPower(effect)) return;

        var self = (Object) this;
        if (self instanceof ServerPlayerEntity player) {
            EncounterPowerManager.scheduleRefresh(player);
        }
    }

    @Inject(method = "onStatusEffectRemoved", at = @At("RETURN"))
    private void wtmi$onEffectRemoved(StatusEffectInstance effect, CallbackInfo ci) {

        if (wtmi$isEncounterPower(effect)) return;

        var self = (Object) this;
        if (self instanceof ServerPlayerEntity player) {
            EncounterPowerManager.scheduleRefresh(player);
        }
    }

    @Inject(method = "clearStatusEffects", at = @At("RETURN"))
    private void wtmi$onClearEffects(CallbackInfoReturnable<Boolean> cir) {
        var self = (Object) this;
        if (self instanceof ServerPlayerEntity player) {
            EncounterPowerManager.scheduleRefresh(player);
        }
    }

    /** Matches "ENCOUNTER_POWER" buff only. */
    @Unique
    private boolean wtmi$isEncounterPower(StatusEffectInstance instance) {
        if (!(instance.getEffectType() instanceof SandwichPowerEffect effect)) return true;
        return effect.getPowerType() != PowerType.ENCOUNTER_POWER;
    }
}
