# Flatten Plugin for File Selector

This is an external plugin for the File Selector application that provides the ability to flatten directory structures.

## Features

- TODO: Implement flatten functionality
- Flattens nested directory structures
- Moves all files from subdirectories to a single level

## Building the Plugin

### Prerequisites

- The File Selector Plugin API must be published to Maven Local

To publish the API from the FileSelector project:
```bash
cd /path/to/FileSelector
./gradlew publishPluginApiPublicationToMavenLocal
```

This publishes `org.example.fileselector:plugin-api:1.0` to your local Maven repository (`~/.m2/repository`).

### Build Instructions

**Option 1: Publish to Maven Local (Recommended)**
```bash
# Publish to Maven Local
./gradlew publishToMavenLocal
```

This publishes the plugin as `org.example.plugins:flatten-plugin:1.0` to `~/.m2/repository`.

FileSelector can then fetch it automatically via the `externalPlugins` configuration.

**Option 2: Direct Deployment (Quick Testing)**
```bash
# Build and deploy directly to FileSelector's plugins directory
./gradlew deployPlugin
```

This is useful for quick local testing without going through Maven Local.

The built plugin JAR will be located in `build/libs/flatten-plugin-1.0.jar`

## Installation

**Automatic (via Maven Local)**

1. Publish plugin to Maven Local:
   ```bash
   ./gradlew publishToMavenLocal
   ```

2. Add to FileSelector's `build.gradle`:
   ```gradle
   dependencies {
       externalPlugins 'org.example.plugins:flatten-plugin:1.0'
   }
   ```

3. Build FileSelector (automatically copies plugin):
   ```bash
   cd /path/to/FileSelector
   ./gradlew build
   ```

**Manual (for testing)**

1. Build and deploy directly:
   ```bash
   ./gradlew deployPlugin
   ```

2. Or manually copy `flatten-plugin-1.0.jar` to FileSelector's `plugins/` directory

## Usage

1. Launch File Selector
2. Select one or more directories
3. Choose "Flatten Directory" from the Action dropdown
4. Click "Process Files"
5. TODO: Implement and document the flattening behavior

## Development

### Project Structure

```
FlattenPlugin/
├── src/
│   └── main/
│       ├── java/
│       │   └── org/example/plugin/impl/
│       │       └── FlattenFileAction.java
│       └── resources/
│           └── META-INF/services/
│               └── org.example.plugin.FileAction
├── build.gradle
├── settings.gradle
└── README.md
```

### API Dependency

This plugin depends on the File Selector Plugin API (`org.example.fileselector:plugin-api:1.0`), which provides:
- `FileAction` interface - Main plugin interface
- `ActionLogger` interface - Logging interface for console output

The API is fetched from Maven Local repository, which must be published first from the FileSelector project.

### Implementation Status

⚠️ **TODO**: The flatten logic is not yet implemented. The plugin currently only logs messages.

To implement:
1. Edit `src/main/java/org/example/plugin/impl/FlattenFileAction.java`
2. Add the flatten directory logic in the `execute()` method
3. Test thoroughly
4. Update this README with actual behavior

## License

Same as File Selector main application
