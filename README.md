# Create: Simple Ship Autopilot (`tradewind_boat_autopilot`)

NeoForge 1.21.1. `/autopilot` for Create Aeronautics / Create Simulated ships on Sable: it writes the ship's Steering Wheel angle each tick to hold a
compass heading, sail to the Navigation Table's target (map marker, compass, lodestone) or to coordinates. Small Ships is not supported.

- `/autopilot nav|on|heading <compass>|to <x> <z>|off|status|bow|invert`. Stand on the ship facing the bow when you engage.
- `status` shows course, ship heading, speed and the wheel angle.
- Touching the wheel disengages it; it also stops on arrival, grounding, or terrain dead ahead, and cuts throttle levers.
- Config: `serverconfig/tradewind_boat_autopilot-server.toml`.
- Status: not yet proven on a real wheel-steered airship in game (MM-D535); see the repo notes before publishing.

## Dependencies

Create 6.0.10, Sable 2.0.6, Create Aeronautics 1.3.3 (bundles Create Simulated). Compile-only libs: `scripts/fetch-libs.sh`.

## Build

`scripts/fetch-libs.sh` once, then `./gw build` (JDK 21; `gradle/wrapper/gradle-wrapper.jar` is not tracked, copy one from another mod). MIT, see LICENSE.
