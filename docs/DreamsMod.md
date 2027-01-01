# DreamsMod

## 要求的功能实现

> 每项功能有全面的可自定义修改参数；凡真实存在历史事件、社区取证或名场面争议的模块均提供可以一键选择的「Dream 参数 / Dream 推荐」。
>
> **「Dream 参数 / Dream 推荐」核心准则**：严格遵循 **「Dream 实际上干了什么」**（即他实际开启过的参数修改，以及他在剪辑/作假录像中实际暴露的穿帮与**没注意到的原版破绽**），**绝不掺杂马后炮式的“怎么做最好 / 怎么帮作弊者完美隐藏”优化**；无真实历史出处的扩展模块在点击「Dream 的设置」时严格保持原版默认，不掺杂凑数项。
>
> **作用域隔离与多目标玩家机制**：所有功能修改**严格仅对目标玩家本人生效**——单人模式默认对本地玩家生效；开放局域网或多人服务端支持通过管理员命令（如 `/dreamsmod target add|remove|list|clear <玩家>`）指定**一名或多名**目标玩家，未列入名单的猎人玩家及自然环境触发均完全保持原版。
>
> **信源核查分级标签说明**：
> - **`[官方实锤/本人承认]`**：经速通审核团队统计报告实锤且 Dream 本人公开承认，或经服务端配置核实确认。
> - **`[取证破绽/视觉与种子逆向]`**：经多方相机遥测视觉核算、种子破解（Seed Cracking）复现存档或帧级内部时钟取证（Jolt Cracking）核实的技术证据与穿帮破绽。
> - **`[社区指控/多方交叉争议]`**：源自特定锦标赛、决斗、跑酷科普或猎人游戏名场面的技术拆解与争议指控，尚未有官方赛事处罚或本人自白定论。

### 一、参数修改

#### 1. 玩家运动修改

- **Dream 参数**：
  1. 新型空气动力学鞘翅：将鞘翅每刻水平速度保留率（空气阻力乘数）从 `0.99` 改为 `0.9929`（即每刻水平空气阻力损耗由 `1%` 降至 `0.71%`，作用于 `velX`, `velZ`）
     - *信源 `[取证破绽/视觉与种子逆向]`*：直接源自 B 站 UP 主 **强走药大葱** 于 **2026-11-23** 发布的相机遥测视觉核算视频《**最新证据表明dream使用了新型空气动力学鞘翅**》（https://www.bilibili.com/video/BV1LuyQzPEPp ，公开了 1.16.4 Fabric 相机遥测复现模组 https://www.mediafire.com/file/npyzmmbagiyojo3/camera-telemetry-1.16.4-0.2.1.jar/file 、配置 https://www.mediafire.com/folder/dxzjauv49t5zl/config 及原版地图 https://noxcrew.com/creations/terraswoopforce ），联合海外多方路线与帧级对比——包括 MCC 12《Terra Swoop Force》各队最快视角（https://www.youtube.com/watch?v=1PCD0Uqf8Bc ）、AlphaCubed 对比世界纪录保持者 `rambells`（世界纪录原片 https://www.youtube.com/watch?v=hlcqnt5B9y8 ）的可视化分析（https://www.youtube.com/watch?v=awpH3uQWAlg / B 站熟肉 https://www.bilibili.com/video/BV1WGfFBHE6K ）以及 **Karl Jobst**（2026-03-03）《*Huge Dream Cheating Scandal!*》`28:06` 鞘翅速度异常章节（https://www.youtube.com/watch?v=6RGqs-Nyhq8 / B 站熟肉 https://www.bilibili.com/video/BV1UuXyBzEQg ，驳斥“服务端 BUG 说”并指出符合客户端物理补丁特征）——经多方视觉与轨迹拟合核算得出水平速度每刻保留率由原版 `0.99` 改为了 **`0.9929`**。
  2. 总是在方块的最边缘起跳，使得跑酷时不会失误
     - *信源 `[社区指控/多方交叉争议]`*：源自 **Karl Jobst**《*Huge Dream Cheating Scandal!*》（2026-03-03，https://www.youtube.com/watch?v=6RGqs-Nyhq8 / B 站熟肉 https://www.bilibili.com/video/BV1UuXyBzEQg ）——该片在审慎剔除早期部分跑酷统计与键盘降噪论据（`02:28` / `10:29`）的偏差后，结合 `06:32` 粘液块异常边缘跳与 **`36:05` 鱼骨关卡长时间直播录像挖掘**，确证其具备非人边缘起跳一致性（“即便失误也从未因跳晚走下边缘而跌落”）；后续 **Dart Spark**《*Debunking Dream's Responses With Parkour Tick Mechanics*》（https://www.youtube.com/watch?v=S5d5FMmMo-U ）、《*More PROOF Dream Cheated at Parkour!*》（https://www.youtube.com/watch?v=wIl8xdE60iU ）亦进一步从 **MCC 10 / MCC 11《Parkour Warrior》** `1-tick` 极限借地刻机制反驳了 Dream 的辩解。
  3. 可以跳的更远一点点
     - *信源 `[社区指控/多方交叉争议]`*：源自 Dream 早年声称靠动量可实现 5–6 格极限远跳的视频《*Unsolved Mystery of Minecraft's Longest Jump*》（https://www.youtube.com/watch?v=mkmSks-M3tc ）引发的跑酷技术圈拆解打假——跑酷博主 **happyheart** 等人专门发视频逐条反驳其物理极限与前置助跑误导，迫使 Dream 在副频道 *DreamXD* 专门上传《*Response: Debunking the Unsolved Mystery of Minecraft's Longest Jump*》（https://www.youtube.com/watch?v=yZWangCX0LY ）回应承认对 6 格跳等物理极限表述不严谨；同时结合猎人游戏极限跨峡谷跑酷与 MCC 跑酷刻级位移曲线分析（https://www.youtube.com/watch?v=S5d5FMmMo-U ）。
  4. 能够被击退到更远的距离
     - *信源 `[社区指控/多方交叉争议]`*：源自猎人游戏多次高塔/悬崖起跳瞬间吃猎人攻击或爆炸冲量（Damage Boost）飞跃超出常规跳跃抛物线极限、精准落入远处水面/单格水的物理距离争议（代表名场面合集：https://www.youtube.com/watch?v=ndl6ljivx-Y ；预设放大受击与爆炸击退 `knockback_resistance = -0.35`、地面受击竖直上限 `0.46`、爆炸冲量 `1.25×`；若需 PvP 减击退等反向调节，直接通过下方完整功能滑块自定义，不混入 Dream 预设）。
