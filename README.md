# OpenFine

OpenFine for Minecraft **26.2**, using MCP **26.2-20260616.103818** and Java **25**.
The build uses Gradle Wrapper **8.14.4**. Version settings are maintained in `gradle.properties` and `build.gradle`.

## Development and build

Set `JAVA_HOME` to a JDK 25 installation, then run these commands from the repository root:

```powershell
.\gradlew.bat setupMCP restoreSourceFromPatches
.\gradlew.bat build generatePatches
```

The first setup downloads the matching Minecraft version, mappings, and dependencies. Once the required files are cached, add `--offline` to reuse them.

`src/main/java` contains locally restored Minecraft sources and is excluded from Git. After editing those sources, update the tracked source patches:

```powershell
.\gradlew.bat genSourcePatches
```

`core/src/main/java`, `core/src/main/resources`, and `patches` are tracked in Git. Save source changes as patches before running source restoration again.

Run the development client with:

```powershell
.\gradlew.bat runClient
```

The executable installer is written to `build/preview_OptiFine_26.2_HD_U_Unofficial.jar`. The development JAR in `build/libs` is intended for development; use the installer for installation.
