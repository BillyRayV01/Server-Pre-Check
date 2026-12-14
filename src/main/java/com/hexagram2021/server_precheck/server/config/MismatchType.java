package com.hexagram2021.server_precheck.server.config;

public enum MismatchType {
	/** A mod listed in CLIENT_MOD_NECESSARY is missing on the client. */
	UNINSTALLED_BUT_SHOULD_INSTALL,
	/** The client has a mod that is blacklisted (or not whitelisted). */
	INSTALLED_BUT_SHOULD_NOT_INSTALL
}
