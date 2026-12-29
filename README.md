# NightClient — Minecraft 1.21.4 / Fabric

Starter repository configured for Java 21 and GitHub Actions.

## Build on GitHub
1. Create a new GitHub repository.
2. Upload all files and folders from this project, including the hidden `.github` folder.
3. Open the **Actions** tab.
4. Select **Build NightClient** and wait for the workflow to finish.
5. Open the completed workflow run and download the `NightClient-1.21.4-Fabric` artifact.
6. Extract the artifact ZIP. The mod JAR is inside `build/libs` in the artifact.

## Build locally
Install JDK 21 and Gradle 8.12, then run:

```bash
gradle build
```

The output JAR is created in `build/libs`.

## Open the menu
Launch Minecraft 1.21.4 with Fabric. Press **Right Shift** to open the menu.
Click a listed starter module to toggle its menu state.

## Important
This is a working project scaffold with a basic ClickGUI and module registry, not a finished
Doomsday/Wurst feature clone. The listed starter modules are menu/architecture examples;
gameplay implementations still need to be written and tested. Use gameplay modifications
only where permitted by the server rules.
