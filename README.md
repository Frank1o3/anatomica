# Anatomica

Anatomica adds customizable body shapes and physics-driven mesh attachments to player models. Players can edit their appearance in game, including shape, texture mapping, and movement response. Settings are saved per player and synchronized in multiplayer.

## Features

- Customize attachment size, position, shape, and texture mapping.
- Choose from Classic and Puberty Mod breast shapes, plus several physics engines.
- Adjust movement response, softness, damping, and armor rendering.
- Preview changes on your player while editing.
- Supports multiplayer synchronization and mod-added models or physics engines.

## Requirements

- Minecraft 26.3
- Fabric Loader 0.20.1 or newer
- Fabric API
- Java 25 or newer
- [FranklyLib 1.3.0 or newer](https://modrinth.com/mod/franklylib) ([GitHub releases](https://github.com/Frank1o3/franklylib/releases))
- [FlexiCollision 0.1.7 or newer](https://modrinth.com/mod/flexicollision) is optional and recommended for articulated player collisions.

Install FlexiCollision 0.1.7 or newer on both client and server. Leave **FlexiCollision integration** enabled in Anatomica's solver settings to request deformable player colliders and send Anatomica's animated body AABBs plus one deformable mesh per breast. This setting works independently of Anatomica's **Independent Sides** physics option. `/flexicollision status` reports the active collider source and received collider counts.

## Installation

Install Fabric Loader and Fabric API for Minecraft 26.3. Download the Anatomica and FranklyLib `.jar` files from Modrinth or GitHub Releases, then put both in the instance's `mods` folder. FlexiCollision is an optional, recommended collision backend; Anatomica continues to load without it.

For local development, Gradle automatically uses a sibling `../franklylib` checkout when present, so changes to the library can be compiled here without publishing a Maven artifact first.

## Using Anatomica

Press **B** to open the customization screen. You can change the key in Minecraft's **Controls** menu.

The screen has five sections:

- **General:** enable the attachment and adjust its size, position, spread, and related options.
- **Shape:** enable and adjust the body shape.
- **Physics:** tune motion response and damping, or disable physics.
- **Model:** choose a physics engine and attachment model.
- **UV / Texture:** adjust the texture coordinates for each face; reset them if needed.

Changes are saved to `config/anatomica/players/<player-uuid>.json`. Each player manages their own settings. In multiplayer, clients need Anatomica installed to use the customization screen; the server synchronizes player settings to other clients.

Server moderators can adjust the vanilla player hitbox with `/anatomica hitbox set <player> <width> <height>`, where width and height are multipliers from `0.25` to `4`. Use `/anatomica hitbox get <player>` to inspect the current values or `/anatomica hitbox reset <player>` to restore the default. The setting is synchronized and saved with the player.

See the [player guide](https://github.com/Frank1o3/anatomica/blob/main/docs/player-guide.md) for more detail. Mod developers can register additional models and physics engines through the [Anatomica source](https://github.com/Frank1o3/anatomica).

## License

Anatomica is licensed under the [BSD 3-Clause License](https://github.com/Frank1o3/anatomica/blob/main/LICENSE).
