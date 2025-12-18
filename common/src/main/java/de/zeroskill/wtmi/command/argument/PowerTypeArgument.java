package de.zeroskill.wtmi.command.argument;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.zeroskill.wtmi.enums.PowerType;

import java.util.Arrays;
import java.util.Collection;
import java.util.stream.Collectors;

public class PowerTypeArgument implements ArgumentType<PowerType> {

    private static final Collection<String> EXAMPLES =
            Arrays.stream(PowerType.values()).limit(3).map(Enum::name).collect(Collectors.toList());

    public static PowerTypeArgument powerType() {
        return new PowerTypeArgument();
    }

    public static PowerType get(CommandContext<?> ctx, String name) {
        return ctx.getArgument(name, PowerType.class);
    }

    @Override
    public PowerType parse(StringReader reader) throws CommandSyntaxException {
        String name = reader.readUnquotedString().toUpperCase();

        try {
            return PowerType.valueOf(name);
        } catch (IllegalArgumentException ex) {
            throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().createWithContext(reader);
        }
    }

    @Override
    public Collection<String> getExamples() {
        return EXAMPLES;
    }
}