- **完整功能**：
  - 可完整自定义调整玩家各项有关运动的参数，使得玩家的运动行为发生改变。
  - 完整相关参数可见 [MC26.4_玩家运动属性完整清单.md](./MC26.4_玩家运动属性完整清单.md)。
  - 修改仅对目标玩家本人生效（支持服务端命令设置一名或多名目标玩家）。

#### 2. 战利品表修改

- **Dream 参数**：
  1. 更高的猪灵交易珍珠爆率，具体见 Dream 调整
     - *信源 `[官方实锤/本人承认]`*：**Minecraft Java Speedrunning Team (MST)** 于 2020 年 12 月 11 日发布的 29 页官方调查报告《*Dream Investigation Results*》（论文 PDF：https://mcspeedrun.com/dream.pdf ；Geosquare 官方解读视频：https://www.youtube.com/watch?v=-MYw9LcLCb4 ；Karl Jobst 深度复盘：https://www.youtube.com/watch?v=f8TlTaTHgzo / B 站熟肉 https://www.bilibili.com/video/BV1SK411M7LG ）：Dream 在 2020 年 10 月的 6 场 1.16.1 速通直播中，**262 次猪灵交易出货 42 次末影珍珠（实测率 `16.03%`，1.16.1 原版为 `20/423 ≈ 4.73%`、单次 `4–8` 颗；26.4 原版已下调为 `10/469 ≈ 2.13%`、单次 `2–4` 颗，预设据此校准为 `90/549 ≈ 16.39%`、单次 `4–8` 颗）**；2021 年 5 月 30 日 Dream 在 **Pastebin 公开自白信**（互联网档案馆存档：https://web.archive.org/web/20210531031312/https://pastebin.com/7nfjLwi3 ）中正式承认其团队为录制挑战/猎人游戏省去刷物资时间编写的后台插件/录制模组调高了掉落率（含 1.15 末影人珍珠与 1.16 猪灵交易珍珠）。
  2. 更高的烈焰棒爆率
     - *信源 `[官方实锤/本人承认]`*：同上 **MST 2020 官方调查报告**（https://mcspeedrun.com/dream.pdf 、https://www.youtube.com/watch?v=-MYw9LcLCb4 ）与 **Dream 2021 Pastebin 自白**（https://web.archive.org/web/20210531031312/https://pastebin.com/7nfjLwi3 ）——同一批 6 场直播中 **击杀 305 只烈焰人掉落 211 根烈焰棒（实测率 `69.18%`，原版 `50%`，预设据此校准为 `70%`；两项联合偏差修正概率约 `1 / 7.5 万亿`）**。
  3. 更高的末影人珍珠爆率
     - *信源 `[官方实锤/本人承认]`*：源自 **Dream 2021 年 5 月 30 日 Pastebin 公开自白信**（互联网档案馆快照：https://web.archive.org/web/20210531031312/https://pastebin.com/7nfjLwi3 ，本地归档 `dream_pastebin_7nfjLwi3_extracted.txt` 第 `31`、`35` 行）——Dream 明确承认团队在挑战视频及涉事 1.16 客户端录制模组中一并大幅调高了末影人掉落末影珍珠的概率（原文：*"enderman dropped pearls at a much higher percentage"*；26.4 原版无抢夺为 `50%`，预设校准为基础保底 `85%` 掉 `1` 颗，抢夺按原版额外叠加）。
  4. 总是能从对应遗迹容器中 `100%` 开出经社区种子逆向查实的猎人游戏异常战利品：废弃传送门箱子必出 **冰霜行者 II 的金靴子**，沙漠神殿箱子必出 **冲击 II / 击退 II 的附魔书**，要塞祭坛走廊箱子（`minecraft:chests/stronghold_corridor`）必出 **末影珍珠**（要塞十字路口箱与图书馆箱及游戏内其余容器保持原版默认，开放完整自定义调节）
     - *信源 `[取证破绽/视觉与种子逆向]`*：源自 **masterwyatt** 联合种子破解团队（Ploomsy 等）于 2026 年 10 月发布的历时一年调查纪录片《*I Investigated Dream Faking his Manhunts*》（https://www.youtube.com/watch?v=Q934KcLk9gM `18:36 - The Missing Pearl` & `25:16 - Loot Mismatch` / B 站熟肉 https://www.bilibili.com/video/BV1tRpX6dEzJ ）。破解《*Minecraft Speedrunner VS 4 Hunters*》（涉事原片：https://www.youtube.com/watch?v=7BCojznmtRE ）等剧集的真实世界种子后发现：① Dream 急缺最后一颗末影珍珠合眼激活末地传送门时，打开要塞祭坛走廊箱（`chests/stronghold_corridor`）恰好摸出 `1` 颗末影珍珠，而复现真实世界种子证实该箱其余战利品完全吻合、唯独原版种子绝不会生成这颗末影珍珠（`18:36`）；② 名场面中开出 **冰霜行者 II（`Frost Walker II`）金靴子** 的废弃传送门箱子，以及沙漠神殿箱子中开出弓箭自推/控距用高阶附魔书（**冲击 II `Punch II` / 击退 II `Knockback II`**），在原版该种子下同样根本不会生成对应物品（`25:16`）；故 Dream 预设仅将这三处经社区种子逆向查实的物品在对应遗迹箱子中设为 `100%` 必出，不掺杂其他未查实的容器或凑数附魔。
