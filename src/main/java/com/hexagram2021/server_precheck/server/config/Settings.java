package com.hexagram2021.server_precheck.server.config;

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
