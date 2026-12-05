[ReleaseTag]() is automatically replaced with the release tag, e.g. mc26.1-0.8.9
[MCVersion]() is automatically replaced with the minecraft version, e.g. 26.1
[SodiumVersion]() is automatically replaced with the sodium version, e.g. 0.8.9
Everything above the line is ignored and not included in the changelog. Everything below will be in the
changelog on GitHub, Modrinth and CurseForge.
----------
Sodium [SodiumVersion]() is a followup release to Sodium 0.9.3 and includes bug fixes.

- Fixed rare cases of missing terrain when using spherical render distance and moving very rapidly
- Fix MC-227038 to prevent visual issues with big waterlogged drip leaves
- Updated mod constraints that were missed in 0.9.3