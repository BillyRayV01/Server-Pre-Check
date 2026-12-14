package com.hexagram2021.server_precheck.mixin;

import java.util.UUID;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.hexagram2021.server_precheck.server.LoginProfileAccess;
import com.mojang.authlib.GameProfile;

import net.minecraft.server.network.ServerLoginPacketListenerImpl;

/**
 * The only mixin left. It remembers the authenticated profile of a connecting player so that the login query
 * response handler can honour EXEMPT_PLAYERS. If this injection ever fails to apply, the mod keeps working and only
 * exemptions are disabled (players are then checked like everybody else).
 */
@Mixin(ServerLoginPacketListenerImpl.class)
public abstract class ServerLoginPacketListenerImplMixin implements LoginProfileAccess {
	@Unique
	private volatile UUID serverprecheck$uuid;
	@Unique
	private volatile String serverprecheck$name;

	@Inject(method = "startClientVerification", at = @At("HEAD"), require = 0)
	private void serverprecheck$captureProfile(GameProfile profile, CallbackInfo ci) {
		this.serverprecheck$uuid = profile.id();
		this.serverprecheck$name = profile.name();
	}

	@Override
	public UUID serverprecheck$getUuid() {
		return this.serverprecheck$uuid;
	}

	@Override
	public String serverprecheck$getName() {
		return this.serverprecheck$name;
	}
}
