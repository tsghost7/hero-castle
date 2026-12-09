# Hero Castle (Fabric 1.20.1)

A small castle, NPCs with dialogue, and a Power Wand with 7 superpowers.

## Build the mod (pick one)
**A. Online, nothing to install:** upload this folder to a new GitHub repo. Open the Actions tab, run "build",
then download the `hero-castle-mod` artifact. It contains `hero-castle-1.0.0.jar`.

**B. On a PC with Java 17:** run `./gradlew build` (Windows: `gradlew.bat build`).
The jar is in `build/libs/hero-castle-1.0.0.jar` (not the `-sources` one).

## Install
1. In your launcher, create a Minecraft **1.20.1** profile with **Fabric Loader**.
2. Put `hero-castle-1.0.0.jar` and **Fabric API 0.92.2+1.20.1** (from modrinth.com/mod/fabric-api) in the `mods` folder.
3. Create a **Superflat** world (flat is best for the castle) and enter it.

## Play
- `/castle` builds Castle Dawnspire at your position, spawns the NPCs and puts you at the drawbridge.
- `/wand` gives you the Power Wand (you also get one on first join).
- Right-click: use the power. **Sneak + right-click**: switch power.
  Powers: Fireball, Lightning, Teleport Dash, Flight (toggle), Super Speed & Jump, Healing Light, Shockwave.
- Right-click NPCs to talk. King Aldric is in the throne room; Archmage Zephyr is upstairs (ladder in the corner).

## Customize
- Dialogue and NPC names: `src/main/java/com/herocastle/Npcs.java`
- Castle shape: `CastleBuilder.java`
- Powers: `WandItem.java`