- **完整功能**：
  - 自定义调整全部战利品表的概率、权重与数量区间，并支持在任意容器/战利品表中手动增删、自定义核心注入附加池的物品种类、指定附魔词条/等级与权重；分类清晰，可在各级面板一键恢复默认。
  - **修改仅对目标玩家本人生效**（支持服务端命令指定一名或多名目标玩家；猎人、自然生物或漏斗/发射器触发均保持原版战利品表）；确认后立即生效，无需重启游戏服务端或重载数据包。

#### 3. 瞄准攻击修改

- **Dream 参数**：
  1. 准星自动玩家（强度适中）
     - *信源 `[社区指控/多方交叉争议]`*：源自 **Karl Jobst**《*Huge Dream Cheating Scandal!*》（2026-03-03，https://www.youtube.com/watch?v=6RGqs-Nyhq8 `32:03 PVP自瞄指控分析` / B 站熟肉 https://www.bilibili.com/video/BV1UuXyBzEQg ，对比近期与早期战斗录像指出其准星跟踪异常平滑且反应速度超出人类常规极限），以及 **GlesticOfficial**《*Investigating Dream's \$100K MrBeast Duel*》（https://www.youtube.com/watch?v=OuwEMf8khRw / B 站熟肉 https://www.bilibili.com/video/BV1y9HM69EJ5 ）与《*Was Dream Aimbotting in Minecraft | Full Report*》（https://www.youtube.com/watch?v=ca-NuR3Syug ）针对 10 万美元 Technoblade 决斗的平滑自瞄与满冷却攻击时机指控（注：Glestic 书面报告的部分统计建模在社区存在争议，但 PvP 平滑锁敌指控已成独立讨论热点）。
- **完整功能**：
  - 可选择生效的对象：其他玩家 / 生物 / 全部实体
  - 可调整生效强度：准星最大跟随角速度、吸附范围、准星最大加速度
  - 自动攻击：打开 / 关闭 / 仅满蓄力时
  - *Ps：仅对玩家本人生效*

#### 4. 独立概率修改（非战利品表）

- **Dream 参数**：
  1. 更低的投掷末影之眼碎裂率：将投掷末影之眼碎裂概率从原版 `20%` 调低至 `5%`（`95%` 存活并掉落物品）
     - *信源 `[官方实锤/本人承认]`*：源自 **Dream 2021 年 5 月 30 日 Pastebin 公开自白信**（互联网档案馆快照：https://web.archive.org/web/20210531031312/https://pastebin.com/7nfjLwi3 ，本地归档 `dream_pastebin_7nfjLwi3_extracted.txt` 第 `35` 行）——Dream 亲口承认涉事 1.16 客户端录制模组除猪灵交易与烈焰棒外，还一并调低了投掷末影之眼时的碎裂率（原文：*"This actually included a couple other things that weren’t mentioned at all during the controversy much as far as I’m aware. Ender eyes had a low chance of breaking when thrown, and enderman dropped pearls at a much higher percentage"*）。
  2. 更高的末影人自然刷新率：将目标玩家周围主世界/下界末影人自然刷新权重与诡异森林/灵魂沙峡谷刷怪势能上限统一提升至原版的 `4.0×`
     - *信源 `[官方实锤/本人承认]`*：同上 **Dream 2021 年 5 月 30 日 Pastebin 公开自白信**（本地归档 `dream_pastebin_7nfjLwi3_extracted.txt` 第 `31` 行）——Dream 明确承认在挑战/猎人视频中常驻调高了末影人的刷新率与珍珠掉落率以省去漫长找怪刷珍珠时间（原文：*"In our challenge videos, before 1.16 we always increased the enderman spawn rates and pearl drop rates out of convenience and we’ve mentioned that openly before"*）。
  - *(边界核查说明：除上述两项本人自白实锤承认的参数外，其余 30 类非战利品表独立概率——包括珍珠刷末影螨率、野马/宠物驯服率、铁砧/装备耐久损耗率，以及对应 masterwyatt 纪录片 `20:52 - Impossible Eye Mismatch` 的要塞末地传送门框架天生预填末影之眼概率 `10%`——在一键「Dream 的设置」下均严格保持原版默认值，仅通过下方完整自定义滑块供玩家自由调节。)*
