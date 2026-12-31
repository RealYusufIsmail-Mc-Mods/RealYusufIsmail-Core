# Changelog

## [1.0.0-beta.1] - 2026-12-31

A new library for Minecraft 1.21.1 on Fabric, NeoForge and Forge. It is written from
scratch, and does not work with mods made for the old library. Those still need the older files.

This is a beta for mod developers. The API may still change before 1.0.0.

### Added

- Registration that keeps each mod's entries on its own event bus.
- JSON data loading with codecs, reloaded by `/reload`.
- Packets declared once in common code, both directions. A client without the mod can still join.
- Player data with codecs: saved with the player, kept or reset on death, and synced to the owner or to
  everyone watching. Unreadable data and data of removed mods is kept.
- Cooldowns for each player and id, cleared when the player leaves or the server stops.
- Moving, coloured light that stops at walls, shared by every mod: on entities, from a mod's own state each
  frame, at a moving spot and along a line. One Smooth, Fast or Off setting.
- A small settings file helper.
- A small platform helper: loader name, mod detection, development check and creative tab builder.
