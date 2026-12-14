package com.hexagram2021.server_precheck;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

/** Common entrypoint. Holds the constants shared by the client and the server half of the mod. */
public final class ServerPreCheck implements ModInitializer {
	public static final String MODID = "server_precheck";
	public static final String MOD_NAME = "Server Pre-Check";
	public static final String MOD_VERSION = FabricLoader.getInstance()
			.getModContainer(MODID)
			.orElseThrow()
			.getMetadata()
			.getVersion()
			.getFriendlyString();

	/** Login-phase query channel used to ask a connecting client for its mod list. */
	public static final Identifier CHANNEL = Identifier.fromNamespaceAndPath(MODID, "modlist");

	/** Bumped whenever the wire format of the query/response changes. */
	public static final int PROTOCOL_VERSION = 1;

	@Override
	public void onInitialize() {
		// Nothing to do: the client and server entrypoints register their own handlers.
	}
}
