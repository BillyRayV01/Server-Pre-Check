package com.hexagram2021.server_precheck.server.config;

public enum MismatchType {
	//missing
	UNINSTALLED_BUT_SHOULD_INSTALL,
	//blackisted client mod or not whitelisted
	INSTALLED_BUT_SHOULD_NOT_INSTALL
}
