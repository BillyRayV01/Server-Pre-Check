package com.hexagram2021.server_precheck.server;

import java.util.UUID;

/**
 * Implemented (via mixin) by the vanilla login listener so the response handler can see who is connecting.
 * Both getters return {@code null} until the profile is known (or if the mixin injection did not apply).
 */
public interface LoginProfileAccess {
	UUID serverprecheck$getUuid();

	String serverprecheck$getName();
}
