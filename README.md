# Debarker

Debarker is a NeoForge and Fabric mod for Minecraft 26.3 that strips logs and other
supported vanilla wood blocks automatically. Put in a stack, and the machine
will process it one block at a time without requiring fuel.

## Installation

1. Install NeoForge 26.3.0.119 or Fabric Loader 0.20.1 (or a compatible later
   version) for Minecraft 26.3.
2. For Fabric, also install Fabric API 0.170.0+26.3 or a compatible later version.
3. Place the Debarker JAR for your chosen loader in your Minecraft `mods` folder.
4. Start Minecraft using the corresponding loader profile.

## Building

Run `.\gradlew build` on Windows or `./gradlew build` on macOS/Linux. The
Gradle daemon and Minecraft require Java 25; the wrapper can provision a matching
JDK if necessary. Both release JARs are written to `build/libs`:

- `debarker-<version>-neoforge.jar`
- `debarker-<version>-fabric.jar`

Loader-specific code and build configuration live under `src/neoforge` and
`src/fabric`; shared code and resources live under `src/common`.

The server-side game tests can be run with `.\gradlew :neoforge:runGameTestServer`
and `.\gradlew :fabric:runGameTest` (use `./gradlew` on macOS/Linux).

## Crafting

Craft the Debarker at a crafting table:

![Crafting grid: log, stonecutter, log; iron ingot, iron axe, iron ingot; log, redstone torch, log.](docs/crafting-recipe.png)

You can mix log types. All ingredients, including the axe and stonecutter, are
consumed. The recipe is unlocked once you have held each of the five ingredient
types at least once; they do not have to be in your inventory at the same time.
Crafting your first Debarker grants the **Bark Off!** advancement.

The Debarker is also available in the creative inventory under Functional Blocks.
With cheats enabled, you can get one using `/give @s debarker:debarker`.

## Using the Debarker

1. Place the Debarker with an empty block space in front of it, then right-click
   it to open its inventory. The front space remains reserved while the machine
   is in place, even when it is empty.
2. Put supported wood in the left input slot.
3. Collect the stripped wood from the right output slot.

The machine processes one block per second under normal conditions, producing
one stripped block for each input block. A stack of 64 therefore takes about
64 seconds while the chunk is loaded. It stops automatically if the output is
full or contains a different item, and resumes when the output can accept the
result. Hover over an empty machine slot for a hint.

The wood in the input slot appears in front of the machine, even when processing
is blocked. Existing machines with a block already in front continue to work;
once that block is removed, the space is reserved automatically.

To pick up the Debarker itself, mine it with an iron pickaxe or better. Its
inventory contents drop when it is broken, regardless of the tool used.

## Hopper automation

- **Input:** Point a hopper into the top, back, or an unobstructed side of the
  Debarker to insert wood. The reserved front space cannot hold a hopper.
- **Output:** Place a hopper directly underneath the Debarker to extract stripped
  wood. That hopper can then transfer it into a container.

If the output cannot be emptied and fills up, the Debarker pauses without
consuming more input. It resumes when there is room again.

## Supported wood

The Debarker supports the vanilla blocks that can be stripped with an axe in
Minecraft 26.3, including Nether stems and bamboo blocks. Wood from other mods
is not currently supported.

## License

PolyForm Noncommercial License 1.0.0. See [LICENSE](LICENSE). The Gradle wrapper files retain their original
licenses.