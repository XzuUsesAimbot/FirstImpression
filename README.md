![FirstImpression](assets/banner.png)

<div align="center">

# FirstImpression

**Make every arrival unforgettable.**

![Version](https://img.shields.io/badge/Version-1.2.0-blue)
![Java](https://img.shields.io/badge/Java-21-orange)
![Paper](https://img.shields.io/badge/Paper-1.21.11-purple)
![Status](https://img.shields.io/badge/Status-Manually%20Tested-green)

Developed by **XzuDev**
[![Download](https://img.shields.io/badge/Download-FirstImpression%20v1.2.0-419aff?style=for-the-badge&logo=github)](https://github.com/XzuUsesAimbot/FirstImpression/releases/latest)
[Features](#features) • [Showcase](#showcase) • [Installation](#installation) • [Commands](#commands)

</div>

---

## Overview

FirstImpression is a customizable Minecraft welcome plugin designed to create a memorable experience for players joining your server.

Combining animated RGB gradients, bold welcome titles, colorful particle spirals and customizable sounds, FirstImpression transforms an ordinary login into an immersive welcome experience.

## Features

- Animated RGB gradient titles and subtitles.
- Customizable bold text formatting.
- Smooth fade-in and fade-out transitions.
- Blue and purple particle spiral effects.
- Customizable welcome sounds.
- Separate first-time and returning player greetings.
- Configurable animation speed and duration.
- Individual feature toggles.
- Live configuration reloads without restarting.
- Configuration validation and permission checks.
- Private welcome effects without additional public chat spam.

## Showcase

### Animated Welcome Screen

![Welcome Screen](assets/welcome-screen.png)

### Particle Effects

![Particle Effects](assets/particle-effects.png)

### Gameplay Demonstration

[▶ Watch the full gameplay demonstration](assets/gameplay.mp4)

### Live Configuration Reload

![Live Reload](assets/live-reload.png)

Modify your configuration and apply changes without restarting your Minecraft server.

## Requirements

| Requirement | Version |
|---|---|
| Minecraft | 1.21.11 |
| Server Software | Paper |
| Java | 21 |
| Plugin Version | 1.2.0 |

## Installation

1. Visit the [Releases](../../releases) page.
2. Download FirstImpression-1.2.0.jar.
3. Place the JAR inside your server's plugins folder.
4. Start your Minecraft server.
5. Customize the generated config.yml.
6. Apply configuration changes using /fi reload.

## Commands

| Command | Description |
|---|---|
| `/firstimpression reload` | Reload the configuration |
| `/fi reload` | Short command alias |

Legacy commands `/welcomeplugin reload` and `/wp reload` are also supported.

## Permissions

| Permission | Description | Default |
|---|---|---|
| `firstimpression.reload` | Reload plugin settings | OP |
| `welcomeplugin.reload` | Legacy reload permission | OP |

## Configuration

FirstImpression allows server owners to customize:

- Welcome messages and player placeholders.
- RGB gradient colors.
- Title and subtitle formatting.
- Animation speed and frequency.
- Welcome sound, volume and pitch.
- Particle colors, density, radius and duration.

[View the complete default configuration](src/main/resources/config.yml).

## Building from Source

Requirements: Java 21 and Maven.

```bash
mvn clean package
```

The compiled JAR will appear inside the target directory.

## Compatibility and Testing

FirstImpression has been manually tested on Paper 1.21.11 with Java 21.

Automated testing and large-server stress testing have not yet been performed.

## License

FirstImpression is licensed under the GNU General Public License v3.0.

Copyright © 2026 XzuDev.

See the [LICENSE](LICENSE) file for full license terms.


## Support

Found a bug or have a suggestion?

Submit an issue through the [Issues](../../issues) page.

---

<div align="center">

<img src="assets/logo.png" width="100" alt="FirstImpression Logo">

**FirstImpression by XzuDev**

Minecraft Plugin & Server Development

</div>
