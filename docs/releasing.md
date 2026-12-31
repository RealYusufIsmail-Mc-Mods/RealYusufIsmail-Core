# Releasing the core

1. Merge everything for the version into `main`, with every check passing.
2. Run `tools/two-mods/check.sh`. It starts a dedicated server on each loader with two finished mods that carry the core.
3. On each loader, start `runServer` and join it with `runClient`, over the network and not in single player. Stay in for
   a while and look for errors on both sides. **Do not release unless it works on Fabric, NeoForge and Forge.** Tests
   inside one server do not send anything to a real player.
4. Set `mod_version` in `gradle.properties` and the date in `CHANGELOG.md`. Merge that too.
5. Check what would be uploaded, then upload. The key is read from `CURSEFORGE_TOKEN`.

   ```bash
   ./gradlew publishCurseForge -PcurseforgeDryRun
   ./gradlew publishCurseForge
   ```

6. Tag the commit `v1.21.1-<version>`, push the tag, and check that all three files appear on CurseForge.

A version with `beta` in its name is uploaded as a beta. Ask the owner before every release.
