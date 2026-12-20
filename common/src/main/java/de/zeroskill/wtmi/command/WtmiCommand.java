package de.zeroskill.wtmi.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.cobblemon.spawning.WtmiSpawnTypeResolver;
import de.zeroskill.wtmi.data.PowerSettings;
import de.zeroskill.wtmi.data.WtmiDataManager;
import de.zeroskill.wtmi.meal.ActiveMeal;
import de.zeroskill.wtmi.meal.ActiveMealManager;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Unified {@code /wtmi} command suite:
 * <ul>
 *   <li>{@code /wtmi powers} — displays the caller's active Meal Powers and remaining duration</li>
 *   <li>{@code /wtmi clear [player]} — clears active Meal Powers</li>
 *   <li>{@code /wtmi apply <power> [<type|none>] <level>} — OP helper to apply a Meal Power directly</li>
 *   <li>{@code /wtmi give <power> [<type|none>] <level> [seconds]} — OP helper with optional duration</li>
 *   <li>{@code /wtmi reload} — OP command to re-sync WTMI runtime overrides and clear spawn caches</li>
 *   <li>{@code /wtmi settings} — OP command to open the Admin Settings GUI (registered via {@link #setSettingsOpener})</li>
 * </ul>
 */
public final class WtmiCommand {
    private static final List<String> POWER_SUGGESTIONS = Arrays.stream(CalcPowerType.values())
            .map(CalcPowerType::id)
            .toList();
    private static final List<String> ELEMENT_SUGGESTIONS = buildElementSuggestions();

    private static final SuggestionProvider<ServerCommandSource> SUGGEST_POWER =
            (ctx, builder) -> CommandSource.suggestMatching(POWER_SUGGESTIONS, builder);
    private static final SuggestionProvider<ServerCommandSource> SUGGEST_ELEMENT =
            (ctx, builder) -> CommandSource.suggestMatching(ELEMENT_SUGGESTIONS, builder);

    private static volatile Consumer<ServerPlayerEntity> settingsOpener;

    private WtmiCommand() {
    }

    private static List<String> buildElementSuggestions() {
        List<String> list = new ArrayList<>(CalcElementType.values().length + 1);
        for (CalcElementType type : CalcElementType.values()) {
            list.add(type.id());
        }
        list.add("none");
        return List.copyOf(list);
    }

    public static void setSettingsOpener(Consumer<ServerPlayerEntity> opener) {
        settingsOpener = opener;
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access) {
        dispatcher.register(
                CommandManager.literal("wtmi")
                        .then(CommandManager.literal("powers")
                                .executes(ctx -> showPowers(ctx.getSource().getPlayerOrThrow()))
                        )
                        .then(CommandManager.literal("clear")
                                .executes(ctx -> clearPowers(ctx.getSource(), ctx.getSource().getPlayerOrThrow()))
                                .then(CommandManager.argument("target", EntityArgumentType.player())
                                        .requires(src -> src.hasPermissionLevel(2))
                                        .executes(ctx -> clearPowers(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "target")))
                                )
                        )
                        .then(CommandManager.literal("apply")
                                .requires(src -> src.hasPermissionLevel(2))
                                .then(CommandManager.argument("power", StringArgumentType.word())
                                        .suggests(SUGGEST_POWER)
                                        .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 3))
                                                .executes(ctx -> applyPower(
                                                        ctx.getSource().getPlayerOrThrow(),
                                                        StringArgumentType.getString(ctx, "power"),
                                                        null,
                                                        IntegerArgumentType.getInteger(ctx, "level"),
                                                        -1
                                                ))
                                        )
                                        .then(CommandManager.argument("type", StringArgumentType.word())
                                                .suggests(SUGGEST_ELEMENT)
                                                .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 3))
                                                        .executes(ctx -> applyPower(
                                                                ctx.getSource().getPlayerOrThrow(),
                                                                StringArgumentType.getString(ctx, "power"),
                                                                StringArgumentType.getString(ctx, "type"),
                                                                IntegerArgumentType.getInteger(ctx, "level"),
                                                                -1
                                                        ))
                                                )
                                        )
                                )
                        )
                        .then(CommandManager.literal("give")
                                .requires(src -> src.hasPermissionLevel(2))
                                .then(CommandManager.argument("power", StringArgumentType.word())
                                        .suggests(SUGGEST_POWER)
                                        .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 3))
                                                .executes(ctx -> applyPower(
                                                        ctx.getSource().getPlayerOrThrow(),
                                                        StringArgumentType.getString(ctx, "power"),
                                                        null,
                                                        IntegerArgumentType.getInteger(ctx, "level"),
                                                        -1
                                                ))
                                                .then(CommandManager.argument("seconds", IntegerArgumentType.integer(1, 86400))
                                                        .executes(ctx -> applyPower(
                                                                ctx.getSource().getPlayerOrThrow(),
                                                                StringArgumentType.getString(ctx, "power"),
                                                                null,
                                                                IntegerArgumentType.getInteger(ctx, "level"),
                                                                IntegerArgumentType.getInteger(ctx, "seconds")
                                                        ))
                                                )
                                        )
                                        .then(CommandManager.argument("type", StringArgumentType.word())
                                                .suggests(SUGGEST_ELEMENT)
                                                .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 3))
                                                        .executes(ctx -> applyPower(
                                                                ctx.getSource().getPlayerOrThrow(),
                                                                StringArgumentType.getString(ctx, "power"),
                                                                StringArgumentType.getString(ctx, "type"),
                                                                IntegerArgumentType.getInteger(ctx, "level"),
                                                                -1
                                                        ))
                                                        .then(CommandManager.argument("seconds", IntegerArgumentType.integer(1, 86400))
                                                                .executes(ctx -> applyPower(
                                                                        ctx.getSource().getPlayerOrThrow(),
                                                                        StringArgumentType.getString(ctx, "power"),
                                                                        StringArgumentType.getString(ctx, "type"),
                                                                        IntegerArgumentType.getInteger(ctx, "level"),
                                                                        IntegerArgumentType.getInteger(ctx, "seconds")
                                                                ))
                                                        )
                                                )
                                        )
                                )
                        )
                        .then(CommandManager.literal("reload")
                                .requires(src -> src.hasPermissionLevel(2))
                                .executes(ctx -> reloadOverrides(ctx.getSource()))
                        )
                        .then(CommandManager.literal("settings")
                                .requires(src -> src.hasPermissionLevel(2))
                                .executes(ctx -> openSettings(ctx.getSource().getPlayerOrThrow()))
                        )
        );
    }

    private static int showPowers(ServerPlayerEntity player) {
        Optional<ActiveMeal> mealOpt = ActiveMealManager.getActiveMeal(player.getUuid());
        if (mealOpt.isEmpty() || mealOpt.get().powers().isEmpty()) {
            player.sendMessage(Text.literal("[WTMI] No active Meal Powers.").formatted(Formatting.GRAY));
            return 0;
        }
        ActiveMeal meal = mealOpt.get();
        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        String remainingStr = meal.remainingTicks() == Integer.MAX_VALUE
                ? "∞"
                : ActiveMeal.formatDuration(meal.remainingTicks());
        player.sendMessage(Text.literal("[WTMI] Active Meal Powers (" + remainingStr + " remaining):")
                .formatted(Formatting.GOLD));
        for (CalculatedPower power : meal.powers()) {
            MutableText line = Text.literal(" - ").formatted(Formatting.DARK_GRAY)
                    .append(formatPowerText(power, settings));
            player.sendMessage(line);
        }
        return meal.powers().size();
    }

    private static int clearPowers(ServerCommandSource source, ServerPlayerEntity target) {
        ActiveMealManager.clearMeal(target);
        source.sendFeedback(() -> Text.literal("[WTMI] Cleared active Meal Powers for " + target.getName().getString() + ".")
                .formatted(Formatting.YELLOW), false);
        return 1;
    }

    private static int applyPower(ServerPlayerEntity player, String powerRaw, String typeRaw, int level, int seconds) {
        CalcPowerType powerType;
        try {
            powerType = CalcPowerType.fromId(powerRaw);
        } catch (IllegalArgumentException e) {
            player.sendMessage(Text.literal("[WTMI] Unknown power type: " + powerRaw).formatted(Formatting.RED));
            return 0;
        }

        CalcElementType elementType = null;
        if (!powerType.isTypeless()) {
            if (typeRaw == null || typeRaw.equalsIgnoreCase("none")) {
                player.sendMessage(Text.literal("[WTMI] Power " + powerType.id() + " requires an element type.").formatted(Formatting.RED));
                return 0;
            }
            try {
                elementType = CalcElementType.fromId(typeRaw);
            } catch (IllegalArgumentException e) {
                player.sendMessage(Text.literal("[WTMI] Unknown element type: " + typeRaw).formatted(Formatting.RED));
                return 0;
            }
        }

        CalculatedPower power = new CalculatedPower(powerType, elementType, level);
        PowerSettings settings = WtmiDataManager.getEffectivePowerSettings();
        if (seconds > 0) {
            ActiveMealManager.applyMeal(player, List.of(power), seconds * 20);
        } else {
            ActiveMealManager.applyMeal(player, List.of(power));
        }

        MutableText msg = Text.literal("[WTMI] Applied ").formatted(Formatting.GREEN)
                .append(formatPowerText(power, settings));
        if (seconds > 0) {
            msg.append(Text.literal(" for " + seconds + "s.").formatted(Formatting.GREEN));
        } else {
            msg.append(Text.literal(".").formatted(Formatting.GREEN));
        }
        player.sendMessage(msg);
        return 1;
    }

    private static MutableText formatPowerText(CalculatedPower power, PowerSettings settings) {
        MutableText text = Text.translatable("tooltip.wtmi.power." + power.powerType().id()).formatted(Formatting.AQUA);
        if (power.elementType() != null) {
            text.append(Text.literal(": ").formatted(Formatting.GRAY))
                    .append(Text.translatable("tooltip.wtmi.element." + power.elementType().id()).formatted(Formatting.YELLOW));
        }
        text.append(Text.literal(" Lv. " + power.level()).formatted(Formatting.GREEN));
        if (ActiveMealManager.isUnsupportedOn152(power.powerType())) {
            text.append(Text.literal(" ").append(Text.translatable("tooltip.wtmi.unsupported_1_5_2")).formatted(Formatting.DARK_GRAY));
        } else if (!settings.isPowerEnabled(power.powerType())) {
            text.append(Text.literal(" ").append(Text.translatable("tooltip.wtmi.disabled")).formatted(Formatting.DARK_GRAY));
        }
        return text;
    }

    private static int reloadOverrides(ServerCommandSource source) {
        WtmiSpawnTypeResolver.clearCache();
        WtmiDataManager.syncToAllPlayers();
        source.sendFeedback(() -> Text.literal("[WTMI] Synced WTMI settings and cleared spawn type cache. Use /reload to reload datapack JSON files.")
                .formatted(Formatting.GREEN), true);
        return 1;
    }

    private static int openSettings(ServerPlayerEntity player) {
        Consumer<ServerPlayerEntity> opener = settingsOpener;
        if (opener == null) {
            player.sendMessage(Text.literal("[WTMI] Admin Settings GUI is not registered yet.").formatted(Formatting.RED));
            return 0;
        }
        opener.accept(player);
        return 1;
    }
}
