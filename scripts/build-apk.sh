#!/usr/bin/env bash
# 一键构建 debug APK（Linux / macOS）
# 依赖：JDK 17、Android SDK（platforms;android-34、build-tools;34.0.0）
set -euo pipefail
cd "$(dirname "$0")/../android"

: "${JAVA_HOME:=/usr/lib/jvm/java-17-openjdk-amd64}"
: "${ANDROID_HOME:=${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
export JAVA_HOME ANDROID_HOME

if [ ! -f local.properties ] && [ -d "$ANDROID_HOME" ]; then
  echo "sdk.dir=$ANDROID_HOME" > local.properties
fi

if [ -x ./gradlew ]; then
  ./gradlew :app:assembleDebug --no-daemon
else
  gradle :app:assembleDebug --no-daemon
fi

APK=app/build/outputs/apk/debug/app-debug.apk
cp -f "$APK" ../release/DroidDesk-RDP-debug.apk
echo "APK 已生成: $(cd .. && pwd)/release/DroidDesk-RDP-debug.apk"
