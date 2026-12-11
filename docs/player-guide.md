# Anatomica Player Guide

Anatomica settings are edited in game and stored separately for each Minecraft profile on the client. Press **B** to open the customization screen. The key can be changed under **Controls**.

## Customization sections

### General

Enable or hide the attachment, choose its size and volume, adjust its position, spread, and shape details, and choose whether it appears with armor.

### Shape

Toggle the additional body shape and adjust the waist, hips, rear depth, and curve position.

### Physics

Enable or disable movement physics. Adjust bounce, softness, movement response, damping, and sag. Animated left and right arms can push the simulated body when their model poses bring them into contact; fast arm movement is checked along its path between physics ticks. Independent sides can be toggled, and armor physics can be enabled separately. Chest armor and leggings follow the configured torso and leg shaping. The built-in player model exposes each arm as one rigid part, so the collision proxy covers the full arm rather than separate upper and lower sections.

### Model

Choose a physics engine and model. Classic is the 4×5×3 cuboid. Deep Cuboid keeps its rectangular shape and extends its depth. The available advanced SIMD engine depends on runtime support.

See [model credits](model-credits.md) for source references and details.

### Solver

Anatomica advances body physics on its own. World block contacts, animated breast colliders, and FlexiCollision integration are optional collision features; disabling them does not stop the softbody simulation. FlexiCollision is only needed when its collider integration is enabled.

### UV / Texture

Use the preview to select a face, then adjust its UV coordinates. Left and right sides can be edited separately when independent sides are enabled. **Reset UV** restores the built-in layout for the selected side.

## Multiplayer

Each player's client stores their own profile and sends changes to the server. The server shares those settings with other clients so the appearance stays consistent. Each client needs Anatomica installed to render the attachments and use the customization screen.

## Profile files

Profiles are stored at `config/anatomica/players/<player-uuid>.json`. The file can be backed up or moved with the Minecraft profile. In-game changes save automatically.