- **完整功能**：
  - 自定义调整战利品表以外、直接由源码硬编码或物品/附魔/环境组件判定的各类独立概率与随机耗时区间（涵盖投掷弹射物、耐久/铁砧/附魔触发、生物驯服与转化、末影人自然刷新倍率、要塞末地门框预填末影之眼率、刷怪笼间隔与刷怪词条、饮食副作用与骨粉催化等）。
  - 分类清晰，可在各级面板一键恢复默认，所有修改均按服务端指定的目标玩家名单隔离生效（仅对目标玩家本人及其周边刷怪圈生效），修改立即生效。
  - 完整相关参数可见 [MC26.4_独立概率完整清单.md](./MC26.4_独立概率完整清单.md)。

#### 5. 交互与范围距离修改

- **Dream 参数**：
  1. 无限距离工作台 / 方块容器保持：打开工作台或方块容器界面后无视距离保持开启（不因高空坠落或远离自动关闭 GUI；实体交易界面与告示牌编辑保持距离维持原版默认，开放下方完整自定义调节）
     - *信源 `[官方实锤/本人承认]`*：源自《*Minecraft Speedrunner VS 5 Hunters*》（2021 年 4 月，涉事原片：https://www.youtube.com/watch?v=RJ0jdO5ZfU4 ）轰动全网的**高空坠落放工作台合成船落地（Mid-Air Crafting Table Boat Clutch）**名场面争议（亦见 **masterwyatt**《*I Investigated Dream Faking his Manhunts*》章节 `28:02 - The Boat Clutch...`，https://www.youtube.com/watch?v=Q934KcLk9gM / B 站熟肉 https://www.bilibili.com/video/BV1tRpX6dEzJ ）。1.16 原版服务端在玩家下坠远离工作台超出保持上限（距方块中心 `8` 格；26.4 原版为距方块碰撞箱 `4.5 + 4.0 = 8.5` 格）时会强制关闭合成窗口，按重力加速度根本来不及合完木船；事后核实录制猎人游戏的定制服务端（源自 MunchyMC 练习服配置/插件）放宽或取消了方块容器打开后的距离强关校验。
  - *(核查剔除说明：先前扩写列入的“近战实体交互距离 3.2 格与 26.4 长矛盲区缩减”及“村民/流浪商人/告示牌无限保持”无历史实锤依据，已移出一键 Dream 预设，仅作为下方完整自定义功能保留。)*
- **完整功能**：
  - 可完整自定义调整玩家的方块/实体交互距离、命中框边距、打开方块/实体容器及告示牌编辑后的保持缓冲距离（均支持数值调节与无限保持）、横扫波及上限、掉落物/经验球拾取吸附范围、鱼钩不断线距离、睡眠距离及刷怪笼激活/猪灵仇恨感知半径等。
  - 完整相关参数可见 [MC26.4_交互与范围距离完整清单.md](./MC26.4_交互与范围距离完整清单.md)。
  - 修改仅对目标玩家本人生效（支持服务端命令指定一名或多名目标玩家）。

---

### 二、证据隐藏

> **设计背景总注**：本模块虽向玩家提供了真正用于防种子反推与防时钟鉴伪的实用选项（如「开启防反算屏蔽」「真随机抖动」「关闭云朵移动/附魔光效」），但所有标注 **`（Dream 推荐）`** 的默认选项均严格遵循 **「Dream 实际上干了什么（而不是怎么做最好）」**——即如实还原 Dream 当年**没注意到的原版反推破绽**（如未屏蔽植物坐标偏移与方块纹理旋转、未修改原版死亡 `100 XP` 掉落封顶）、**隐藏剪辑与备份回档实际暴露出的时钟断层、四大关窗即时穿帮与熔炉烧铁回档重现**，以及**其常驻录制模组的可见特征**。其中第 `1 ~ 6.4` 与第 `6.6` 项源自 **2026 年 10 月** 轰动社区的两大猎人游戏硬核取证调查——**masterwyatt** 的种子逆向纪录片《*I Investigated Dream Faking his Manhunts*》（https://www.youtube.com/watch?v=Q934KcLk9gM / B 站熟肉 https://www.bilibili.com/video/BV1tRpX6dEzJ ）与 **Dart Spark** 的 103 分钟帧级时钟取证长片《*Dream's "UNCUT" Manhunts Are a Lie*》（https://www.youtube.com/watch?v=WsWNWzSwVUA / B 站熟肉 https://www.bilibili.com/video/BV11Sp56yEzu ，交互式取证图表 https://dartjs.com/joltcracker/dream ；另见 B 站 UP 主 `AnaknSkywkr` 对 1v3 悬赏逃生原片 https://www.youtube.com/watch?v=R7klyFU_6xM 的同类实操打假 https://www.bilibili.com/video/BV19jpB6sE1X 及全事件汇总 https://www.bilibili.com/video/BV1xGnw6vE1o ）；第 `6.5` 项则联合源自 **2021 年 5 月** Dream 本人的 Pastebin 公开自白信及上述两大调查对其定制录制模组 F3 界面的取证抓包。

#### 1. 坐标反算

