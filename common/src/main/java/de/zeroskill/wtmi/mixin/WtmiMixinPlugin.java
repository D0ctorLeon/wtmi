package de.zeroskill.wtmi.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Mixin config plugin that guards optional third-party integration mixins so they are ONLY
 * applied when the target optional mod is actually present on the runtime classpath.
 * <p>
 * Uses a lightweight classloader resource lookup ({@code getResource(...) != null}) without
 * loading any target mod classes during Mixin bootstrap.
 */
public final class WtmiMixinPlugin implements IMixinConfigPlugin {
    private static final String COBBREEDING_MIXIN = "de.zeroskill.wtmi.mixin.CobbreedingPastureTickMixin";
    private static final String COBBREEDING_MARKER_RESOURCE = "ludichat/cobbreeding/PastureBreedingData.class";

    private Boolean cobbreedingPresent;

    private boolean isCobbreedingPresent() {
        if (cobbreedingPresent == null) {
            ClassLoader cl = WtmiMixinPlugin.class.getClassLoader();
            cobbreedingPresent = cl != null && cl.getResource(COBBREEDING_MARKER_RESOURCE) != null;
        }
        return cobbreedingPresent;
    }

    @Override
    public void onLoad(String mixinPackage) {
        // No-op
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (COBBREEDING_MIXIN.equals(mixinClassName)) {
            return isCobbreedingPresent();
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
        // No-op
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        // No-op
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        // No-op
    }
}
