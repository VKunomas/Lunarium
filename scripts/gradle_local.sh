#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TOOLCHAIN_DIR="$ROOT_DIR/.toolchain"

export JAVA_HOME="$TOOLCHAIN_DIR/jdk-17"
export ANDROID_HOME="$TOOLCHAIN_DIR/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export ANDROID_USER_HOME="$TOOLCHAIN_DIR/android-user-home"
export GRADLE_USER_HOME="$TOOLCHAIN_DIR/gradle-home"
export JAVA_TOOL_OPTIONS="-Duser.home=$TOOLCHAIN_DIR/user-home"
mkdir -p "$ANDROID_USER_HOME" "$TOOLCHAIN_DIR/user-home"
export PATH="$JAVA_HOME/bin:$TOOLCHAIN_DIR/gradle/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/build-tools/35.0.0:$PATH"

exec "$TOOLCHAIN_DIR/gradle/bin/gradle" -p "$ROOT_DIR/android" --no-daemon "$@"
