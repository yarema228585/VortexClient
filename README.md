# Vortex Launcher

Vortex Launcher is a Windows desktop front end for the Vortex Client Fabric development project. It launches Minecraft 26.3 using the local Gradle project and Java 27. The executable does not include Minecraft, and it does not work as a standalone game distribution.

## Features

- Start the client and view its local launch log.
- Import local mod JARs and enable or disable them by renaming files. Only use mods from sources you trust. A mod can execute code on your computer.
- Select a 64 × 64 PNG skin, choose wide or slim arms, or restore the default appearance. This affects your local client only.
- Open resource pack and world folders.

The accompanying client includes HUD widgets, graphics and sound settings, player highlighting, and Spotify controls. Its solo practice modules include automated attacks on hostile mobs, flight, extended reach and attribute changes. These modules are limited to the integrated server with LAN sharing disabled. Check server rules before using any client modifications online.

## Build and removal

Use Windows with the .NET Framework C# compiler and PowerShell. From the project root, run `.\launcher\BuildLauncher.ps1 -Stage` to create an unsigned test build under `build\launcher`. The script reads the version from build.gradle. The normal launcher must reside beside build.gradle and the Gradle wrapper. Launching the client runs the Gradle runClient task and can download dependencies and assets.

To remove the launcher, close the game and launcher and remove VortexLauncher.exe. Back up run/saves before removing the project. Skins and preferences are in run/config. Removing the launcher alone leaves these files intact.

## Privacy

Launcher logs, worlds, configuration and local skin files stay in the project directory. Keep them out of public source and release archives. Gradle, Fabric and Minecraft may contact external services for dependencies, game assets and online features. The Spotify integration opens Spotify links and uses Windows media sessions via PowerShell. Linking a browser targets its media session and may affect another tab. The launcher does not ask for a Spotify password.

## Code signing policy

This project is currently unsigned. No third-party signing approval or endorsement has been granted. Signing would cover the verified launcher build only. It would not authenticate user-installed mods, the Gradle project beside the executable, or downloaded dependencies.

## License

The original Vortex Client and Vortex Launcher code is available under the [MIT License](LICENSE). The Gradle Wrapper retains its own license. Minecraft and third-party dependencies remain subject to their respective licenses.
