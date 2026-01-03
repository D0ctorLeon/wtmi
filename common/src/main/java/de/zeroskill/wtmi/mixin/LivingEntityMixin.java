package de.zeroskill.wtmi.mixin;

import de.zeroskill.wtmi.enums.PowerType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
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
        if (!wtmi$isEncounterPower(effect)) return;

        Object self = this;
        if (self instanceof ServerPlayerEntity player) {
        }
    }

    @Inject(method = "onStatusEffectRemoved", at = @At("RETURN"))
    private void wtmi$onEffectRemoved(StatusEffectInstance effect, CallbackInfo ci) {
        if (!wtmi$isEncounterPower(effect)) return;

        Object self = this;
        if (self instanceof ServerPlayerEntity player) {

        }
    }

    @Inject(method = "clearStatusEffects", at = @At("RETURN"))
    private void wtmi$onClearEffects(CallbackInfoReturnable<Boolean> cir) {
        Object self = this;
        if (self instanceof ServerPlayerEntity player) {
            // Wenn du NUR EncounterPower refreshen willst, musst du hier ggf.
            // prüfen ob der Player vorher EncounterPower hatte – sonst ist das ok als "safety refresh".

        }
    }

    @Unique
    private boolean wtmi$isEncounterPower(StatusEffectInstance instance) {
        // Yarn: StatusEffectInstance#getEffectType() liefert RegistryEntry<StatusEffect>
        if (!(instance.getEffectType().value() instanceof SandwichPowerEffect effect)) return false;
        return effect.getPowerType() == PowerType.ENCOUNTER_POWER;
    }
}

