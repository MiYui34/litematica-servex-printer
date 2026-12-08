# Litematica Servex Printer

English · [简体中文](README.zh-CN.md)

Print Litematica schematics in Minecraft 26.1 and 26.2. This port combines SGU placement and item switching with the Hana scanner, asynchronous material requests and ordered shulker storage.

## Install and print

1. Install the JAR for your Minecraft version in the client's `mods` directory alongside Fabric Loader, Fabric API, MaLiLib and Litematica.
2. Load a schematic, put its materials in your inventory and move within reach.
3. Press `Caps Lock` to start or stop printing. The printer settings control the radius, interval and correction of mismatched blocks.
4. For Quick Shulker retrieval, select the opening method supported by the server and allow a usable hotbar slot in Litematica's `pickBlockableSlots`. Hana's ordered storage controller handles returns when ordered storage is enabled.

A Fabric server with Fabric API can optionally install the same JAR. When both sides support guarded clicks, the server checks the planned target, support block and main hand before passing the click to vanilla. On servers without the channel, the client sends vanilla interactions.

Packet placement (`placeUsePacket`) is off by default. With it enabled, a regular horizontal placement sends rotation first and clicks on the following tick. Inventory swaps use the vanilla container click packet.

## Build

Use JDK 25 and the included Gradle 9.7.1 wrapper.

```sh
./gradlew :26.1:build :26.2:build verifyArchitecture
```

The standalone JARs are written to `versions/26.1/build/libs/` and `versions/26.2/build/libs/`.

[Port notes (Chinese)](docs/PORT-NOTES.md) · [SGU printer](https://github.com/Melationin/SGU-litematica-printer) · [Hana framework](https://github.com/Yur1Ca/litematica-printer) · [AGPL-3.0 license](LICENSE.md)
