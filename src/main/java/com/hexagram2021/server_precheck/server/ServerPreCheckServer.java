package com.hexagram2021.server_precheck.server;

import java.util.List;
import java.util.UUID;

import com.hexagram2021.server_precheck.ServerPreCheck;
import com.hexagram2021.server_precheck.common.ModListPayload;
import com.hexagram2021.server_precheck.common.utils.SPCLogger;
import com.hexagram2021.server_precheck.server.config.Mismatch;
import com.hexagram2021.server_precheck.server.config.SPCServerConfig;
import com.hexagram2021.server_precheck.server.config.Settings;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;

/**
 * Server half. During the login phase the server sends one query to the client ("which mods do you have?") using
 * Fabric's login networking. The login only continues once the client answered, and a failed check disconnects the
 * player before they ever enter the world. No handshake or packet-codec mixins are needed.
 */
public final class ServerPreCheckServer implements DedicatedServerModInitializer {
	private static boolean warnedAboutMissingProfile;

	@Override
	public void onInitializeServer() {
		SPCServerConfig.load();

		ServerLoginConnectionEvents.QUERY_START.register((listener, server, sender, synchronizer) ->
				sender.sendPacket(ServerPreCheck.CHANNEL, ModListPayload.buildQuery()));
		ServerLoginNetworking.registerGlobalReceiver(ServerPreCheck.CHANNEL, ServerPreCheckServer::onResponse);

		SPCLogger.LOGGER.info("{} v{} is protecting your server!", ServerPreCheck.MOD_NAME, ServerPreCheck.MOD_VERSION);
	}

	/** Runs on a Netty thread; everything used here is immutable or thread-safe. */
	private static void onResponse(MinecraftServer server, ServerLoginPacketListenerImpl listener, boolean understood,
			FriendlyByteBuf buf, ServerLoginNetworking.LoginSynchronizer synchronizer, PacketSender responseSender) {
		Settings settings = SPCServerConfig.get();

		UUID uuid = null;
		String name = "unknown player";
		if ((Object) listener instanceof LoginProfileAccess access) {
			uuid = access.serverprecheck$getUuid();
			if (access.serverprecheck$getName() != null) {
				name = access.serverprecheck$getName();
			}
		}
		if (uuid == null) {
			warnAboutMissingProfile();
		} else if (settings.rules().isExempt(uuid)) {
			SPCLogger.LOGGER.info("Player {} ({}) is exempt from mod validation - allowing connection", name, uuid);
			return;
		}

		if (!understood) {
			SPCLogger.LOGGER.info("Rejected {} ({}): Server Pre-Check is not installed on the client", name, uuid);
			responseSender.disconnect(DisconnectMessageBuilder.buildNotInstalledMessage(settings));
			return;
		}

		ModListPayload.Response response;
		try {
			response = ModListPayload.readResponse(buf);
		} catch (RuntimeException e) {
			SPCLogger.LOGGER.warn("Rejected {} ({}): unreadable Server Pre-Check response ({})", name, uuid, e.getMessage());
			responseSender.disconnect(DisconnectMessageBuilder.buildInvalidResponseMessage());
			return;
		}
		if (response.protocolVersion() != ServerPreCheck.PROTOCOL_VERSION) {
			SPCLogger.LOGGER.info("Rejected {} ({}): incompatible Server Pre-Check protocol {} (server uses {})",
					name, uuid, response.protocolVersion(), ServerPreCheck.PROTOCOL_VERSION);
			responseSender.disconnect(DisconnectMessageBuilder.buildNotInstalledMessage(settings));
			return;
		}

		List<Mismatch> mismatches = settings.rules().evaluate(response.mods());
		if (mismatches.isEmpty()) {
			SPCLogger.LOGGER.debug("Accepted {} ({}) with {} mods (Server Pre-Check v{})",
					name, uuid, response.mods().size(), response.modVersion());
			return;
		}

		SPCLogger.LOGGER.info("Rejected {} ({}) due to mod validation failure: {}", name, uuid,
				mismatches.stream().map(m -> m.modId() + " [" + m.type() + "]").toList());
		Component message = DisconnectMessageBuilder.buildMismatchMessage(settings, mismatches);
		responseSender.disconnect(message);
	}

	private static synchronized void warnAboutMissingProfile() {
		if (!warnedAboutMissingProfile) {
			warnedAboutMissingProfile = true;
			SPCLogger.LOGGER.warn("Could not read the connecting player's profile; EXEMPT_PLAYERS cannot be applied. "
					+ "Mod validation still works, but exempt players are checked like everyone else.");
		}
	}
}