- 控制是否屏蔽/会话盐混淆可反推坐标与世界种子的 **9 类环境及地图视觉特征**，以防止被调查者反推坐标与种子——统一涵盖：① 39 种方块的 `OffsetType` 坐标偏移（植物、滴水石锥、硫磺尖刺等；单人模式下全量归零，开放局域网或联机多玩家环境下自动在全局跳过竹子、滴水石锥、硫磺尖刺这 3 个带碰撞箱方块以消除跨端碰撞错位，竹子仍通过客户端 `getSeed` 混淆竹节贴图）；② 38 种随机模型变体方块的客户端 `BlockState.getSeed` 种子；③ 旗帜飘动相位（`BannerRenderer`）；④ 雨雪列下落与纹理双公式相位（`WeatherEffectRenderer`）；⑤ 展示架无有效目标指南针/追溯指针的随机摆动相位（`ShelfRenderer`）；⑥ 世界边界纹理奇偶与 `cameraY` 相位（`WorldBorderRenderer`）；⑦ 沼泽/红树林沼泽 `2345L` 双色草斑（`GrassColorModifier.SWAMP` 会话盐坐标平移）；⑧ 生物群系交界 `4×4×4` Voronoi `biomeZoomSeed`（`SHA-256` 世界种子）着色边界（`ClientLevel.calculateBlockTint` 会话盐微扰）；⑨ 下界/有顶维度地图静态灰度坐标噪点（客户端 `MapTextureManager` 纹理上传层会话盐混淆，不污染服务端存档且仅本人生效，防从下界地图画面反推绝对 `(x, z)`）。另附可选子开关 **「手持/快捷栏指南针录屏视觉伪装」**（默认关闭，勾选后仅在本地渲染层让指南针表现为无目标乱转或固定偏角）。完整影响因素见 [MC26.4_坐标反算因素_不含F3.md](./MC26.4_坐标反算因素_不含F3.md)。
- **选项**：开启屏蔽 / **关闭屏蔽（Dream 推荐）**
  - **开启屏蔽**：启用上述全部 9 类无感屏蔽与会话盐混淆，真正阻断从录屏画面反推坐标与世界种子。
  - **关闭屏蔽（Dream 推荐）**：**不做防反算屏蔽，保持原版植物偏移、方块随机旋转与环境相位完全暴露**——因为 Dream 拍猎人游戏时只知道不露 F3 坐标，根本没注意到花草/竹子偏移与方块纹理旋转能被用来反推坐标与种子！
- *信源 `[取证破绽/视觉与种子逆向]`*：**masterwyatt**《*I Investigated Dream Faking his Manhunts*》（2026 年 10 月，章节 `5:15 - How we Find Dream's Manhunt Seeds`，https://www.youtube.com/watch?v=Q934KcLk9gM / B 站熟肉 https://www.bilibili.com/video/BV1tRpX6dEzJ ）——由于 Dream 未公开大部分猎人游戏种子且只防了 F3、完全没关原版植物哈希偏移与方块随机旋转，Minecraft@Home 等种子破解团队正是顺着视频画面中的花草/竹子偏移直接反推出精确坐标与真实世界种子，进而顺藤摸瓜查出后续箱子战利品与史莱姆区块造假。

#### 2. 饥饿值与血条等 HUD 状态栏抖动

- 统一控制 HUD 状态栏中**全部与 `Hud.tickCount` 锁死而非真随机**的四类抖动/波浪时钟——涵盖 **① 饥饿条抖动（`extractFood`）**、**② 残血红心抖动（`extractHearts`，`<= 2` 颗心残血时每刻 20 次/秒连续输出 10 bit，即便饱和度 `> 0` 饥饿条不抖，连续 4 刻 `0.2s` 即可被 Jolt Cracker 唯一锁死开机时长）**、**③ 生命恢复红心波浪跳动（`Regeneration` 金苹果波浪 `tickCount % 25`）** 与 **④ 水下窒息空氧气泡抖动（`extractAirBubbles`，每 2 刻 10 bit）**——以防止游戏运行时间推断或还原剪辑时钟穿帮。
- **选项**：正常 / 关闭抖动 / 真随机抖动 / **向后抖动（Dream 推荐）**
  - **关闭抖动**：统一关闭上述全部 4 类与 `Hud.tickCount` 绑定的状态栏抖动与生命恢复波浪跳动，彻底消除状态栏时钟信号。
  - **真随机抖动**：保留原版抖动与波浪手感，但将随机种子、饥饿条/气泡触发取模初相位及再生波浪相位与 `Hud.tickCount` 彻底脱钩，真正阻断 Jolt Cracker（含利用中国剩余定理的周期相位反推）从饥饿条、残血血条、恢复波浪或气泡推断运行时间。
  - **向后抖动（Dream 推荐）**：还原 Dream 没注意到状态栏内部时钟而留下的隐藏剪辑切点断层——按中等默认跳过频率（每秒检定 `15%`），饥饿条、残血红心、生命恢复波浪与窒息氧气泡的虚拟状态栏时钟跳过中间时段直接进入未来的抖动/波浪相位，并伴随一定的饥饿值视觉异常微跳（来回加减而不单向下降）；可自由调节跳过频率，在拉到很高的频率下，饥饿条看起来在不停抖动。
- *信源 `[取证破绽/视觉与种子逆向]`*：**Dart Spark** 于 **2026 年 10 月 10 日**发布的取证视频《*Dream's "UNCUT" Manhunts Are a Lie*》（https://www.youtube.com/watch?v=WsWNWzSwVUA / B 站熟肉 https://www.bilibili.com/video/BV11Sp56yEzu ；46 处切点交互式图表：https://dartjs.com/joltcracker/dream ，后经 `cheeseborger9` 等技术作者独立复核确认）。利用客户端饥饿条抖动伪随机种子与 `Hud.tickCount` 严格绑定的内部时钟特性（俗称 *Jolt Cracking*），在副频道 *DreamXD* 上传的《*5 Hunters UNCUT*》《*5 Hunters Finale Rematch UNEDITED*》《*4 Hunters Finale UNEDITED*》（涉事“未剪辑”原片示例：https://www.youtube.com/watch?v=WJw_PtZpnnQ ）三部录像中抓出 **46 处隐藏剪辑**——每逢剪辑切点，饥饿条就会跳过中间时段直接发生未来相位的抖动或出现饱食度微跳（Dream 事后在 Reddit 辩称系自定义“截图打点模组 Screenshot Mod”卡顿所致）。

