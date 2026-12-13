# Working on Memetic

- Before any Git write in a new owner checkout, run `./scripts/setup-git-privacy.sh`. Use only `CthulhuDancing <30942376+CthulhuDancing@users.noreply.github.com>` for the owner’s author, committer and tagger fields. Keep personal names and private emails out of messages, trailers and public logs. Never bypass the privacy hooks or change a contributor’s attribution.

- Codex owns implementation, code review, testing, debugging and documentation. The owner usually prompts from a phone. Treat short requests as goals and handle routine technical decisions independently.
- Keep updates short. Report what works, what you verified, remaining risks and at most one next action. Ask only for consequential decisions or device checks you cannot perform. Recommend a default.
- Keep GitHub authoritative. Work in small milestones and record durable decisions here or in the README. Never commit secrets or signing keys.
- Build in Cloud first. Source `/workspace/.memetic-tools/activate.sh` when available and use its matching Gradle or the wrapper. Run `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug`, relevant tests and APK signature verification. Review the diff and fix failures before handoff. Avoid paid runners and routine Actions runs.
- Keep processing on Android. Support authorized public Instagram and X videos only. Minimize permissions and dependencies. No backend, accounts, ads, analytics or telemetry.
- Validate installation and launch before adding extraction. Distinguish build checks from actual device results.
- When a milestone passes its acceptance checks, merge its branch into `main` and push. Verify that GitHub’s `main` contains the milestone tip, then delete that branch on GitHub and locally. Keep unfinished branches open.
- Publish installable updates only through the stable signing process in [SIGNING.md](SIGNING.md). Never change the pinned signing identity or publish debug builds as updates.
