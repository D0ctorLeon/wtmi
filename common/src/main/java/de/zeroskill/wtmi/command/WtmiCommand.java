package de.zeroskill.wtmi.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import de.zeroskill.wtmi.calculator.CalcElementType;
import de.zeroskill.wtmi.calculator.CalcPowerType;
import de.zeroskill.wtmi.calculator.CalculatedPower;
import de.zeroskill.wtmi.cobblemon.spawning.WtmiSpawnTypeResolver;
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
 *   <li>{@code /wtmi apply <power> <type|none> <level>} (or {@code /wtmi apply egg_power <level>}) — OP helper to apply a Meal Power directly</li>
 *   <li>{@code /wtmi give <power> <type|none> <level> [seconds]} (or {@code /wtmi give egg_power <level> [seconds]}) — OP helper to apply a Meal Power with optional duration</li>
 *   <li>{@code /wtmi reload} — OP command to re-sync WTMI runtime overrides and clear spawn caches</li>
 *   <li>{@code /wtmi settings} — OP command to open the Admin Settings GUI (registered via {@link #setSettingsOpener})</li>
 * </ul>
 */
public final class WtmiCommand {
    private static volatile Consumer<ServerPlayerEntity> settingsOpener;

    private static final List<String> POWER_IDS = Arrays.stream(CalcPowerType.values())
            .map(CalcPowerType::id)
            .toList();

    private static final List<String> TYPE_IDS_WITH_NONE = buildTypeIdsWithNone();

    private static List<String> buildTypeIdsWithNone() {
        List<String> list = new ArrayList<>(CalcElementType.values().length + 1);
        for (CalcElementType type : CalcElementType.values()) {
            list.add(type.id());
        }
        list.add("none");
        return List.copyOf(list);
    }

    private static final SuggestionProvider<ServerCommandSource> POWER_SUGGESTIONS =
            (ctx, builder) -> CommandSource.suggestMatching(POWER_IDS, builder);

    private static final SuggestionProvider<ServerCommandSource> TYPE_SUGGESTIONS =
            (ctx, builder) -> CommandSource.suggestMatching(TYPE_IDS_WITH_NONE, builder);

    private WtmiCommand() {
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
                                        .suggests(POWER_SUGGESTIONS)
                                        .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 3))
                                                .executes(ctx -> applyTypelessPower(
                                                        ctx.getSource().getPlayerOrThrow(),
                                                        StringArgumentType.getString(ctx, "power"),
                                                        IntegerArgumentType.getInteger(ctx, "level"),
                                                        -1
                                                ))
                                        )
                                        .then(CommandManager.argument("type", StringArgumentType.word())
                                                .suggests(TYPE_SUGGESTIONS)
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
                                        .suggests(POWER_SUGGESTIONS)
                                        .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 3))
                                                .executes(ctx -> applyTypelessPower(
                                                        ctx.getSource().getPlayerOrThrow(),
                                                        StringArgumentType.getString(ctx, "power"),
                                                        IntegerArgumentType.getInteger(ctx, "level"),
                                                        -1
                                                ))
                                                .then(CommandManager.argument("seconds", IntegerArgumentType.integer(1, 86400))
                                                        .executes(ctx -> applyTypelessPower(
                                                                ctx.getSource().getPlayerOrThrow(),
                                                                StringArgumentType.getString(ctx, "power"),
                                                                IntegerArgumentType.getInteger(ctx, "level"),
                                                                IntegerArgumentType.getInteger(ctx, "seconds")
                                                        ))
                                                )
                                        )
                                        .then(CommandManager.argument("type", StringArgumentType.word())
                                                .suggests(TYPE_SUGGESTIONS)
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
        player.sendMessage(Text.literal("[WTMI] Active Meal Powers (" + ActiveMeal.formatDuration(meal.remainingTicks()) + " remaining):")
                .formatted(Formatting.GOLD));
        for (CalculatedPower power : meal.powers()) {
            MutableText line = Text.literal(" - ").formatted(Formatting.DARK_GRAY)
                    .append(formatPower(power));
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

    private static int applyTypelessPower(ServerPlayerEntity player, String powerRaw, int level, int seconds) {
        CalcPowerType powerType;
        try {
            powerType = CalcPowerType.fromId(powerRaw);
        } catch (IllegalArgumentException e) {
            player.sendMessage(Text.literal("[WTMI] Unknown power type: " + powerRaw).formatted(Formatting.RED));
            return 0;
        }
        if (!powerType.isTypeless()) {
            player.sendMessage(Text.literal("[WTMI] Power " + powerType.id() + " requires an element type (e.g. fire, water).").formatted(Formatting.RED));
            return 0;
        }
        return applyPower(player, powerRaw, "none", level, seconds);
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
            try {
                elementType = CalcElementType.fromId(typeRaw);
            } catch (IllegalArgumentException e) {
                player.sendMessage(Text.literal("[WTMI] Unknown element type: " + typeRaw).formatted(Formatting.RED));
                return 0;
            }
        }

        CalculatedPower power = new CalculatedPower(powerType, elementType, level);
        MutableText feedback = Text.literal("[WTMI] Applied ").formatted(Formatting.GREEN)
                .append(formatPower(power));
        if (seconds > 0) {
            ActiveMealManager.applyMeal(player, List.of(power), seconds * 20);
            feedback.append(Text.literal(" (" + ActiveMeal.formatDuration(seconds * 20) + ").").formatted(Formatting.GREEN));
        } else {
            ActiveMealManager.applyMeal(player, List.of(power));
            feedback.append(Text.literal(".").formatted(Formatting.GREEN));
        }
        player.sendMessage(feedback);
        return 1;
    }

    private static MutableText formatPower(CalculatedPower power) {
        MutableText text = Text.translatable("tooltip.wtmi.power." + power.powerType().id()).formatted(Formatting.AQUA);
        if (power.elementType() != null) {
            text.append(Text.literal(": ").formatted(Formatting.GRAY))
                    .append(Text.translatable("tooltip.wtmi.element." + power.elementType().id()).formatted(Formatting.YELLOW));
        }
        text.append(Text.literal(" Lv. " + power.level()).formatted(Formatting.GREEN));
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