#### 3. 云朵移动

- 控制云朵的移动方式，以防止出现剪辑破绽。
- **选项**：正常 / 关闭移动 / 向后移动（Dream 推荐）
- 在向后移动模式下，云朵偶尔会瞬间移动到未来一段时间才会出现的位置，可调节出现频率。
- *信源 `[取证破绽/视觉与种子逆向]`*：**Dart Spark**《*Dream's "UNCUT" Manhunts Are a Lie*》（https://www.youtube.com/watch?v=WsWNWzSwVUA / B 站熟肉 https://www.bilibili.com/video/BV11Sp56yEzu ）及社区剪辑鉴伪分析（如 B 站实操复盘 https://www.bilibili.com/video/BV19jpB6sE1X ）——云层按世界时间 `gameTime` 匀速西移，隐藏剪辑拼接两段不同时刻的素材时，天空云朵会在切点帧瞬间跳变至未来位置，与饥饿条时钟断层相互印证。

#### 4. 附魔光效变化

- 控制附魔光效的变化方式，以防止出现剪辑破绽。
- **选项**：正常 / 关闭光效 / 突然变化（Dream 推荐）
- 在突然变化模式下，物品的附魔光效会出现不连续的突然变化，可调节出现频率。
- *信源 `[取证破绽/视觉与种子逆向]`*：**Dart Spark**《*Dream's "UNCUT" Manhunts Are a Lie*》（https://www.youtube.com/watch?v=WsWNWzSwVUA / B 站熟肉 https://www.bilibili.com/video/BV11Sp56yEzu ）——手持装备与物品栏图标的紫色附魔流光由系统墙钟毫秒数连续驱动，隐藏剪辑或暂停补录拼接会导致流光条纹在切点帧发生肉眼与逐帧工具可见的相位突变。

#### 5. 关闭容器背包等时异常

关闭背包或容器或其他工作方块界面时，可能会在关窗瞬间出现以下可启用的即时异常：

1. 玩家位置出现轻微的变化（Dream 推荐）
2. 玩家的视角朝向出现轻微的变化（Dream 推荐）
3. 游戏时间发生数百 tick 的偏移（Dream 推荐）
4. 发生以上的状态栏（饥饿值/残血血条/恢复波浪/氧气泡）抖动 / 云朵移动 / 附魔光效变化（Dream 推荐；独立触发——即使上方 `2 ~ 4` 平时处于「正常」模式，关窗瞬间仍照常发生一次跳变，仅当某项被显式设为「关闭抖动 / 关闭移动 / 关闭光效」时才跳过该项；若已开启下方 `二.6.(5)` 定制精简小 F3，同步将累加 `Yaw` 单帧退绕 `360°` 整数倍归位）

- 可以统一调整出现概率，为 `1` 时则是每次关闭背包容器等 GUI 时都会发生。
- *信源 `[取证破绽/视觉与种子逆向]`*：**Dart Spark**《*Dream's "UNCUT" Manhunts Are a Lie*》（https://www.youtube.com/watch?v=WsWNWzSwVUA / B 站熟肉 https://www.bilibili.com/video/BV11Sp56yEzu ，切点数据 https://dartjs.com/joltcracker/dream ）与 **masterwyatt** 调查片（https://www.youtube.com/watch?v=Q934KcLk9gM / B 站熟肉 https://www.bilibili.com/video/BV1tRpX6dEzJ ）——为掩盖回档重录或暂停拼接，大量隐藏剪辑点专门选在**关闭背包/箱子/熔炉/工作台 GUI 的那一帧**（借界面消失与鼠标回中打掩护），由此在关窗帧留下四大即时穿帮：① 重录站位未能亚像素级重合导致关窗瞬间坐标微移；② 关窗帧准星 Yaw/Pitch 微偏；③ 世界时间与 `WorldClocks` 天光跳变数百 ticks；④ 状态栏、云层与附魔流光三条独立时钟（及精简 F3 累加 `Yaw`）在关窗帧同步跳变。（注：原列于此处的“取出物品重开时重现”经复核 JoltCracker 全部 46 处原始切点证实系 `5hfr` `01:04:22|16` 的**熔炉烧铁回档穿帮**，现已独立迁入下方 `二.6.(6) 熔炉与容器取出物品重现` 并支持完整的熔炉烧炼回档与多选物品配置。）

#### 6. 其他

1. 接近黑曜石柱时超过 100 点的经验值会被重置为 100（7 Level）（Dream 推荐）
   - *信源 `[取证破绽/视觉与种子逆向]`*：**masterwyatt**《*I Investigated Dream Faking his Manhunts*》（章节 `10:19 - Dream died in a Manhunt?`，https://www.youtube.com/watch?v=Q934KcLk9gM / B 站熟肉 https://www.bilibili.com/video/BV1tRpX6dEzJ ，最初由社区分析者 **Hugh Bear Boris** 发现）。在早期第二部猎人游戏《*Minecraft Speedrunner VS Hunter (SECOND EVER)*》（涉事原片：https://www.youtube.com/watch?v=eDZ-JOqewlA ，对阵 GeorgeNotFound）末地黑曜石柱追逐战中，两人视角在同一刻发生剪辑，切回后 Dream 经验从 **16 级骤降至 7 级零一点（恰好 `100` 点总经验）**——完美吻合 Minecraft 原版玩家死亡掉落经验封顶 `100 XP`（重捡后恰为 `7 级 + 3/7` 经验条）的底层机制，暴露 Dream 实际已在末地死亡并捡回经验重拍、剪去了死亡过程。
