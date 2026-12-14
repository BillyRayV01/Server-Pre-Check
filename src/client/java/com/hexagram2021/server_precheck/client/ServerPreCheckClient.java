package com.hexagram2021.server_precheck.client;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.hexagram2021.server_precheck.ServerPreCheck;
import com.hexagram2021.server_precheck.client.command.ServerPreCheckClientCommand;
import com.hexagram2021.server_precheck.common.ModListPayload;
import com.hexagram2021.server_precheck.common.utils.SPCLogger;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;

/** Client half: answers the server's login query with the list of installed mod ids. */
public final class ServerPreCheckClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientLoginNetworking.registerGlobalReceiver(ServerPreCheck.CHANNEL, (client, handler, buf, listenerAdder) -> {
			List<String> mods = ModListPayload.localMods();
			SPCLogger.LOGGER.info("{} v{} from the client! Modlist: {}", ServerPreCheck.MOD_NAME, ServerPreCheck.MOD_VERSION, mods);
			return CompletableFuture.completedFuture(ModListPayload.buildResponse(mods));
		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
				ServerPreCheckClientCommand.register(dispatcher));
	}
}
