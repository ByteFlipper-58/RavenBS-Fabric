# RavenBS-Fabric 1.1.0

![RavenBS Client](img/screenshot_0.png)
[![License](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Version](https://img.shields.io/badge/version-1.1.0-44ac40)](https://github.com/ByteFlipper-58/RavenBS-Fabric/releases)
[![Stars](https://img.shields.io/github/stars/ByteFlipper-58/RavenBS-Fabric?style=flat&logo=github&color=ffd840)](https://github.com/ByteFlipper-58/RavenBS-Fabric/stargazers)

## Description
**RavenBS-Fabric** is a Fabric-based utility client and a port of [Raven bS++](https://github.com/OlziYT/RavenBS-Plus-Plus). The project is being migrated to one shared codebase for Minecraft 1.16.5 through 1.21.11. Configured build targets are listed below; release support additionally requires runtime smoke tests.

| Minecraft | Status | Java |
| :--- | :--- | :--- |
| 1.20.1 | Build verified; runtime smoke pending | 17+ |
| 1.21.11 | Build verified; runtime smoke pending | 21+ |

## Installation
1. Download and install **[Fabric Loader](https://fabricmc.net/)** for the exact Minecraft version of the selected JAR.
2. (Recommended) Install **Fabric API**.
3. Download the JAR whose name ends in `+mc<your Minecraft version>.jar` from [Releases](https://github.com/ByteFlipper-58/RavenBS-Fabric/releases).
4. Place the JAR file in your `.minecraft/mods` folder.
5. Launch Minecraft with Fabric.

## ⚙️ Configuration
RavenBS-Fabric uses a JSON-based configuration system.
*   **Config Location:** `.minecraft/keystrokesmod/profiles/`
*   **Default Profile:** `default`
*   **Load Config:** Use command `.config load <name>` (e.g. `.config load legit`)
*   **Share Configs:** Simply copy `.json` files to the profiles folder.

## 💻 Chat Commands

| Command | Description | Example |
| :--- | :--- | :--- |
| `.bind <module> <key>` | Bind a module to a key. | `.bind KillAura R` |
| `.toggle <module>` | Toggle a module. | `.toggle HUD` |
| `.friend add/remove <name>` | Add or remove a friend (KillAura ignores friends). | `.friend add Alex` |
| `.friend list` | Show your friends list. | `.friend list` |
| `.config save/load <name>` | Save or load a config profile. | `.config save legit` |
| `.config list` | List available profiles. | `.config list` |
| `.updatecheck on/off/status` | Enable/disable or check the update checker. | `.updatecheck status` |
| `.debug` | Show server context and module diagnostics. | `.debug` |
| `.help` | Show all commands. | `.help` |

You can disable the update checker at any time with `.updatecheck off` and re-enable it with `.updatecheck on`.

## Development

### Prerequisites
- [JDK 21 LTS](https://adoptium.net/temurin/releases/?version=21) (for compilation)
- No separate Gradle installation is required: use the included Gradle Wrapper.

### Building the project
```bash
# Clone the repository
git clone https://github.com/ByteFlipper-58/RavenBS-Fabric.git   
cd RavenBS-Fabric

# Build, test and collect release JARs for every configured target
./gradlew clean build --no-daemon

# Or build one target only
./gradlew :1.20.1:remapJar --no-daemon
./gradlew :1.21.11:remapJar --no-daemon
```

The aggregate release directory is `build/libs/`. Every production artifact includes its Minecraft target in the filename, for example `raven-bs-fabric-1.1.0+mc1.20.1.jar`. Do not put files ending in `-dev.jar` or `-sources.jar` in the Minecraft `mods` folder.

Version coordinates live in `gradle/versions/<minecraft>.properties`. Shared sources remain under `src/`; Stonecutter exposes them to each version subproject and handles narrowly scoped version branches where Minecraft APIs differ.

### IDE Setup
The project uses Gradle to manage dependencies and configuration. You can import the project into IntelliJ IDEA or Eclipse.

## Contributing
1. Fork the project
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add some amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## Versioning
We use [semantic versioning](https://semver.org/). For available versions, see the [tags on this repository](https://github.com/ByteFlipper-58/RavenBS-Fabric/tags).

## Credits
*   **[ByteFlipper](https://github.com/ByteFlipper-58)** - *Main Developer / Fabric Port*
*   **[OlziYT](https://github.com/OlziYT)** - *Original [Raven bS++](https://github.com/OlziYT/RavenBS-Plus-Plus) Developer*
*   **Raven b+ Team** - *Original Base Client*

## License
This project is licensed under the GNU General Public License v3.0 (GPLv3).
Copyright (c) 2026 ByteFlipper.
See the [LICENSE](LICENSE) file for details.
