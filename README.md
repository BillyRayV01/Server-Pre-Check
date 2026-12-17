# Server Pre-Check for Minecraft 26.3 (Fabric)

<img width="240" height="240" alt="pixil-frame-0(1)" src="https://github.com/user-attachments/assets/13cf67ad-a9e7-4ab2-a10f-97fecde94bc9" />

New implementation created and maintained by [BillyRayV01](https://github.com/BillyRayV01). Original idea by calebcsimmons.

Functionality of Server Pre-Check for to Minecraft 26.3. Required on the server and on every client. The client reports its
mod ids while logging in and the server compares them with the blacklist / whitelist and disconnects the player
before they enter the world if they are using mods not allowed by server.

## How to Run

Please download the server_precheck.zip. Do not download from the green code button unless you want the code and want to do the build yourself. If you are just trying to use the mode get the zip from the list of files. It is near the bottom. I am waiting to get approved on modrinth so I will update this when they approve the mod.

## Building

Requirements: JDK 25 and Gradle 9.8+ (Minecraft 26.x needs Java 25).

    gradle build

The mod jar is `build/libs/server_precheck-1.1.0+26.3.jar`.

## New Features

- **Less mixins.**
  - The old version appended the mod list to the handshake packet through four mixins
    (handshake packet codec, connection, handshake listener, login listener). 
  - That is not as efficient and rely on Minecraft internals that change almost every release. 
  - The mod list is now requested during login through Fabric API's login
    networking. Fabric API is therefore required.
- **Last mixin**
  - (login listener), used to read the player's UUID for `EXEMPT_PLAYERS`. 
  - For admins on server bypasses the restrictions of the mod.
- **Hot reload.** 
  - Saving the config file applies it to the next login, no restart. 
  - A broken file is reported in the log and the last good settings stay active.
- **Wildcards** 
  - In all mod id lists `"fabric-*"`, `"*xray*"`, `"hack-?"` (case-insensitive).
  - Mods listed in `CLIENT_MOD_NECESSARY` are implicitly allowed in whitelist mode.
  - Faster matching (hash sets instead of repeated list scans), validated and size-capped client input, and the
    disconnect screen lists at most 12 mods ("... and N more").
  - Missing config keys are added automatically; existing values are never changed.
