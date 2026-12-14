package com.hexagram2021.server_precheck.server.config;

/** One fully parsed snapshot of the config file. */
public record Settings(
		RuleSet rules,
		String modpackName,
		String customDisconnectMessage,
		String msgHeader,
		String msgUnauthorizedHeader,
		String msgMissingHeader,
		String msgModEntry,
		String msgModpackInstruction,
		String msgContactAdmin,
		String msgNotInstalled) {
}
