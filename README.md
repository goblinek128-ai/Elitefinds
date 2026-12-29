# NightClient — Minecraft 1.21.11 / Fabric

This repository contains the NightClient Fabric project and a ClickGUI module catalogue.

## Build
Use GitHub Actions → **Build NightClient**. Download the `NightClient-1.21.11-Fabric` artifact from the completed workflow.

## Controls
- Right Shift opens/closes the ClickGUI.
- Select a category in the sidebar.
- Implemented modules can be toggled.
- Entries marked `PLANNED` are catalogue placeholders and do not run yet.

## Implemented
- FullBright
- AutoSprint
- Coordinates HUD
- FPS HUD
- ModuleList HUD

## Planned catalogue
Combat, Movement, Render, Player, World, Misc and Client categories include the requested module names. They are listed for the next implementation phase; they are not advertised as working features.

Minecraft 1.21.11, Fabric, Java 21.


## Implemented in this build

- FullBright (restores the previous gamma value when disabled)
- Coordinates, FPS and ModuleList HUD entries
- AutoSprint
- AutoWalk
- AutoJump
- AutoRespawn

The other catalogue entries remain visible as planned modules and are not active yet.
The ClickGUI includes a live search field that filters module names, descriptions and categories.
