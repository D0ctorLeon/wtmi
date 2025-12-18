package de.zeroskill.wtmi.command.argument;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.zeroskill.wtmi.enums.ElementType;

import java.util.Arrays;
import java.util.Collection;
import java.util.stream.Collectors;

public class ElementTypeArgument implements ArgumentType<ElementType> {

    private static final Collection<String> EXAMPLES =
            Arrays.stream(ElementType.values()).limit(3).map(Enum::name).collect(Collectors.toList());

    public static ElementTypeArgument elementType() {
        return new ElementTypeArgument();
    }

    public static ElementType get(CommandContext<?> ctx, String name) {
        return ctx.getArgument(name, ElementType.class);
    }

    @Override
    public ElementType parse(StringReader reader) throws CommandSyntaxException {
        String name = reader.readUnquotedString().toUpperCase();

        try {
            return ElementType.valueOf(name);
        } catch (IllegalArgumentException ex) {
            throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().createWithContext(reader);
        }
    }

    @Override
    public Collection<String> getExamples() {
        return EXAMPLES;
    }
}