2. 玩家死亡经验掉落
   - 控制目标玩家死亡时的经验球掉落机制，用于隐藏死亡后捡回装备重拍的等级断层破绽或还原原版 `100 XP` 封顶穿帮。
   - **选项**：**正常（Dream 推荐）** / 关闭 / 原样掉落
     - **正常（Dream 推荐）**：保持原版玩家死亡经验掉落公式 `min(等级 × 7, 100)`（上限 `100` 点总经验，重捡后卡死在 `7 级 + 3/7` 经验条）——因为 Dream 在早期第二部猎人游戏末地死亡重拍时并未修改原版死亡经验掉落上限，导致 16 级死后捡回经验骤降为 `100 XP` 暴露死亡剪辑。
     - **关闭**：目标玩家死亡时不掉落任何经验球（`0 XP`），现场不留经验球痕迹。
     - **原样掉落**：无视原版经验折损与 `100 XP` 封顶，按玩家死前当前真实有效经验（当前等级分段累计经验 + 当前经验条进度点数，不读附魔未扣减的历史 `totalExperience`）`100%` 全额掉落，重拍捡回后等级与经验条与死前分毫不差。
   - *信源 `[取证破绽/视觉与种子逆向]`*：同上 **masterwyatt**《*I Investigated Dream Faking his Manhunts*》（章节 `10:19 - Dream died in a Manhunt?`，https://www.youtube.com/watch?v=Q934KcLk9gM / B 站熟肉 https://www.bilibili.com/video/BV1tRpX6dEzJ ）与 **Hugh Bear Boris** 对《*Minecraft Speedrunner VS Hunter (SECOND EVER)*》（https://www.youtube.com/watch?v=eDZ-JOqewlA ）末地 `16 级 -> 7 级 (100 XP)` 原版死亡经验封顶穿帮的取证分析。
3. 在任何区块生成史莱姆（Dream 推荐）
   - *信源 `[取证破绽/视觉与种子逆向]`*：**masterwyatt**《*I Investigated Dream Faking his Manhunts*》（章节 `31:40 - Impossible Slime Chunks`，https://www.youtube.com/watch?v=Q934KcLk9gM / B 站熟肉 https://www.bilibili.com/video/BV1tRpX6dEzJ ）。在《*Minecraft Speedrunner VS 5 Hunters FINALE*》（涉事原片：https://www.youtube.com/watch?v=44wLAzydRFU ）等剧集中，Dream 在地下击杀史莱姆获取粘液球（制作粘性活塞飞行器等）；但按破解出的真实世界种子与坐标核算，该位置**并非史莱姆区块（且非沼泽群系）**，原版代码绝无可能自然刷出史莱姆。
4. 让你首次挖掘沙砾时不会掉落燧石。（Dream 推荐）
   - *信源 `[取证破绽/视觉与种子逆向]`*：**masterwyatt**《*I Investigated Dream Faking his Manhunts*》（章节 `38:02 - The Revival Manhunts Are Strange`，https://www.youtube.com/watch?v=Q934KcLk9gM / B 站熟肉 https://www.bilibili.com/video/BV1tRpX6dEzJ ）。在 1.20+ 新系列《*Minecraft Speedrunner VS 2 Hunters REVIVAL*》（涉事原片：https://www.youtube.com/watch?v=3BLoozf3MlM ）开局约 `0:53` 处，Dream 挖下一块沙砾堵住水源完成摔死 Sapnap 的操作；然而 1.20+ 战利品表随机序列（`random_sequence`）由世界种子确定性驱动，复现该种子新档证明**全服挖下的第一块沙砾在数学上 100% 必掉燧石**，视频中却掉落了沙砾方块本身，证明存档此前已被加载挖过沙砾或服务端掉落遭到人为干预。
5. 录制模组定制精简小 F3 界面（Dream 推荐）
   - 一键开关（**Dream 推荐默认开启**）：将 F3 调试界面紧凑缩小（默认 `0.65×`，可调 `0.4×–1.0×`），并同步砍掉原版 F3 约九成条目——隐藏 `Day` 游戏天数 / `Local Difficulty`、`fabric` 客户端模组标签、区块缓存、简略模式下的生物群系以及右侧整列硬件/注视方块信息，**仅在左上角保留极小字号的 `XYZ` + `Yaw / Pitch`**（社区仿制模组即 *Dream HUD* / *F3 Lite*）；同时该自定义 `Yaw` **不做 `360°` 取模回绕、随转圈一直累加**，直至关闭 F3 或触发上方 `二.5` 关窗异常时单帧退绕 `360°` 整数倍归位。
   - *信源 `[官方实锤/本人承认]` & `[取证破绽/视觉与种子逆向]`*：联合源自 **Dream 2021 年 5 月 30 日 Pastebin 公开自白信**（互联网档案馆快照：https://web.archive.org/web/20210531031312/https://pastebin.com/7nfjLwi3 ，本地归档 `dream_pastebin_7nfjLwi3_extracted.txt` 第 `29` 行：*"You may notice it in my videos due to f3 being small or particles being reduced"*）、**masterwyatt**《*I Investigated Dream Faking his Manhunts*》（章节 `8:05 - George used commands?`，https://www.youtube.com/watch?v=Q934KcLk9gM / B 站熟肉 https://www.bilibili.com/video/BV1tRpX6dEzJ ）与 **Dart Spark** JoltCracker 帧级取证（https://dartjs.com/joltcracker/dream `5hfr` 切点 `01:36:34|11 - Yaw Cut`）。早期猎人游戏开原版完整 F3 时，曾不小心把 `Local Difficulty` 后的游戏天数 **`Day 6` 倒退回 `Day 0`** 露出来，直接自爆用了时间重置指令；因此 2020 年底之后他的定制录制模组不仅把 F3 缩得很小，还默认砍掉了天数、`fabric` 标签、区块、群系与右侧整列等约九成条目，只在左上角留极小字号的 `XYZ + Yaw / Pitch`，更绝的是这个自定义 `Yaw` 没写 `360°` 取模回绕会一直往上累加，结果在《*5 Hunters Finale Rematch UNEDITED*》（https://www.youtube.com/watch?v=Wt1J9FGGqOU ）挖洞转圈飙到 `408.5°` 后关背包剪辑帧一帧跳回 `48.5°` 被 JoltCracker 当场抓现行。
