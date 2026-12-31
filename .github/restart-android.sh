#!/usr/bin/env bash
# Restarts Android in the emulator, but not the emulator itself.
#
# Android 10 sometimes starts before the emulator has set the memory limit for apps. All apps then get only 16 MB, and
# the tests run out of memory. After the restart, Android uses the limit, because it is set by then.
set -euo pipefail

adb root
adb wait-for-device
limit=$(adb shell getprop dalvik.vm.heapsize)
echo "Memory limit for apps: ${limit:?is not set}"

adb shell 'setprop sys.boot_completed 0; stop; start'
# shellcheck disable=SC2016 # The emulator runs this part.
timeout 300 adb shell 'until [ "$(getprop sys.boot_completed)" = 1 ]; do sleep 1; done'
# The start screen is there a little later.
adb shell 'until pidof com.android.systemui > /dev/null; do sleep 1; done'
sleep 10
