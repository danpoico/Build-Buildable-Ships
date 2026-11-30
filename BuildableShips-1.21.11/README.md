# Buildable Ships — Minecraft 1.21.11 / Forge 61.2.5

**Status: experimental alpha source project.** This is a playable prototype foundation, not a finished or certified release. It has not been compiled or launched in this environment because the Forge Maven host was unreachable. The GitHub Actions workflow is included to perform the real compile in the cloud.

## Implemented prototype systems

- **Freeform assembly:** place the Ship Helm block touching your connected build, then right-click it. The assembler flood-fills connected solid blocks and converts them into a ship entity.
- **Block-based visuals:** the ship entity renderer draws the captured block states as a moving structure.
- **Sails / wind approximation:** wool blocks are counted as sail area; sail area, ship size and a time-based wind factor influence acceleration.
- **Passenger control:** up to eight passengers can board, with seats spread across the deck. Right-click the ship to board. The ship follows the pilot's yaw; sprinting increases throttle.
- **Cargo hold:** right-click again while aboard to open a 54-slot shared hold. When assembling, contents of connected vanilla `Container` block entities are collected. Sneak-right-click the ship to disassemble; cargo is placed back into chest blocks when possible, with overflow dropped safely.
- **Hull damage:** entity damage and hard horizontal collisions reduce hull integrity; every 20 damage removes a random structural block and synchronizes the changed structure to clients. At zero integrity the remaining structure is restored where possible and cargo drops.
- **Automatic vessel classes:** small builds are classified as rafts or cutters; larger builds become caravels, cargo vessels, galleons or large transports according to block count and sail area.
- **Persistence:** block states, relative coordinates, cargo, sail count, hull integrity and speed are serialized with 1.21 value I/O codecs.

## Current limitations (read before playing)

- This alpha does **not** yet provide realistic naval hydrodynamics, a true directional weather/wind simulation, rudder/keyboard throttle controls, individual inventories per chest, per-block entity data preservation, or complete collision/physics for every block in the ship.
- All chest blocks on a ship currently share one 54-slot cargo hold. Contents are collected from vanilla `Container` block entities; special modded block entities may not be transferable.
- The visual renderer draws block models. Complex block entities (chest contents, signs, banners with custom data, beds, etc.) may not look identical while assembled.
- The assembler accepts only a single connected solid structure and caps it at 3,000 blocks, 32 blocks wide/deep and 16 blocks tall. Avoid including terrain, docks, or structures you do not want moved.
- The prototype uses a simplified forward throttle while a player is aboard. Steering is by looking in the desired direction; sprinting accelerates. Wool blocks are counted as sail area; there is not yet a separate mast/rigging placement system.
- Not yet validated against a live Forge 1.21.11 client/server. Treat worlds as test worlds and back them up before trying the alpha.

## Build without installing anything locally

1. Create a free GitHub repository.
2. Upload the **contents** of this project ZIP to the repository root (not the enclosing folder).
3. Open **Actions** and run **Build Buildable Ships** (or push to `main`).
4. Wait for the workflow to finish. Download the `BuildableShips-1.21.11` artifact from the run summary. It contains the compiled JAR if the build succeeds.

The workflow installs Java 21 and Gradle 8.14.3 in GitHub's runner and compiles against Forge `1.21.11-61.2.5`.

## Build locally (optional)

Requires JDK 21 and Gradle 8.14.3:

```bash
gradle --no-daemon build
```

The output JAR is in `build/libs/`.

## In-game use

1. Install Forge 1.21.11 and put the compiled JAR in `.minecraft/mods`.
2. Enter a test world and obtain the item `/give @s buildableships:ship_helm`.
3. Build a connected ship from ordinary blocks. Include wool blocks as sails and one or more chests for cargo.
4. Place the Ship Helm touching the build and right-click it. The connected build becomes a ship.
5. Right-click the ship to board. Look to steer; sprint to accelerate. Right-click again while aboard to open cargo.
6. Sneak-right-click the ship to disassemble it.

## Project layout

- `src/main/java/.../BuildableShips.java` — mod entry point
- `content/` — registered helm block and registries
- `ship/` — assembly, ship entity, serialized ship block data
- `client/` — block-state ship renderer
- `.github/workflows/build.yml` — cloud build and JAR artifact upload

## License

MIT. See `LICENSE`.