6. 熔炉与容器取出物品重现（Dream 推荐）
   - 在「其他」列表首行提供独立专属配置子页，统一控制**触发概率**（`0.00–1.00`，**Dream 推荐 `0.35`**）以及「熔炉取出物品重现」与「容器取出物品重现」两类独立规则：
     - **熔炉取出物品重现**（熔炉 / 高炉 / 烟熏炉）：**Dream 推荐开启，且指定物品仅限 `铁锭`（`minecraft:iron_ingot`）**。从产物格取出目标物品前（无论开炉前已烧好还是开炉期间刚烧出），记录当时的产物格数量及完整烧炼进度状态；关闭熔炉命中触发概率后，**下一次打开该熔炉时直接还原至拿出前的状态**（产物格恢复拿出前数量并保持对应燃烧与烧炼进度）。支持一键切换 **`全部物品`** 或通过 9 列物品选择器多选 **`指定物品`**（熔炉选择器顶部提供默认 `烧炼产物` 与 `全部物品` 两列切换）。
     - **容器取出物品重现**（箱子 / 木桶 / 潜影盒 / 末影箱等）：**Dream 推荐保持关闭**（不掺杂原片未发生的箱子刷物）。玩家手动开启后，记录关箱前最后一次从外部容器取出的目标物品与数量，关闭重开时在原槽位重现；同样支持一键 **`全部物品`** 或通过 9 列物品选择器（直接展示 `全部物品` 网格）单选/多选 **`指定物品`**。
   - *信源 `[取证破绽/视觉与种子逆向]`*：**Dart Spark** JoltCracker 官方取证数据集（https://dartjs.com/joltcracker/dream `5hfr` 切点 **`01:04:22|16 - Iron Dupe Cut`**，涉事原片《*Minecraft Manhunt 'UNEDITED' 5 Hunters FINALE REMATCH*》https://www.youtube.com/watch?v=Wt1J9FGGqOU ）。核查全部 46 处切点原始数据证实，唯一一处“取出物品重开重现”发生在**熔炉**而非箱子——服务端备份回档（Rollback）时间点略早于 Dream 从熔炉取出 `6` 个铁锭的操作，导致他在关炉切帧后再次打开该熔炉时，已被拿进背包的 `6` 个铁锭连同当时熔炉状态在产物格原样重现并被二次取出（而 `5h` `01:19:36|22 - Bastion Chest Cut` 仅为关箱帧准星微跳与 `War Pigs` 进度补丁，并无箱子物品复制）。

> **Dream 推荐标识说明**：二中标注（Dream 推荐）的是 Dream 推荐选项，有绿色的高亮标识，让人一眼能看见。可在各级面板中一键激活该级下方的所有 Dream 推荐选项。Dream 推荐默认是中等触发概率。

---

## 设计要求

0. 模组版本为 `26.4` 的 Fabric（战利品表热改、自瞄、证据隐藏双轨时钟/发包链路及全模块 Dream 预设精确数值详见 [MC26.4_核心功能注入与Dream预设数值规范.md](./MC26.4_核心功能注入与Dream预设数值规范.md)；游戏内 GUI 视觉、组件原语与物品搜索交互详见 [MC26.4_前端GUI界面设计规范.md](./MC26.4_前端GUI界面设计规范.md) 与离线交互原型 [dreamsmod_ui_demo.html](./prototype/dreamsmod_ui_demo.html)）。
1. 在游戏中打开主面板，分类分级明确，操作直观（主面板参考投影模组采用双列原版 MC 立体石砖大按钮入口，进入模块后采用顶部同级页签 + 类似原版「按键绑定」的半透明绿框滚动列表，行右侧对齐 `[控件] + [重置]` 与 `2px` 状态竖条；数值滑块附带 `[✎]` 精确手输切换）。
2. 采用类似于投影模组的半透明模组界面，保留原版 MC 立体像素贴图、原生像素字体与 16×16 真实物品图标，边框与激活/悬停高亮采取 Dream 标志性的绿色（`#55FF55`）。
3. 不需要加上一些额外无意义提示词语来总结功能。
4. 有对应的「Dream 的设置」和「恢复默认」等便捷操作选项（覆盖全局、大类、单页、子分组与单项重置）。
5. 战利品表修改支持全可视化搜索（按中文名/ID/分类检索战利品表、筛选原版池条目，并通过仿 MC 创造模式物品栏的槽位网格弹窗按中英文/ID 搜索任意物品与附魔等级注入附加必出池，无需手背注册表 ID）。
