#!/usr/bin/env bash
# 重新交叉编译 FreeRDP 原生库（arm64-v8a）。仅 Linux x86_64 构建机可用。
# 依赖：Android NDK r26b、CMake>=3.22、Ninja、Perl、约 4GB 内存 + 1.5GB 磁盘。
# 用法：按本机情况修改下面的路径变量后执行 bash scripts/build-native.sh
set -euo pipefail

REPO_DIR="$(cd "$(dirname "$0")/.." && pwd)"
WORK="${WORK:-$HOME/work}"
NDK="${ANDROID_NDK_ROOT:-$WORK/android-ndk-r26b}"
FREERDP_DIR="$WORK/freerdp"
BUILD_DIR="$WORK/build-arm64"
TAG="${FREERDP_TAG:-stable-3.0}"

mkdir -p "$WORK"
if [ ! -d "$FREERDP_DIR" ]; then
  git clone --depth 1 -b "$TAG" https://github.com/FreeRDP/FreeRDP.git "$FREERDP_DIR"
fi

# 1) 小内存构建机补丁：make -j -> make -j2
if ! grep -q "make -j2" "$FREERDP_DIR/client/Android/cmake/ExternalOpenSSL.cmake"; then
  (cd "$FREERDP_DIR" && patch -p1 < "$REPO_DIR/native/ExternalOpenSSL.cmake.patch")
fi

export ANDROID_NDK_ROOT="$NDK"
export ANDROID_NDK="$NDK"

if [ ! -d "$BUILD_DIR" ]; then
  cmake -S "$FREERDP_DIR/client/Android/Studio/freeRDPCore/src/main/cpp" -B "$BUILD_DIR" -GNinja \
    -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-24 -DCMAKE_BUILD_TYPE=Release \
    -DWITH_OPENSSL=ON -DWITH_FFMPEG=OFF -DWITH_OPENH264=OFF -DWITH_OPUS=OFF \
    -DWITH_WEBP=OFF -DWITH_JPEG=OFF -DWITH_PNG=OFF -DWITH_CJSON=OFF -DWITH_MEDIACODEC=OFF
fi

PREFIX="$FREERDP_DIR/client/Android/Studio/freeRDPCore/src/main/jniLibs/arm64-v8a"

# 2) 关键：限定 pkg-config 只搜索安卓前缀，避免误用宿主机库（如 x86_64 json-c）
PKG_CONFIG_LIBDIR="$PREFIX/lib/pkgconfig" PKG_CONFIG_PATH= cmake --build "$BUILD_DIR" -j2

# 3) 拷贝产物并去符号
DST="$REPO_DIR/android/app/src/main/jniLibs/arm64-v8a"
mkdir -p "$DST"
cp "$BUILD_DIR/libfreerdp-android.so" "$PREFIX"/lib/libfreerdp3.so "$PREFIX"/lib/libfreerdp-client3.so \
   "$PREFIX"/lib/libwinpr3.so "$PREFIX"/lib/libssl.so "$PREFIX"/lib/libcrypto.so "$PREFIX"/lib/liburiparser.so "$DST"/
STRIP="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip"
for f in "$DST"/*.so; do "$STRIP" --strip-unneeded "$f"; done
echo "原生库已更新到 $DST"
