---
made_by: "Conner Ward via Opus 5.5 2026"
---

# Modrinth listing: Create: Simple Ship Autopilot

## Project
- Title: Create: Simple Ship Autopilot
- Slug: `simple-ship-autopilot`
- Summary: Autopilot for Create Aeronautics and Sable ships: put a map in the Navigation Table and the ship steers its wheel to the marker. Take the wheel to override.
- Categories: transportation, utility
- Environment: client_side optional, server_side required
- License: MIT
- Source and issues: https://github.com/connerkward/simple-ship-autopilot

## Version form
- Version `2.0.0`; type: beta
- Loader NeoForge; game version 1.21.1
- Dependencies: Create Aeronautics, Sable, Create (required)

## Description (markdown body)

Pin a spot on the map and let the ship take you there.

Long flights over open sea or sky are the part of an airship nobody builds for. Slide a marked map into the Navigation Table, tell the ship to follow it, and the Steering Wheel turns by itself while you walk the deck, tend the engines or plan the next landing. Grab the wheel and it is yours again at once.

<!-- gallery -->

- **Sail to the marker.** The table's map, compass or lodestone is the destination; the ship swings round and keeps heading for it.
- **Or just hold a heading.** Point the bow, say the bearing, and walk away.
- **Fly to coordinates.** Type where you want to be.
- **Your hands win.** Touch the wheel and the autopilot lets go.
- **Stops when it should.** It cuts the throttle on arrival, or if the ship runs aground or has solid land dead ahead.
- **Remembers the course** through a log off.

## Getting started
1. Build a ship with a Steering Wheel and a Navigation Table, and gear the wheel to your rudder or thrusters as usual.
2. Put a marked map or compass in the table.
3. Stand on deck facing the bow and run `/autopilot nav`. Use `/autopilot heading 90` for a plain bearing, `/autopilot to <x> <z>` for coordinates, `/autopilot off` to stop.

If the ship turns the wrong way, it works that out and corrects itself; `/autopilot invert` does it by hand.

## Works with
Built for Create Aeronautics ships on Sable. It steers the wheel, so any rudder, vectoring propeller or other build you drive from that wheel works. Small Ships is not supported.

## Requirements
Minecraft 1.21.1, NeoForge 21.1+, Create, Sable and Create Aeronautics. Install on the server; clients do not need it.
