#!/usr/bin/env bash
# For the owner's Memetic checkout only. Do not run in contributor clones.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
origin=$(git remote get-url origin)
if [[ ${origin%.git} != https://github.com/CthulhuDancing/Memetic &&
      ${origin%.git} != git@github.com:CthulhuDancing/Memetic ]]; then
    echo "Expected the owner's Memetic repository." >&2
    exit 1
fi
if git config --get core.hooksPath >/dev/null; then
    echo "Custom Git hooks path detected. Preserve it and integrate the privacy check manually." >&2
    exit 1
fi
hooks=$(git rev-parse --git-path hooks)
mkdir -p "$hooks"
for name in pre-commit pre-merge-commit pre-push; do
    target="$hooks/$name"
    if [[ -L $target || ( -e $target && ! -f $target ) ]] ||
        { [[ -f $target ]] && ! cmp -s scripts/git-privacy-hook "$target"; }; then
        echo "Existing $name hook found. Preserve it and integrate the privacy check manually." >&2
        exit 1
    fi
done
git config --local user.name CthulhuDancing
git config --local user.email 30942376+CthulhuDancing@users.noreply.github.com
git config --local user.useConfigOnly true
for name in pre-commit pre-merge-commit pre-push; do
    install -m 755 scripts/git-privacy-hook "$hooks/$name"
done
"$hooks/pre-commit"
