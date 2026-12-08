[ReleaseTag]() is automatically replaced with the release tag, e.g. mc26.1-0.8.9
[MCVersion]() is automatically replaced with the minecraft version, e.g. 26.1
[SodiumVersion]() is automatically replaced with the sodium version, e.g. 0.8.9
Everything above the line is ignored and not included in the changelog. Everything below will be in the
changelog on GitHub, Modrinth and CurseForge.
----------
Sodium [SodiumVersion]() ports Sodium to [MCVersion](). See our changelogs for Minecraft 26.3 for more details on recent changes and improvements.

- Updated to Minecraft [MCVersion]()
- Improved the presentation of our debug information
- Implemented changes to ChunkVertexConsumer as required by NeoForge
  This may break mods that interact with Sodium through these interfaces.