# DreamsMod

面向 **Minecraft Java 26.4 (Fabric)** 的可自定义参数与预设模组。

## 环境与工具链

| 项目 | 版本 |
| :--- | :--- |
| Minecraft | `26.4` |
| Fabric Loader | `0.20.1` |
| Fabric API | `0.169.4+26.4` |
| Fabric Loom | `1.20-SNAPSHOT` |
| Gradle Wrapper | `9.9.4` |
| Java | `25+`（编译目标 `--release 25`） |

## 项目结构

```text
DreamsMod/
├── docs/
│   ├── DreamsMod.md                         # 需求与界面设计文档
│   ├── MC26.4_核心功能注入与Dream预设数值规范.md  # 战利品热改/自瞄/证据隐藏注入架构与 Dream 预设总表
│   ├── MC26.4_玩家运动属性完整清单.md           # 实体属性与源码硬编码运动参数清单
│   ├── MC26.4_坐标反算因素_不含F3.md            # 坐标反推相关方块模型/云相位/偏移清单
│   ├── MC26.4_独立概率完整清单.md               # 非战利品表的源码硬编码/组件独立概率清单
│   └── MC26.4_交互与范围距离完整清单.md         # 交互、容器保持、拾取与环境感知距离清单
├── gradle/wrapper/                      # Gradle 9.9.4 Wrapper
├── src/
│   ├── main/                            # 通用/服务端逻辑与资源
│   │   ├── java/com/l1tton/dreamsmod/
│   │   └── resources/
│   └── client/                          # 客户端逻辑、UI 与客户端 Mixin
│       ├── java/com/l1tton/dreamsmod/client/
│       └── resources/
├── build.gradle
├── gradle.properties
└── settings.gradle
```

## 构建与运行

请确保使用 **JDK 25 及以上** 运行 Gradle（如果系统默认 `java` 为旧版本，请先设置 `JAVA_HOME`）：

```powershell
# Windows PowerShell 示例
$env:JAVA_HOME = "C:\Program Files\Java\jdk-26.0.2"
.\gradlew.bat build
```

启动开发客户端：

```powershell
.\gradlew.bat runClient
```

## 规划模块概览

详见 `docs/DreamsMod.md`：

1. **参数修改**：玩家运动参数（含鞘翅水平阻力 0.9929 等 Dream 预设）、战利品表热更新修改、瞄准与自动攻击辅助、非战利品表独立概率修改（末影之眼碎裂率等）、交互与容器保持距离调节（无限距离工作台合船等）。
2. **证据隐藏**：方块坐标偏移/随机变体控制、饥饿条异常抖动、云朵相位异常移动、附魔光效跳变、关闭容器/背包时的组合异常及其他彩蛋项。
3. **游戏内主面板**：参考投影模组的半透明绿色边框分级界面，支持各级别一键切换 Dream 预设与恢复默认。
