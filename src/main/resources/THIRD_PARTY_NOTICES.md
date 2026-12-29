# 第三方组件与素材说明 / Third-Party Notices

本模组自身代码以 **GPL-3.0** 许可发布（全文见 `LICENSE`），源码随仓库提供，但**运行期**依赖并与下列模组交互。
以下列出各组件与本模组的关系，便于使用者与其他作者核对。

## 运行期依赖（不随本模组分发）

| 模组 | 作者 | 许可 | 本模组如何使用 |
|---|---|---|---|
| Lhmr（lh_miracle_road） | lhkongyu | **GPL-3.0** | 职业、属性与通用物品体系（`lhmiracleroad` 命名空间） |
| LH Weapon Strengthen（lhweaponstrengthen） | lhkongyu | **GPL-3.0** | 质变 NBT 读写、强化台判定（Mixin 注入 `WeaponPodiumMenu` / `GemTool`）、强化石、重锤与属性命名空间 |
| Spell Reaction | Inolia Zaicek | All Rights Reserved（反应提示注入**已获作者授权**） | 派系附着/反应、反应提示（Mixin 注入 `SRUtil.matchReaction`）、Patchouli 手册追加条目 |
| Iron's Spells & Spellbooks | Iron | All Rights Reserved | `SpellDamageSource` / `DamageSources` / 法术强度属性 |
| 各附属学派模组 | 各自作者 | 见各自 `mods.toml` | 法术强度属性、伤害类型 |

## 随本模组分发的第三方素材

| 素材 | 来源 | 许可 |
|---|---|---|
| `assets/lhmr_transmute/textures/particle/music_*.png`（8 张） | Iron-Elden-Ring-Particle-library，作者 shuimo0413 | MIT |
| `assets/lhmr_transmute/textures/particle/nebula_*.png`（4 张） | 同上 | MIT |

MIT 许可要求保留版权与许可声明，故上述素材的原始授权归属 shuimo0413；
如该仓库另附 `LICENSE` 文件，以其原文为准。

## 特别授权 / Explicit permission

本模组对 Spell Reaction 的 `com.inolia_zaicek.spell_reaction.util.SRUtil#matchReaction` 做了一处 Mixin 注入，
**仅替换播报到动作栏的提示文本**（判定条件、反应效果、NBT、冷却、网络包均不改动）。
该注入已获 Spell Reaction 作者 **Inolia Zaicek** 授权（2026-11-22 确认）。授权记录（截图/全文）随发布材料归档，
不上传到公开仓库以保护对方隐私；如需核对可联系作者本人或本模组维护者。

The Mixin into `SRUtil#matchReaction` only replaces the action-bar text; it was **explicitly permitted by the
author of Spell Reaction**. Evidence is archived privately with the release materials.

## 本模组不包含

- 任何依赖模组的 jar、class 或数据文件（全部在运行期由玩家自行安装）
- 任何依赖模组的贴图/音效（`assets/spell_reaction/...` 下的 4 个文件是本模组**自行撰写**的手册条目，仅放在对方的命名空间下以便被其手册读取）

## 如需联系

GitHub：knight826

## 源码获取（GPL-3.0 第 6 条要求）

本模组以 GPL-3.0 分发，对应源码与构建脚本在同一仓库提供：
`https://github.com/knight826/lhmr_transmute`（发布时确认该地址；构建方式见仓库 README）。
