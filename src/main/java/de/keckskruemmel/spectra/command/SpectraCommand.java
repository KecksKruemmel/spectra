package de.keckskruemmel.spectra.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import de.keckskruemmel.spectra.config.ConfigEntry;
import de.keckskruemmel.spectra.config.SpectraConfig;

public final class SpectraCommand {
	private static final SuggestionProvider<CommandSourceStack> KEYS = (context, builder) -> {
		SpectraConfig.FILE.entries().forEach(entry -> {
			if (entry.key().startsWith(builder.getRemaining())) {
				builder.suggest(entry.key());
			}
		});
		return builder.buildFuture();
	};

	private SpectraCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("spectra")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
		root.then(Commands.literal("list").executes(SpectraCommand::list));
		root.then(Commands.literal("reload").executes(SpectraCommand::reload));
		root.then(Commands.literal("reset").executes(SpectraCommand::resetAll));
		root.then(Commands.literal("get")
				.then(Commands.argument("key", StringArgumentType.word()).suggests(KEYS).executes(SpectraCommand::get)));
		root.then(Commands.literal("set")
				.then(Commands.argument("key", StringArgumentType.word()).suggests(KEYS)
						.then(Commands.argument("value", StringArgumentType.word()).executes(SpectraCommand::set))));
		dispatcher.register(root);
	}

	private static int list(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		for (ConfigEntry<?> entry : SpectraConfig.FILE.entries()) {
			source.sendSuccess(() -> Component.literal(entry.key() + " = " + entry.display()), false);
		}
		return SpectraConfig.FILE.entries().size();
	}

	private static int get(CommandContext<CommandSourceStack> context) {
		String key = StringArgumentType.getString(context, "key");
		return SpectraConfig.FILE.find(key).map(entry -> {
			context.getSource().sendSuccess(() -> Component.literal(entry.key() + " = " + entry.display() + " (" + entry.describeRange() + ", default " + entry.fallback() + ")"), false);
			return 1;
		}).orElseGet(() -> unknown(context, key));
	}

	private static int set(CommandContext<CommandSourceStack> context) {
		String key = StringArgumentType.getString(context, "key");
		String value = StringArgumentType.getString(context, "value");
		return SpectraConfig.FILE.find(key).map(entry -> {
			if (!entry.parse(value)) {
				context.getSource().sendFailure(Component.literal(value + " is not valid for " + key + " (" + entry.describeRange() + ")"));
				return 0;
			}
			SpectraConfig.FILE.save();
			context.getSource().sendSuccess(() -> Component.literal(entry.key() + " = " + entry.display()), true);
			return 1;
		}).orElseGet(() -> unknown(context, key));
	}

	private static int reload(CommandContext<CommandSourceStack> context) {
		SpectraConfig.load();
		context.getSource().sendSuccess(() -> Component.literal("Reloaded spectra.json"), true);
		return 1;
	}

	private static int resetAll(CommandContext<CommandSourceStack> context) {
		SpectraConfig.FILE.resetAll();
		SpectraConfig.FILE.save();
		context.getSource().sendSuccess(() -> Component.literal("Server settings are back to their defaults"), true);
		return 1;
	}

	private static int unknown(CommandContext<CommandSourceStack> context, String key) {
		context.getSource().sendFailure(Component.literal("Unknown setting " + key + ", try /spectra list"));
		return 0;
	}
}
