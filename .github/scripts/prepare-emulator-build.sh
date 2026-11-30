#!/usr/bin/env bash
set -euo pipefail
for attempt in 1 2 3; do
  if gradle --no-daemon :app:assembleDebug :app:assembleDebugAndroidTest; then exit 0; fi
  if [ "$attempt" = 3 ]; then exit 1; fi
  sleep "$((attempt * 20))"
done
