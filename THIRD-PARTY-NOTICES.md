# 第三方组件与许可声明（THIRD-PARTY NOTICES）

本项目在 APK 中内置并链接了以下开源组件：

| 组件 | 版本 | 许可 | 用途 / 形态 | 获取源码 |
|---|---|---|---|---|
| FreeRDP | 3.35.0（stable-3.0，commit `61927fa`） | Apache License 2.0 | RDP 协议引擎。`libfreerdp-android.so`、`libfreerdp3.so`、`libfreerdp-client3.so`、`libwinpr3.so` 原生库；`com.freerdp.freerdpcore.utils.KeyboardMapper` 等 Java 类源自其官方 Android 端口（`client/Android/Studio/freeRDPCore`），文件头保留原许可声明 | https://github.com/FreeRDP/FreeRDP |
| aFreeRDP（FreeRDP Android 官方示例） | 随 FreeRDP 3.35.0 | Apache 2.0 / MPL 2.0（文件头声明） | `LibFreeRDP.java` 为基于其同名文件重写的精简版本，保留 MPL 2.0 文件头 | https://github.com/FreeRDP/FreeRDP/tree/master/client/Android |
| OpenSSL | 4.0.1 | Apache License 2.0 | TLS / CredSSP 加密。`libssl.so`、`libcrypto.so` | https://github.com/openssl/openssl |
| uriparser | 1.0.2 | MIT License | URI 解析。`liburiparser.so` | https://github.com/uriparser/uriparser |
| AndroidX / Material Components | 见 `android/app/build.gradle.kts` | Apache License 2.0 | 界面与基础库（由 Gradle 解析） | https://github.com/androidx |

## 说明

1. **FreeRDP** 官方 Android 端口的 JNI C 源码归档在 `native/cpp/`，未作修改；构建补丁见 `native/ExternalOpenSSL.cmake.patch`（仅把 OpenSSL 外部构建的 `make -j` 改为 `make -j2`，针对小内存构建机）。
2. 本项目自己编写的 Kotlin / Java 代码以 **Apache License 2.0** 发布（见 `LICENSE`）。
3. `android/app/src/main/java/com/freerdp/freerdpcore/services/LibFreeRDP.java` 文件头注明：*Based on aFreeRDP's LibFreeRDP.java … Licensed under the Mozilla Public License, v. 2.0*，该文件本身继续以 MPL-2.0 提供；它与本项目其余 Apache-2.0 代码同为开源许可、可共同分发。
4. 依据 Apache-2.0 / MPL-2.0 的要求，上述版权与许可声明随仓库保存；如需重新分发，请保留本文件与相关文件头声明。