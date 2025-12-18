package de.zeroskill.wtmi.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import de.zeroskill.wtmi.enums.ElementType;
import de.zeroskill.wtmi.statuseffect.SandwichPowerEffect;
import de.zeroskill.wtmi.util.EncounterPowerManager;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Locale;
import java.util.Objects;

import static de.zeroskill.wtmi.Wtmi.MOD_ID;

public class EncounterPowerCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access) {

        dispatcher.register(
                CommandManager.literal("encounterpower")
                        .requires(src -> src.hasPermissionLevel(2))

                        // /encounterpower clear
                        .then(CommandManager.literal("clear")
                                .executes(ctx -> clear(Objects.requireNonNull(ctx.getSource().getPlayer())))
                        )

                        // /encounterpower <type> <level>
                        .then(CommandManager.argument("type", StringArgumentType.word())
                                .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 3))
                                        .executes(ctx -> {
                                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                                            String typeName = StringArgumentType.getString(ctx, "type")
                                                    .toUpperCase(Locale.ROOT);

                                            ElementType type;
                                            try {
                                                type = ElementType.valueOf(typeName);
                                            } catch (IllegalArgumentException e) {
                                                player.sendMessage(Text.literal("§cUnknown ElementType: " + typeName));
                                                return 0;
                                            }

                                            int level = IntegerArgumentType.getInteger(ctx, "level");
                                            return apply(player, type, level);
                                        })
                                )
                        )
        );
    }

    private static int clear(ServerPlayerEntity player) {
        player.getStatusEffects().forEach(e -> {
            if (e.getEffectType() instanceof SandwichPowerEffect) {
                player.removeStatusEffect(e.getEffectType());
            }
        });

        player.sendMessage(Text.literal("§cEncounter Power cleared."));
        EncounterPowerManager.scheduleRefresh(player);
        return 1;
    }

    private static int apply(ServerPlayerEntity player, ElementType type, int level) {

        clear(player);

        Identifier effectId =
                Identifier.of(MOD_ID, "encounter_power_" + type.name().toLowerCase());

        RegistryEntry<StatusEffect> entry =
                Registries.STATUS_EFFECT.getEntry(effectId).orElse(null);

        if (entry == null) {
            player.sendMessage(Text.literal("§cEffect not registered: " + effectId));
            return 0;
        }

        StatusEffectInstance instance =
                new StatusEffectInstance(entry, 20 * 300, level - 1);

        player.addStatusEffect(instance);

        player.sendMessage(Text.literal("§aApplied Encounter Power: §e" +
                type.name() + " Lv" + level));

        EncounterPowerManager.scheduleRefresh(player);

        return 1;
    }
}
