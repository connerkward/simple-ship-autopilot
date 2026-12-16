---
made_by: "Conner Ward via Opus 5.5 2026"
---

# Modrinth listing: Create: Simple Boat Autopilot

## Project
- Title: Create: Simple Boat Autopilot
- Slug: `simple-boat-autopilot`
- Summary: /autopilot holds a Small Ships hull on a compass heading or the straight line to a point, so the crew can leave the helm. No pathfinding.
- Categories: transportation, utility
- Environment: client_side required, server_side required
- License: MIT
- Source and issues: https://github.com/connerkward/simple-boat-autopilot

## Version form
- Version `1.0.0`; type: beta
- Loader NeoForge; game version 1.21.1
- Dependencies: Small Ships (required)

## Description (markdown body)

Set the course, then leave the wheel.

**Create: Simple Boat Autopilot** adds one command, `/autopilot`, for Small Ships. Hold the hull you stand on to a heading or to a point, and the crew is free to man the cannons, fish or fetch lunch.

## Features
- **Hold your heading.** `/autopilot on` keeps the course you are sailing right now.
- **Any bearing.** `/autopilot heading <compass>` takes a compass bearing, 0 north, 90 east.
- **Straight to a point.** `/autopilot to <x> <z>` steers the straight line there and furls the sails on arrival.
- **Check or cancel.** `/autopilot status` and `/autopilot off`.
- **Sails stay yours.** W and S still trim the sails; A or D takes the wheel back at once.
- **Stops when it should.** It lets go when you steer, run aground, leave the water, sink or arrive. There is no pathfinding, so plot around islands yourself.
- **Survives restarts.** The course is saved on the ship.

## Requirements
- Minecraft 1.21.1, NeoForge 21.1+, Small Ships 2.0.2 or newer.
- Install on both client and server.
- Despite the name, Create is not needed. If you run Create: Atmospherics with boat physics, an optional compat hook keeps a crewless boat on course.

## Config
`serverconfig/tradewind_boat_autopilot-server.toml`: `enabled` turns the command off.

## Good to know
- You must be aboard a Small Ship to use the command.
- Do not run it alongside Small Ships Wind (`tradewind_small_ships_wind`) older than 0.2.0, which still carries its own autopilot.
- Part of **Tradewind**, mods for life on the road and at sea. Works on its own.
