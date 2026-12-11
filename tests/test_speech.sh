#!/bin/sh
# Exercise the real installer function with a disposable PackageManager and payload.
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
. "$ROOT/module/installer/compat.sh"
ZIPFILE=fixture
MODPATH=$(mktemp -d)
trap 'rm -f "$MODPATH/calls" "$MODPATH/installed"; rmdir "$MODPATH"' EXIT
ui_print() { echo "$1"; }
abort() { echo "$1" >&2; exit 2; }
unzip() { printf 'original'; }
sha256sum() {
  if [ "$CASE" = corrupt ]; then echo invalid; else
    echo 'e01957d2e3fc82f2771892bbcae04f3e1b88f85b60e5dc6cb3b860007938d785  file'
  fi
}
pm() {
  echo "$1" >> "$MODPATH/calls"
  case "$1" in
    path) if [ "$CASE" = present ] || [ -f "$MODPATH/installed" ]; then echo 'package:/data/app/example/base.apk'; else return 1; fi ;;
    install-existing) [ "$CASE" = otheruser ] && touch "$MODPATH/installed" ;;
    install) [ "$CASE" = missing ] && [ "$(cat)" = original ] && touch "$MODPATH/installed" ;;
  esac
}
for CASE in present otheruser missing corrupt rejected; do
  rm -f "$MODPATH/calls" "$MODPATH/installed"
  if (ensure_speech_engine); then result=ok; else result=fail; fi
  case "$CASE" in
    present) [ "$result" = ok ] && [ "$(cat "$MODPATH/calls")" = path ] || exit 1 ;;
    otheruser) [ "$result" = ok ] && ! grep -qx install "$MODPATH/calls" || exit 1 ;;
    missing) [ "$result" = ok ] && grep -qx install "$MODPATH/calls" || exit 1 ;;
    corrupt) [ "$result" = fail ] && ! grep -qx install "$MODPATH/calls" || exit 1 ;;
    rejected) [ "$result" = fail ] && grep -qx install "$MODPATH/calls" || exit 1 ;;
  esac
done
echo "Speech engine installer checks passed: 5"
