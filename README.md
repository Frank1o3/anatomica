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
- [FranklyLib](https://modrinth.com/mod/franklylib) ([GitHub releases](https://github.com/Frank1o3/franklylib/releases))

## Installation

Install Fabric Loader and Fabric API for Minecraft 26.3. Download the Anatomica and FranklyLib `.jar` files from Modrinth or GitHub Releases, then put both in the instance's `mods` folder.

## Using Anatomica

Press **B** to open the customization screen. You can change the key in Minecraft's **Controls** menu.

The screen has five sections:

- **General:** enable the attachment and adjust its size, position, spread, and related options.
- **Shape:** enable and adjust the body shape.
- **Physics:** tune motion response and damping, or disable physics.
- **Model:** choose a physics engine and attachment model.
- **UV / Texture:** adjust the texture coordinates for each face; reset them if needed.

Changes are saved to `config/anatomica/players/<player-uuid>.json`. Each player manages their own settings. In multiplayer, clients need Anatomica installed to use the customization screen; the server synchronizes player settings to other clients.

See the [player guide](https://github.com/Frank1o3/anatomica/blob/main/docs/player-guide.md) for more detail. Mod developers can register additional models and physics engines through the [Anatomica source](https://github.com/Frank1o3/anatomica).

## License

Anatomica is licensed under the [BSD 3-Clause License](https://github.com/Frank1o3/anatomica/blob/main/LICENSE).
