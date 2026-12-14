package com.hexagram2021.server_precheck.client.command;

import java.util.List;

import com.hexagram2021.server_precheck.common.ModListPayload;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** {@code /serverprecheck list | count | build whitelist} (client side only). */
public final class ServerPreCheckClientCommand {
	private static final int PREVIEW_MODS = 5;

	private ServerPreCheckClientCommand() {
	}

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(ClientCommands.literal("serverprecheck")
				.then(ClientCommands.literal("list").executes(ServerPreCheckClientCommand::executeList))
				.then(ClientCommands.literal("count").executes(ServerPreCheckClientCommand::executeCount))
				.then(ClientCommands.literal("build")
						.then(ClientCommands.literal("whitelist").executes(ServerPreCheckClientCommand::executeBuildWhitelist))));
	}

	private static int executeList(CommandContext<FabricClientCommandSource> context) {
		List<String> mods = ModListPayload.localMods();
		FabricClientCommandSource source = context.getSource();
		source.sendFeedback(Component.literal("=== Installed Mods (" + mods.size() + ") ===").withStyle(ChatFormatting.GREEN));
		for (String mod : mods) {
			source.sendFeedback(Component.literal(" - " + mod).withStyle(ChatFormatting.GRAY));
		}
		return mods.size();
	}

	private static int executeCount(CommandContext<FabricClientCommandSource> context) {
		int count = ModListPayload.localMods().size();
		context.getSource().sendFeedback(Component.literal("You have " + count + " mods installed.").withStyle(ChatFormatting.GREEN));
		return count;
	}

	private static int executeBuildWhitelist(CommandContext<FabricClientCommandSource> context) {
		List<String> mods = ModListPayload.localMods();
		StringBuilder clipboard = new StringBuilder();
		for (int i = 0; i < mods.size(); ++i) {
			if (i > 0) {
				clipboard.append(", ");
			}
			clipboard.append('"').append(mods.get(i)).append('"');
		}

		FabricClientCommandSource source = context.getSource();
		source.getClient().keyboardHandler.setClipboard(clipboard.toString());

		StringBuilder preview = new StringBuilder();
		for (int i = 0; i < Math.min(PREVIEW_MODS, mods.size()); ++i) {
			if (i > 0) {
				preview.append(", ");
			}
			preview.append('"').append(mods.get(i)).append('"');
		}
		if (mods.size() > PREVIEW_MODS) {
			preview.append(", ... (").append(mods.size() - PREVIEW_MODS).append(" more)");
		}

		source.sendFeedback(Component.literal("Copied " + mods.size() + " mod IDs to clipboard!").withStyle(ChatFormatting.GREEN));
		source.sendFeedback(Component.literal("Paste into your config file's CLIENT_MOD_WHITELIST array:").withStyle(ChatFormatting.YELLOW));
		source.sendFeedback(Component.literal(preview.toString()).withStyle(ChatFormatting.GRAY));
		return mods.size();
	}
}
