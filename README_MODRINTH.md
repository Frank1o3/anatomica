# Anatomica

Anatomica lets you tune your player character’s anatomy in game. It keeps the normal Minecraft player model and animations, then adds configurable body shaping and physics-driven breast meshes for female characters.

## What you can change

- Choose **Male** or **Female** in Character Settings. Male uses the regular player model.
- For female characters, adjust the bust and body shape, including the waist, hips, and thighs.
- Tune movement physics, choose Classic or Deep Cuboid, and adjust the skin’s UV mapping if a shape does not line up with a particular skin.
- Set female hurt sounds, including volume, pitch, reaction style, and whether to play them alongside the vanilla sound.
- Preview edits on your character as you make them.

Press **B** to open Character Settings. Change the key in **Options → Controls**.

## Multiplayer

Your settings are saved by your Minecraft profile and shared through the server so other Anatomica clients can render your character consistently. Every player who wants to see Anatomica’s custom appearance needs the mod installed on their client.

## Install

Anatomica is for **Minecraft 26.3 on Fabric**. Install:

- Fabric Loader 0.20.1 or newer
- Fabric API 0.168.0 or newer
- Java 25 or newer
- [FranklyLib 1.2.10 or newer](https://modrinth.com/mod/franklylib)
- [FlexiCollision 0.1.7 or newer](https://modrinth.com/mod/flexicollision) is optional and recommended for articulated player collisions.

Put Anatomica and FranklyLib in your `mods` folder. Add FlexiCollision for its optional collision integration. The in-game player guide covers the customization tabs and UV editor in more detail: [Player Guide](https://github.com/Frank1o3/anatomica/blob/main/docs/player-guide.md).

Install FlexiCollision 0.1.7 or newer on both the client and server. Keep **FlexiCollision integration** enabled in Anatomica's solver settings to request deformable player colliders and provide Anatomica's animated body AABBs plus one deformable mesh per breast. The integration is independent of the **Independent Sides** physics option. Use `/flexicollision status` to inspect the active collider source and received collider counts.

Anatomica is still being developed. Body shapes are built around Minecraft’s blocky player model, so the result can vary with skins, clothing layers, and armor. Feedback and screenshots are welcome in [GitHub issues](https://github.com/Frank1o3/anatomica/issues).

## Credits and license

Anatomica’s code is licensed under the [BSD 3-Clause License](https://github.com/Frank1o3/anatomica/blob/main/LICENSE).
