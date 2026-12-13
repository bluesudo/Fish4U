# Fish4U

A client-side Fabric mod for Minecraft that reels in automatically when a fish bites, then recasts.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/), [Fabric API](https://modrinth.com/mod/fabric-api) and [Cloth Config](https://modrinth.com/mod/cloth-config).
2. Download `fish4u-<version>.jar` from [Releases](../../releases) and put it in your `mods` folder.
3. Optional: check the download against the MD5 shown on the release page (PowerShell: `Get-FileHash fish4u-*.jar -Algorithm MD5`).

## Use

Cast your rod. Fish4U reels in on a bite and recasts after a delay.

| Key | Action |
|---|---|
| J | Toggle Fish4U |
| K | Open settings |

Settings: reel-in reaction delay, fixed or random recast delay, and a durability limit that stops recasting before your rod breaks. With Mod Menu installed, the settings are also in the mod list.

Automated fishing counts as a macro on many multiplayer servers. Use at your own risk.

## Build

Needs JDK 25.

```
./gradlew build
```

The jar is written to `build/libs/`.

## Release

1. Bump `version` in `gradle.properties`, commit and push.
2. On GitHub, go to **Releases -> Draft a new release**, create a tag like `v1.0.1` (it must match `version`), write your notes and publish.

GitHub Actions then builds the jar, attaches it with MD5 and SHA-256 checksum files, renames the release to include the Minecraft version, and adds the checksums to the notes.

## License

MIT
