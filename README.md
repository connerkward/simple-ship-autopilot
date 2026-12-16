# Create: Simple Boat Autopilot (`tradewind_boat_autopilot`, was `createboatautopilot` before release)

NeoForge 1.21.1. `/autopilot` for **Small Ships 2.0.2**: hold a hull on a straight course so the crew can leave the helm.
Split out of `smallships-atmospherics` 0.1.5 (MM-D514); that mod no longer contains it.

- `/autopilot on` holds the current heading, `heading <compass>` a compass bearing (0 = north, 90 = east), `to <x> <z>` the straight
  line to a point (sails furl on arrival), `off`, `status`. You must be aboard a Small Ship.
- With the helm empty the server sets Small Ships' left/right inputs each tick. With a player at the helm their client is
  authoritative for the hull, so the server sends the course (`autopilot_course` packet) and a client mixin applies the rudder;
  W/S still trim sails, A or D takes the wheel back (`autopilot_cancel` packet).
- Disengages on helm input, grounding (60 ticks of no travel under sail), leaving the water, sinking, or arrival. No pathfinding.
- The course is a data attachment on the ship (`tradewind_boat_autopilot:autopilot`), so it survives unload and restart.
- Config: `serverconfig/tradewind_boat_autopilot-server.toml`, `enabled` (was `features.autopilot` in the wind mod's config; not migrated).

## Dependencies

- Small Ships >= 2.0.2 (required). **Create is not required and not used**: the name is branding for the Create pack; there is no
  Create integration. Create: Atmospherics (any `boatPhysics = true` setup) is handled by an optional `@Pseudo` mixin with no code dependency.
- No dependency on smallships-atmospherics; it is `incompatible` with its 0.1.x (which still carried the autopilot).

## Old ids

No blocks, items, entities or recipes. The only registry id is the attachment. `tradewind_small_ships_wind:autopilot` and
`ss_atmos:autopilot` are registry aliases of `tradewind_boat_autopilot:autopilot`, so ships saved with a course keep it.
They resolve only while no loaded mod still registers the old id (smallships-atmospherics >= 0.2.0 does not).

## Build

`scripts/fetch-libs.sh` once, then `./gw build` (JDK 21). MIT, see LICENSE.
