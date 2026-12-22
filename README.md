# BBS Photon Addon

BBS Photon Addon, as the name suggests, is a BBS addon that allows you to use Photon particles as a form. This open-source code is intended to be a reference for those who want to create addons, whether with programming knowledge or using AI.

I hope this code helps you with your BBS addons!

## Runtime

One source tree supports **NeoForge + Sinytra Connector** on Minecraft **1.21.1 and 26.1.2**. The exact Photon, LDLib, Connector, FFAPI and NeoForge dependencies are pinned in `gradle/minecraft-targets.json`. CML uses addon API 2; FS and upstream BBS 2 use isolated host adapters. The canonical `bbs:photon` form and persistent Value identifiers are preserved.

The editor provides per-object animated parameters, film synchronization, seeds, anchors, signals and isolated post-effect previews. See [runtime controls](docs/architecture/photon-runtime-features.md) for behavior and limits.

A Materials tab exposes every editable variable of the effect's materials (shader graphs, custom shaders, textures, sprites and Kila) as keyed tracks grouped by material, applied per instance and previewed live. See [material tracks](docs/architecture/photon-material-tracks-blueprint.md).

## Build

Run the wrapper with **JDK 25**. It downloads the pinned **CML 3.0 beta 16** distribution (the build host; the metadata accepts beta 12 or later, which only lack the timeline tracks of the Photon lists) from Modrinth automatically:

```powershell
./gradlew.bat buildAll
./gradlew.bat build '-Pmc=1.21.1'
./gradlew.bat runClient '-Pmc=26.1.2'
```

All installable JARs appear in `build/libs/`. The default build targets 1.21.1. Development runs stage CML and the addon in `build/runs/<mc>/mods` for Connector discovery. Dependencies are not bundled in release JARs.

The published CML files and SHA-512 hashes are pinned in `gradle/cml-hosts.json` and cached under `build/cml-hosts/`. No local CML build or manual JAR is needed. See [multiversion architecture and validation](docs/multiversion.md) for dependency checks and runtime limits.

## For contributors & AI agents

Before changing code, read:

1. [`AGENTS.md`](AGENTS.md) — build commands and mandatory standards
2. [`CONTRIBUTING.md`](CONTRIBUTING.md) — contribution and code style
3. Feature rules (Cursor: `.cursor/rules/`, Antigravity: `.agents/rules/`)
4. Architecture index: [`docs/architecture/README.md`](docs/architecture/README.md)

Host addon API reference: [BBS CML 3.0 `docs/ADDONS.md`](https://github.com/ElGatoPro300/BBS-CML-3.0/blob/master/docs/ADDONS.md).

See `LICENSE.md` for information about the license.

## BBS host compatibility

The same release JAR selects CML, the supported published FS host, or upstream BBS 2.5 automatically. Upstream support starts with Minecraft 1.21.1; other targets retain their existing host support.
See [host compatibility](docs/host-compatibility.md) for supported targets, reproducible builds and validation.
