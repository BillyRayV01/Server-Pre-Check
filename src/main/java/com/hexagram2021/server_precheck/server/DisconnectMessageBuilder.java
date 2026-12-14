package com.hexagram2021.server_precheck.server;

import java.util.List;

import com.hexagram2021.server_precheck.server.config.Mismatch;
import com.hexagram2021.server_precheck.server.config.MismatchType;
import com.hexagram2021.server_precheck.server.config.Settings;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class DisconnectMessageBuilder {
	/** The disconnect screen is small; never dump hundreds of mod ids into it. */
	private static final int MAX_LISTED = 12;

	private DisconnectMessageBuilder() {
	}

	public static Component buildMismatchMessage(Settings settings, List<Mismatch> mismatches) {
		if (!settings.customDisconnectMessage().isEmpty()) {
			return Component.literal(settings.customDisconnectMessage());
		}

		List<String> unauthorized = idsOf(mismatches, MismatchType.INSTALLED_BUT_SHOULD_NOT_INSTALL);
		List<String> missing = idsOf(mismatches, MismatchType.UNINSTALLED_BUT_SHOULD_INSTALL);

		MutableComponent reason = Component.translatable(settings.msgHeader());
		if (!unauthorized.isEmpty()) {
			reason.append(Component.translatable(settings.msgUnauthorizedHeader()));
			appendEntries(reason, settings, unauthorized);
		}
		if (!missing.isEmpty()) {
			reason.append(Component.translatable(settings.msgMissingHeader()));
			appendEntries(reason, settings, missing);
		}
		if (!settings.modpackName().isEmpty()) {
			reason.append(Component.translatable(settings.msgModpackInstruction()));
			reason.append(Component.literal(settings.modpackName()));
		} else {
			reason.append(Component.translatable(settings.msgContactAdmin()));
		}
		return reason;
	}

	public static Component buildNotInstalledMessage(Settings settings) {
		if (!settings.customDisconnectMessage().isEmpty()) {
			return Component.literal(settings.customDisconnectMessage());
		}
		return Component.translatable(settings.msgNotInstalled());
	}

	public static Component buildInvalidResponseMessage() {
		return Component.literal("Connection rejected: invalid Server Pre-Check response");
	}

	private static List<String> idsOf(List<Mismatch> mismatches, MismatchType type) {
		return mismatches.stream().filter(m -> m.type() == type).map(Mismatch::modId).toList();
	}

	private static void appendEntries(MutableComponent target, Settings settings, List<String> ids) {
		int shown = Math.min(ids.size(), MAX_LISTED);
		for (int i = 0; i < shown; ++i) {
			target.append(Component.translatable(settings.msgModEntry(), ids.get(i)));
		}
		if (ids.size() > shown) {
			target.append(Component.literal("  ... and " + (ids.size() - shown) + " more\n"));
		}
	}
}
