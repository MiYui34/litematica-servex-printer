# Litematica Servex Printer

[English](README.md) · 简体中文

在 Minecraft 26.1 和 26.2 中，按投影自动放置方块。打印行为来自 SGU，扫描、材料请求和潜影盒有序存回沿用 Yur1Ca 的 Hana 框架。

## 安装与使用

1. 选择与 Minecraft 版本对应的 JAR，放入客户端的 `mods` 目录。客户端需要 Fabric Loader、Fabric API、MaLiLib 和 Litematica。
2. 用 Litematica 加载投影，把材料放进背包，走到目标的交互范围内。
3. 按 `Caps Lock` 开始或停止打印。打印设置可调整工作半径、间隔，以及是否修正投影中的错误方块。
4. 使用快捷潜影盒取料时，选择与服务器匹配的开盒方式，并在 Litematica 的 `pickBlockableSlots` 中预留可用槽位。开启有序存放后，Hana 的有序存放控制器负责材料存回。

服务端安装可选。装有 Fabric Loader 和 Fabric API 的服务端可以使用与客户端相同的 JAR。双方支持校验通道时，服务端检查目标、支撑方块和主手，再把点击交给原版处理。如果服务器未提供该通道，客户端使用原版交互包。

`placeUsePacket` 默认关闭。开启后，普通水平朝向放置会先发送转向，等下一 tick 再点击。背包物品通过原版容器交换包切入主手。

## 构建

使用 JDK 25 和仓库的 Gradle 9.7.1 Wrapper。在 Windows PowerShell 中执行

```powershell
.\gradlew.bat :26.1:build :26.2:build verifyArchitecture
```

两个可安装的 JAR 分别位于 `versions/26.1/build/libs/` 和 `versions/26.2/build/libs/`。

[移植说明](docs/PORT-NOTES.md) · [SGU 原项目](https://github.com/Melationin/SGU-litematica-printer) · [Hana 框架](https://github.com/Yur1Ca/litematica-printer) · [AGPL-3.0 许可证](LICENSE.md)
