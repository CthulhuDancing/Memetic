# Working on Memetic

- Before any Git write in a new owner checkout, run `./scripts/setup-git-privacy.sh`. Use only `CthulhuDancing <30942376+CthulhuDancing@users.noreply.github.com>` for the owner’s author, committer and tagger fields. Keep personal names and private emails out of messages, trailers and public logs. Never bypass the privacy hooks or change a contributor’s attribution.

## Phone-first development

- The owner usually works from a phone. Treat short requests as goals and handle routine technical decisions independently. Codex owns implementation, review, testing, debugging, documentation and release preparation in Cloud. Keep the workflow usable without a local SDK or checkout.
- Keep GitHub authoritative. Use small milestone branches and record durable decisions here or in the README. Never commit secrets or signing keys.
- Keep updates short. Report what works, what you verified and what still needs checking. Give at most one next action. Ask only for consequential decisions or a device check you cannot perform, and recommend a default when there is a choice.
- Keep processing on Android. Support authorized public Instagram and X photos and videos only. Minimize permissions and dependencies. No backend, accounts, ads, analytics or telemetry.

## Build, device test and merge

1. **Verify in Cloud.** Source `/workspace/.memetic-tools/activate.sh` when available and use its matching Gradle or the wrapper. Run `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug`, relevant engine tests and APK signature verification. Review the diff and fix failures. Avoid paid runners and routine GitHub Actions builds.
2. **Deliver an installable build for device testing.** When a change needs owner testing on Android, carry the milestone through to a signed GitHub prerelease from its branch. Follow the stable signing process in [SIGNING.md](SIGNING.md), keep the pinned signing identity, increment the version code, and verify the published APK and checksum. Give the owner a direct APK link and a short test checklist. A debug build is an internal build check.
3. **Record device acceptance.** The primary test device is the owner’s Samsung Galaxy S25 Edge. Check installation or in-place update, launch, and the behavior changed by the milestone. When setting up a new delivery pipeline, confirm installation and launch before adding extraction. Report Cloud checks and phone results separately. Record the confirmed result in the README when handing off the milestone.
4. **Close the accepted milestone.** When the acceptance checks pass, merge the branch into `main` and push. Verify that GitHub’s `main` contains the milestone tip, then delete the branch on GitHub and locally. Keep the branch open while device acceptance or other checks are pending.
