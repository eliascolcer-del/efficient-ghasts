# GhastControl

A Paper 1.21.11 plugin that:

- Shrinks Happy Ghasts down to about 1 block in size (via the `Attribute.SCALE`
  attribute — vanilla adult Happy Ghasts are ~4 blocks wide, so a scale of
  `0.25` gets them to ~1 block).
- Freezes any Happy Ghast completely in place (no drifting, no gravity) as
  soon as it has no passenger.
- Instantly lets it fly normally again the moment a player mounts it, and
  re-freezes it the moment the last passenger dismounts.

## How it works

- `CreatureSpawnEvent` / `ChunkLoadEvent` — applies the configured scale to
  every Happy Ghast as soon as it exists or its chunk loads.
- `VehicleEnterEvent` / `VehicleExitEvent` — toggles `setAI(true/false)` and
  `setGravity(true/false)` when a rider mounts/dismounts.
- A 1-tick repeating task acts as a safety net: it force-zeroes velocity and
  re-applies the frozen/flying state for every loaded Happy Ghast every tick,
  so nothing (knockback, other plugins, chunk edge cases, etc.) can nudge a
  parked ghast out of place.

## Building

Requires JDK 21 and Maven, with internet access to pull `paper-api` from the
PaperMC repo:

```bash
mvn clean package
```

The built jar will be at `target/ghastcontrol-1.0.0.jar`. Drop it in your
server's `plugins/` folder and restart (or `/reload`, though a restart is
always safer).

## Configuration (`config.yml`)

```yaml
scale: 0.25          # 1 = vanilla size, 0.25 ≈ 1 block
affect-babies: true   # whether baby Happy Ghasts are also resized/frozen
```

Edit and run `/ghastcontrol reload` (permission `ghastcontrol.admin`, default
op) to apply changes without restarting — it will also immediately re-scale
and freeze/unfreeze every currently loaded Happy Ghast.

## Notes / things to double check on your server

- `Attribute.SCALE` is the current (1.21.3+) Bukkit attribute name for entity
  scale; the old `GENERIC_SCALE` constant is deprecated for removal. If you
  build against an older API version this constant name may need to change
  back to `Attribute.GENERIC_SCALE`.
- Because the plugin sets `setAI(false)` while a Happy Ghast is un-ridden,
  it will not wander, flee, or otherwise act — it will just sit there. It
  will still take damage/be killable normally.
- If you want the shrink to also affect the Happy Ghast's hitbox/collision
  box (not just the render size), that's automatic — `Attribute.SCALE`
  scales the bounding box too, so a 0.25-scaled ghast has a roughly 1×1×1
  hitbox.
