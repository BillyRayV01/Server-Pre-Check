# Server Pre-Check for Minecraft 26.3 (Fabric)

<img width="240" height="240" alt="pixil-frame-0(1)" src="https://github.com/user-attachments/assets/13cf67ad-a9e7-4ab2-a10f-97fecde94bc9" />

Maintained by [BillyRayV01](https://github.com/BillyRayV01). Originally created by calebcsimmons.

Port of Server Pre-Check to Minecraft 26.3. Required on the server and on every client. The client reports its
mod ids while logging in; the server compares them with the blacklist / whitelist and disconnects the player
before they enter the world.

Usage, commands and the config file are the same as before (`config/server_precheck-config.json`).

## Building

Requirements: JDK 25 and Gradle 9.8+ (Minecraft 26.x needs Java 25).

    gradle build

The mod jar is `build/libs/server_precheck-1.1.0+26.3.jar` (ignore the `-sources` jar).

No local setup? Push this folder to a GitHub repository: the included workflow (`.github/workflows/build.yml`)
builds the jar and attaches it to the run as an artifact.

## What changed compared to the 1.21.11 version

- **No more packet mixins.** The old version appended the mod list to the handshake packet through four mixins
  (handshake packet codec, connection, handshake listener, login listener). Those hook deep Minecraft internals
  that change almost every release. The mod list is now requested during login through Fabric API's login
  networking, which is a stable public API. Fabric API is therefore required (it was optional before).
- **One mixin left** (login listener), only used to read the player's UUID for `EXEMPT_PLAYERS`. If it ever stops
  applying the mod still works and logs one warning; exemptions are just inactive until it is fixed.
- **Hot reload.** Saving the config file applies it to the next login, no restart. A broken file is reported in the
  log and the last good settings stay active.
- **Wildcards** in all mod id lists, e.g. `"fabric-*"`, `"*xray*"`, `"hack-?"` (case-insensitive).
- Mods listed in `CLIENT_MOD_NECESSARY` are implicitly allowed in whitelist mode.
- Faster matching (hash sets instead of repeated list scans), validated and size-capped client input, and the
  disconnect screen lists at most 12 mods ("... and N more").
- Missing config keys are added automatically; existing values are never changed.
