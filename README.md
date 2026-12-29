# Lhmr 武器法术质变（lhmr_transmute）

给武器打上「法术学派」质变，让每一次普通攻击都能带出一段对应学派的法术伤害，并**参与 Iron's Spellbooks 体系的派系附着与 Spell Reaction 的法术反应**。

> Lhmr Weapon Spell Transmutation — applies a spell-school transmutation to weapons so melee hits carry a small spell-damage tick that participates in Iron's Spellbooks school attachment and Spell Reaction triggers.

![icon](src/main/resources/logo.png)

> **v4.0.0 及以上版本前置要求**：需要 [Lhmr（lhmiracleroad）v3.0+](https://www.curseforge.com/minecraft/mc-mods/lh-miracle-road) 及 [LH Weapon Strengthen（lhweaponstrengthen）v1.1.0+](https://www.curseforge.com/minecraft/mc-mods/lh-weapon-strengthen)。

## 它做什么

1. 在 **Lhmr 的武器强化台**里，把「学派标志物」放进宝石槽 + 一把 **下界合金重锤 / 远古重锤**，即可把武器质变为对应学派（后缀显示为「钻石剑 炽焰」这种形式）。
2. 质变后的武器：
   - **攻击伤害 −50%**（改写原版那条 modifier，不新增重复行）
   - **新增一段法术伤害**，数值 = `2 + 武器基础攻击 × 50%`，按 Iron's Spellbooks 的法术伤害管道结算（吃法术强度 / 法术抗性 / 护甲，能被 GTBC 法术暴击，能触发法术反应）
   - 命中时播放对应学派的粒子
3. 与 **Spell Reaction** 联动：饕餮（gluttony）与星辉（glintstone）两个学派由本模组自建附着与反应；其余学派的附着走 Spell Reaction 原生逻辑。
4. 除近战武器外，**弓弩 / 法杖 / 盔甲**也能质变（3.2.6 起）：
   - 弓 / 弩 / 三叉戟：远程攻击力 −10%，命中附加 `5 → 10` 点该学派法术伤害
   - 法杖：物理攻击压到 1（最低 0.5），`+5% → +10%` 该学派法术强度
   - 盔甲：`+5% → +10%` 该学派法术强度、`+5% → +10%` 通用法术抗性
   - 括号里的区间按强化等级成长：`初始值 × (1 + 强化等级/10)`
   - 法杖与盔甲只接受本模组的 17 种质变石；第三方法杖（`StaffItem` / `CastingItem` / 标签）也能放进强化台
5. **描边与拖尾**：质变武器显示学派颜色描边，质变弓射出的箭带同色粒子拖尾（由 LHWS 1.1.0+ 的 `GemVisualRegistry` 提供）。

## 17 个学派与触发物

质变需要「学派标志物 + 重锤」，锤子档位决定能打哪些学派：

| 档位 | 学派（标志物） |
|---|---|
| **铁重锤** | 神圣（神圣珍珠）· 自然（毒马铃薯）· 唤魔（绿宝石）· 疾风（羽毛）· 械术（红石）· 辉石（辉石标签）· 饕魔（食灵百味瓶）· 律灵（音符盒） |
| **下界合金重锤** | 炽焰（烈焰棒）· 冰霜（冰封骨头）· 雷霆（雷电瓶）· 岩土（泥峭棒）· 源流（珍珠）· 末影（末影珍珠） |
| **远古重锤** | 邪术（回响碎片）· 深渊（晶化珊瑚）· 猩红（猩红精华瓶） |

原版 LHWS 的 10 种质变石（火焰 / 冰霜 / 毒 / 血 / 锋利 / 沉重 / 神圣 / 灵魂 / 闪电 / 暗影）与砥石仍按原版分级工作；两者共用同一个 `lh_gem.type` 槽位，**一个武器只能有一种质变**。

## 需求

| 类型 | 模组 |
|---|---|
| 必需 | **Lhmr（lhmiracleroad）3.0+**、**LH Weapon Strengthen（lhweaponstrengthen）1.1.0+**、**Iron's Spellbooks 3.16+**、**Spell Reaction 1.0.9+**、Forge 47.x / MC 1.20.1 |
| 可选 | 各学派提供者：Traveloptics、L_Ender's Cataclysm（cataclysm_spellbooks）、Wind Spellbooks、GTBC Geomancy Plus、Farmer's Spell、ISS Elden Ring、Wizard Terra Curios、Alshanex's Familiars（tunes_n_tomes）… |

缺少某个学派提供者时，对应学派自动隐藏，不会报错。

## 安装

1. 把 `lhmr_transmute-x.y.z.jar` 放进 `mods/`
2. v4.0.0 起需要 `Lhmr 3.0+` 与 `LH Weapon Strengthen 1.1.0+`（本模组 v3.x 才使用 Lhmr 2.x 时代的接口）
3. 可选：本仓库 Release 里附带的资源包（中文属性名/学派名）

## 配置

`config/lhmr_transmute-common.toml`（Configured 可直接编辑）：

| 键 | 默认 | 作用 |
|---|---|---|
| `gems.use_gem_tiers` | `false` | 质变石是否用本模组的三档分配；关 = LHWS 原版分级 |
| `reactions.enable_gluttony_glintstone` | `true` | 饕魔 / 辉石反应是否生效 |
| `reactions.simplified_gluttony_glintstone` | `false` | 这两派系用 13 条细则还是 2 条通用反应 |
| `reactions.short_reaction_text` | `false` | 反应提示用本模组短文本（`反应名：效果`）；关 = Spell Reaction 原本文本 |

## 构建

本项目不走 Gradle（作者环境无法访问 Maven），直接 `javac` 对着实例里的 SRG 命名 jar 编译：

```powershell
# 可用环境变量覆盖路径
$env:MC_HOME     = "C:\Users\you\AppData\Roaming\.minecraft"
$env:MC_INSTANCE = "$env:MC_HOME\versions\1.20.1"
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1
```

产物在 `dist\lhmr_transmute-*.jar`。前置：JDK 17、Python 3（用于 `pack_jar.py` 打包），以及 `mods/` 里已装好上表的必需模组（`build.ps1` 会用通配符自动找它们的 jar）。

其它参数：`-OutDir` 换输出目录、`-OutName` 换文件名、`-JavaHome` / `-Python` 指定工具链。注意微软商店那个 `python.exe` 占位符不能用（退出码 9009），脚本会自动跳过并去找真正的 Python。

## 许可与致谢

- 本模组以 **GPL-3.0** 发布，全文见 `LICENSE`；第三方组件与致谢见 `THIRD_PARTY_NOTICES.md`。
- 特别感谢：
  - **Lhmr（lhmiracleroad）与 LH Weapon Strengthen（lhweaponstrengthen）** 作者 —— 强化台、质变与属性体系
  - **Spell Reaction** 作者 —— 法术附着与反应框架（本模组对其提示文本做了一处注入，**已获作者授权**）
  - **shuimo0413** —— ISS Elden Ring 与其粒子素材库

## 参与

Issue / PR 都欢迎。报告问题时请附 `logs/latest.log` 与模组列表。
