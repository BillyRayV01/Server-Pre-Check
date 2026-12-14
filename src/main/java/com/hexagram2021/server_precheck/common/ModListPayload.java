package com.hexagram2021.server_precheck.common;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import com.hexagram2021.server_precheck.ServerPreCheck;

import io.netty.buffer.Unpooled;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Wire format of the login query / response, plus the (cached) list of locally installed mod ids.
 *
 * <pre>
 * server -> client query:    varint protocolVersion
 * client -> server response: varint protocolVersion, utf modVersion, varint count, count x utf modId
 * </pre>
 */
public final class ModListPayload {
	public static final int MAX_MODS = 4096;
	public static final int MAX_ID_LENGTH = 128;
	private static final int MAX_VERSION_LENGTH = 64;
	/** Everything a legitimate Fabric mod id can contain. Anything else is rejected as malformed. */
	private static final Pattern VALID_ID = Pattern.compile("[A-Za-z0-9._-]{1," + MAX_ID_LENGTH + "}");

	private static volatile List<String> localMods;

	private ModListPayload() {
	}

	public record Response(int protocolVersion, String modVersion, List<String> mods) {
	}

	/** Mod ids of the local game, lower-case, de-duplicated and sorted. Computed once. */
	public static List<String> localMods() {
		List<String> cached = localMods;
		if (cached == null) {
			List<String> ids = new ArrayList<>();
			for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
				ids.add(mod.getMetadata().getId().toLowerCase(Locale.ROOT));
			}
			cached = ids.stream().distinct().sorted().toList();
			localMods = cached;
		}
		return cached;
	}

	public static FriendlyByteBuf buildQuery() {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(4));
		buf.writeVarInt(ServerPreCheck.PROTOCOL_VERSION);
		return buf;
	}

	public static FriendlyByteBuf buildResponse(Collection<String> mods) {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(32 + mods.size() * 24));
		buf.writeVarInt(ServerPreCheck.PROTOCOL_VERSION);
		buf.writeUtf(ServerPreCheck.MOD_VERSION, MAX_VERSION_LENGTH);
		buf.writeVarInt(mods.size());
		for (String mod : mods) {
			buf.writeUtf(mod, MAX_ID_LENGTH);
		}
		return buf;
	}

	/**
	 * Reads and strictly validates a client response. The client is untrusted, so the size is capped and every id
	 * must look like a real mod id (this also keeps control characters out of the disconnect message).
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static Response readResponse(FriendlyByteBuf buf) {
		int protocol = buf.readVarInt();
		String modVersion = buf.readUtf(MAX_VERSION_LENGTH);
		int count = buf.readVarInt();
		if (count < 0 || count > MAX_MODS) {
			throw new IllegalArgumentException("Invalid mod count: " + count);
		}
		List<String> mods = new ArrayList<>(count);
		for (int i = 0; i < count; ++i) {
			String id = buf.readUtf(MAX_ID_LENGTH);
			if (!VALID_ID.matcher(id).matches()) {
				throw new IllegalArgumentException("Invalid mod id in response");
			}
			mods.add(id.toLowerCase(Locale.ROOT));
		}
		return new Response(protocol, modVersion, mods);
	}
}
