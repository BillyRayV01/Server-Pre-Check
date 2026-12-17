package com.hexagram2021.server_precheck;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

public final class ServerPreCheck implements ModInitializer {
	public static final String MODID = "server_precheck";
	public static final String MOD_NAME = "Server Pre-Check";
	public static final String MOD_VERSION = FabricLoader.getInstance()
			.getModContainer(MODID)
			.orElseThrow()
			.getMetadata()
			.getVersion()
			.getFriendlyString();

	public static final Identifier CHANNEL = Identifier.fromNamespaceAndPath(MODID, "modlist");

	public static final int PROTOCOL_VERSION = 1;

	@Override
	public void onInitialize() {
		//nothing
	}
}
