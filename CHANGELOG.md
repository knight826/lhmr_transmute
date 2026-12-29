# Changelog

> 每个版本先中文、后英文。 / Each version lists Chinese first, then English.

## 4.0.0 — 2026-12-29

**中文**

- **适配 Lhmr 3.0 拆分，新增必选前置 LH Weapon Strengthen (LHWS) v1.1.0+**：
  - 从 v4.0.0 起，本模组需要 **Lhmr (lhmiracleroad) v3.0+** 与 **LH Weapon Strengthen (lhweaponstrengthen) v1.1.0+** 作为前置。
  - Lhmr 3.0 将武器质变、强化石、重锤与相关属性拆分到 LHWS；本模组的强化台判定、质变读写、砥石清除、描边/拖尾与 17 学派支持已全部迁移到 `lhweaponstrengthen` 命名空间与类。
  - 物品 ID、标签与语言键同步迁移到 `lhweaponstrengthen`；`mods.toml` 依赖更新为 Lhmr `[3.0,)` 与 LHWS `[1.0.0,2)`。
  - 旧数据包/资源包/存档若仍引用 Lhmr 2.x 时代的旧物品 ID，需要同步迁移；本模组的配置项与数值玩法不变。
- **兼容性与验证**：
  - 对照 Lhmr 3.0 与 LHWS 1.1.0/1.2.0 源码完成 API 与 Mixin 目标核对，并通过完整安装测试清单（强化台、质变读写、砥石清除、描边/拖尾、数值与法术反应）。
  - 产物：`lhmr_transmute-4.0.0.jar`（112 entries，24 个 Java 源文件）。

**English**

- **Lhmr 3.0 split support with new mandatory prerequisite LH Weapon Strengthen (LHWS) v1.1.0+**:
  - Starting with v4.0.0, this mod requires **Lhmr (lhmiracleroad) v3.0+** and **LH Weapon Strengthen (lhweaponstrengthen) v1.1.0+**.
  - Lhmr 3.0 moved weapon transmutation, strengthen stones, hammers and related attributes to LHWS. Podium eligibility checks, transmutation read/write, whetstone removal, outlines/trails and all 17 schools have been migrated to the `lhweaponstrengthen` namespace and classes.
  - Item IDs, tags and language keys were migrated to `lhweaponstrengthen`; `mods.toml` dependencies are now Lhmr `[3.0,)` and LHWS `[1.0.0,2)`.
  - External datapacks, resource packs and saves that still reference Lhmr 2.x-era item IDs must be migrated; this mod's config keys and gameplay values are unchanged.
- **Compatibility and verification**:
  - API and Mixin targets were checked against Lhmr 3.0 and LHWS 1.1.0/1.2.0 sources, and the full in-game verification checklist passed (podium, transmutation read/write, whetstone removal, outlines/trails, values and spell reactions).
  - Artifact: `lhmr_transmute-4.0.0.jar` (112 entries, 24 Java source files).

## 3.2.7 — 2026-12-22

**中文**

- **适配 Lhmr 2.8**：
  - 强化台质变判定从 `itemIsWeaponsAll` 迁移到 `canInfuseWeapon` 后，继续支持法杖与盔甲使用本模组 17 种质变石和砥石；法杖、盔甲放置 Lhmr 原版质变石仍会被拦截。
  - 适配 2.8 对法杖的专门排除（`AttributeGem.attributeStrengthen` 与 `GemTool.getInfusion`），恢复法杖质变的写入与读取，砥石清除、学派描边与弹射物拖尾继续生效。
  - 质变石分级模式（`gems.use_gem_tiers=true`）补充 2.8 新增强化石档位：`meteoric_iron_gravel` 为 2 档，`meteoric_iron_gem` 与 `meteorite_core` 为 3 档。
  - Lhmr 2.8 强化上限提升至 +25；本模组法杖与盔甲加成仍按 `初始值 × (1 + 强化等级/10)` 成长（+25 时为 3.5 倍）。
- **兼容性与验证**：在 Lhmr 2.8 / Iron's Spells 3.16.5 / Spell Reaction 1.1.2 下通过 7 项游戏内测试清单；依赖区间仍为 Lhmr `[2.0,)`，无数据格式、配置项或存档迁移。

**English**

- **Lhmr 2.8 support**:
  - The podium transmutation check moved from `itemIsWeaponsAll` to `canInfuseWeapon`; staves and armor still accept this mod's 17 transmutation gems and the whetstone, while native Lhmr gems remain blocked on them.
  - Adapted to Lhmr 2.8's staff-specific exclusions (`AttributeGem.attributeStrengthen` and `GemTool.getInfusion`), restoring staff transmutation writing/reading, whetstone removal, school outlines and projectile trails.
  - Gem tier mode (`gems.use_gem_tiers=true`) now maps 2.8's new strengthen materials: `meteoric_iron_gravel` to tier 2, and `meteoric_iron_gem` / `meteorite_core` to tier 3.
  - Lhmr 2.8 raises the strengthen cap to +25; staff/armor bonuses still scale as `base × (1 + level/10)` (3.5× base at +25).
- **Compatibility and testing**: Passed the 7-item in-game checklist on Lhmr 2.8 / Iron's Spells 3.16.5 / Spell Reaction 1.1.2; dependency range remains Lhmr `[2.0,)`, with no data format, config key or save migration.

## 3.2.6-fix1 — 2026-12-16

**中文**

- **修复：手持质变物品施法会误触发法术反应。** 此前部分法术伤害（场地、云、弹射物、召唤物及附属 mod 法术）未被识别为法术，或施法伤害落入了近战/远程武器命中分支，导致本模组按手持物品的质变学派附着并触发「释放法术学派 + 手持质变学派」反应。
- 法术伤害识别扩展为 `SpellDamageSource`、Spell Reaction 学派标签、`_magic` / `:magic` 伤害类型与常见法术模组命名空间，统一只按法术本身学派处理；手持分支收紧为真正的武器命中（近战 `player_attack` / 玩家投掷三叉戟，远程玩家射出的箭矢、三叉戟、烟花类投射物），法杖与盔甲不再被当作武器命中。
- 普通近战 / 弓弩质变命中、附加学派伤害、附着与反应保持不变；对 `minecraft:magic` 的识别只用于本模组内部判定，不修改伤害类型或事件，TerraCurio / Lhmr 等模组的魔法伤害加成照常生效。
- 适配 Spell Reaction 1.1.2（新增 `spell_element_map` 配置；本模组依赖的 API 未变，依赖区间仍为 `[1.0,)`）。构建脚本自动选取最新的 `spell_reaction-*.jar` / `lhmiracleroad-forge-*.jar`。
- 无数据格式、配置项或存档迁移。

**English**

- **Fix: casting a spell while holding a transmuted item triggered false Spell Reactions.** Some spell damage (fields, clouds, projectiles, summons and addon spells) was not recognized as spell damage, or fell into the melee/ranged weapon-hit branch, causing this mod to attach and trigger reactions using the held item's transmutation school.
- Spell damage detection now covers `SpellDamageSource`, Spell Reaction school tags, `_magic` / `:magic` damage types and known spell-mod namespaces, and is handled only by the cast spell's school. The held-item branch is limited to actual weapon hits (melee `player_attack` / player-thrown tridents; player-fired arrow, trident and firework projectiles); staves and armor are no longer treated as weapon hits.
- Normal melee/bow transmute hits, bonus school damage, attachments and reactions are unchanged. Recognizing `minecraft:magic` is internal routing only and does not modify the damage type or event; magic damage bonuses from TerraCurio, Lhmr and other mods keep working.
- Verified with Spell Reaction 1.1.2 (new `spell_element_map` config; the APIs this mod relies on are unchanged, dependency range stays `[1.0,)`). Build scripts select the latest `spell_reaction-*.jar` / `lhmiracleroad-forge-*.jar` automatically.
- No data format, config key or save migration.

## 3.2.6 — 2026-12-04

**中文**

- **新增弓弩 / 法杖 / 盔甲三类质变**（此前只有近战武器）。数值按 `初始值 × (1 + 强化等级/10)` 随强化等级成长，+10 时为初始值两倍：
  - 弓 / 弩 / 三叉戟：远程攻击力 −10%，命中附加 **5 → 10** 点该学派法术伤害；
  - 法杖：物理攻击压到 1（最低 0.5），**+5% → +10%** 该学派法术强度；
  - 盔甲：**+5% → +10%** 该学派法术强度、**+5% → +10%** 通用法术抗性（饕魔没有自己的抗性属性，全学派统一用 `spell_resist`）。
- **质变石来源限制**：法杖与盔甲只接受本模组的 17 种质变石与砥石；放别家质变石时提示「此物品不适用这项质变」并拒绝产出。
- **法杖识别扩展**：强化台原先只认 Lhmr 配置表里的法杖。现在同时识别 `#lhmiracleroad:magic_staff`、`#irons_spellbooks:staff`、`StaffItem` 子类与 `CastingItem` 子类，第三方法杖（如 farmers_spell 的鸢味长叉、樱木长勺）也能放进强化台并质变。
- **新增武器描边与弹射物拖尾**：17 个学派的质变武器显示对应颜色描边，质变弓射出的箭拖同色粒子带（弩、三叉戟同理）。通过 Lhmr 2.4 的 `GemVisualRegistry` 注册，键沿用 `lh_gem.type`，旧存档已质变的物品无需重做。雷霆取 ISS 电系粒子的青蓝（#38B7FD），律灵 / 星辉用自带贴图粒子。
- **修复**：四件质变盔甲的抗性与法强只有一件生效（修正 UUID 相同互相覆盖）；盔甲 tooltip 同时显示四条「穿在头/身/腿/脚上时」，现在只显示实际部位。
- **兼容**：编译基线升到 Lhmr 2.4；描边/拖尾在旧版 Lhmr 上自动跳过，其余功能不受影响。`lhmiracleroad` 依赖区间仍为 `[2.0,)`。

**English**

- **Bows, staves and armor can now be transmuted** (previously melee only). Values scale as `base × (1 + level/10)`, doubling at +10:
  - Bow / crossbow / trident: ranged attack −10%, hits deal **5 → 10** extra spell damage of the school;
  - Staff: physical attack clamped to 1 (min 0.5), **+5% → +10%** spell power of the school;
  - Armor: **+5% → +10%** spell power of the school and **+5% → +10%** generic spell resistance (Gluttony has no resistance attribute of its own, so every school uses `spell_resist`).
- **Gem source restriction**: staves and armor only accept this mod's 17 gems plus the whetstone; other mods' gems show "Not applicable to this transmutation" and produce no result.
- **Wider staff detection**: the podium now recognizes `#lhmiracleroad:magic_staff`, `#irons_spellbooks:staff`, `StaffItem` subclasses and `CastingItem` subclasses, so third-party staves (e.g. farmers_spell's Iris Fork and Cherry Spoon) are placeable and transmutable.
- **New item outlines and projectile trails**: transmuted weapons of all 17 schools show a colored outline and transmuted bows leave matching particle trails. Registered through Lhmr 2.4's `GemVisualRegistry` under the existing `lh_gem.type`, so items transmuted before the update light up without redoing them. Lightning uses the cyan-blue sampled from Iron's Spellbooks' electric particles (#38B7FD); Sound and Glintstone use their own sprite particles.
- **Fixes**: only one of four transmuted armor pieces had its resistance/spell power applied (identical modifier UUIDs overwrote each other); transmuted armor no longer lists all four "When on head/chest/legs/feet" tooltip lines.
- **Compatibility**: build baseline moved to Lhmr 2.4; outlines/trails are skipped automatically on older Lhmr. The `lhmiracleroad` range stays `[2.0,)`.
## 3.2.5 — 2026-11-26

**中文**

- **适配 Spell Reaction 1.1.1 的手册重构**：官方把帕秋莉条目统一收到 `en_us` 目录、正文改用语言键本地化。我们原先放在 `zh_cn/` 的三个页面（饕魔 / 辉石 / 配置说明）随之迁到 `en_us/` —— 否则中文客户端会因为 zh_cn 目录只有我们三个文件、缺分类与其它条目，判定「有中文版」而丢掉整本手册。
- **手册页面重写为中英双语**：条目名与正文改成语言键（`patchouli.spell_reaction.entry.special.<学派>.pN.title/.text`），中文写在 `assets/lhmr_transmute/lang/zh_cn.json`，英文写在 `en_us.json`；同一份文件两种语言各自取词。饕魔 4 页、辉石 4 页、配置 2 页。
- **修复手册显示 `[ERROR]` 与文字挤在一起**：样式宏开闭错配（`$(o)` 配 `$(/l)`）、以及 `$(li)` 没包在 `$(list)` 里导致整页报错；现在统一用 `$(l)…$()` 成对闭合，列表改成 `· ` 前缀 + `$(br2)` 分段。
- **修复「短文本」开关在 1.1.1 下失效**：原实现是在 `SRUtil.matchReaction` 的 HEAD 处取消原方法，而 1.1.1 把「判定」和「播报」写在同一方法里，注入一旦不落地就静默失效。改为注入 `RETURN`：先看返回值是否为 true，再按配置补播一条短文本（动作栏后写覆盖先写，只依赖方法存在）。
- **短文本补上「方向差异」**：1.1.1 有 9 对配对的**效果随方向不同**（冰×雷、圣×雷、血×雷、冰×血、圣×血、冰×唤魔、火×邪术、血×自然、末影×自然）。短句表现在按「已附着 → 命中」分别给词条，同一反应名在两个方向播报不同内容；另补新反应名「怒放」。
- **去掉笼统兜底**：短文本不再输出「效果已触发」这类句子。查不到词条时**不播**（沿用 Spell Reaction 原文），并只打一次警告日志方便补齐。
- **饕魔 / 辉石自建反应也分长短**：13 条规则各配长句（带数值）与短句（只讲机制），跟随同一开关。
- **配置界面补全悬浮说明**：四个配置项各自带说明（此前「质变石分级」「饕魔辉石反应」的说明被挂到了分类标题上）。
- 兼容性复查：Lhmr 2.2 / Spell Reaction 1.1.1 / ISS Elden Ring 1.2.2 下，`GemTool.getGemType`、`AttributeGem` 两个方法、`WeaponPodiumMenu` 的错误与槽位逻辑、四个物品标签、8 个能力槽、SR 的 `matchReaction` 等 API 全部未变，**无需改配置、无需迁移数据**。

**English**

- **Adapted to Spell Reaction 1.1.1's Patchouli restructuring**: upstream now ships guide entries only under `en_us` and localizes them with language keys. Our three pages (Gluttony / Glintstone / config) moved from `zh_cn/` to `en_us/` — otherwise Chinese clients would see an incomplete zh_cn tree and drop the entire guide book.
- **Guide pages rewritten as bilingual**: entry names and bodies are now language keys (`patchouli.spell_reaction.entry.special.<school>.pN.title/.text`), with Chinese in `assets/lhmr_transmute/lang/zh_cn.json` and English in `en_us.json`. Gluttony 4 pages, Glintstone 4 pages, config 2 pages.
- **Fixed `[ERROR]` and cramped text in the guide**: mismatched style macros (`$(o)` closed by `$(/l)`) and `$(li)` used outside `$(list)` broke whole pages. Now every style macro is paired as `$(l)…$()`, and lists use a `· ` prefix with `$(br2)` spacing.
- **Fixed the "short text" toggle not working on 1.1.1**: the old build cancelled `SRUtil.matchReaction` at HEAD, but 1.1.1 merged detection and announcement into the same method, so a failed injection meant silent no-op. Now the injection sits at `RETURN`: check whether the original returned true, then emit one short line per the config (action bar is last-write-wins, so this single line is what the player sees).
- **Short text now covers the 9 direction-dependent pairs**: ice×lightning, holy×lightning, blood×lightning, ice×blood, holy×blood, ice×evocation, fire×eldritch, blood×nature, ender×nature. Clauses are keyed by `attached → incoming`, so the same reaction name announces different content per direction. Added the new reaction name "怒放 / Wildbloom".
- **Removed the vague fallback**: short text no longer prints anything like "effect triggered". When no clause exists it stays silent (Spell Reaction's original line remains) and logs a one-time warning.
- **Gluttony / Glintstone custom reactions now have long and short variants**: all 13 rules have a numeric long form and a mechanism-only short form, both driven by the same toggle.
- **Config screen: all four options now carry their own tooltip** (previously the "gem tiers" and "gluttony/glintstone" descriptions were attached to the category headers).
- Compatibility audit: on Lhmr 2.2 / Spell Reaction 1.1.1 / ISS Elden Ring 1.2.2, `GemTool.getGemType`, both `AttributeGem` methods, `WeaponPodiumMenu`'s error and slot logic, all four item tags, the 8 ability slots and SR's `matchReaction` are unchanged — no config migration needed.

## 3.2.4

**中文**

- 收紧 Lhmr 的依赖版本区间：`[1.9,)` → **`[2.0,)`**
  - 本模组已按 Lhmr 2.0 的职业/属性结构适配（配置目录 + 8 能力模型），在 1.9.x 上运行会出现「加点不生效、面板缺行」这类静默故障
  - 现在版本不符会在启动时直接报依赖不满足，而不是进游戏才发现
- 其余无改动（与 3.2.3 相比仅 `mods.toml` 与 `MANIFEST.MF` 变化）

**English**

- Tightened the Lhmr dependency range: `[1.9,)` → **`[2.0,)`**
  - The mod is adapted to Lhmr 2.0's config-based occupation/attribute layout; on 1.9.x it fails silently (points not applied, missing panel rows)
  - A version mismatch is now reported at startup instead of being discovered in-game
- Nothing else changed (only `mods.toml` and `MANIFEST.MF` differ from 3.2.3)

## 3.2.3

**中文**

- **修复：质变石无法放入强化台。** 3.1.0 为适配 Lhmr 2.0 清理失效数据时，误删了 `data/lhmiracleroad/tags/items/` 下的两个物品标签：
  - `gem.json`：把 17 个学派标志物并入 `#lhmiracleroad:gem`；缺失后宝石槽判定不通过，标志物放不进去
  - `advanced_gem.json`：3 档流派需远古重锤的规则；缺失后该限制失效
- 两个文件已恢复，保持 `replace: false`（只追加、不覆盖 Lhmr 原版内容）
- 3 档学派（猩红 / 邪术 / 深渊）的远古重锤需求恢复

**English**

- **Fixed: transmutation gems could not be placed into the Weapon Podium.** While cleaning up files made obsolete by Lhmr 2.0 in 3.1.0, two item tags under `data/lhmiracleroad/tags/items/` were deleted by mistake:
  - `gem.json`: merged the 17 school focus items into `#lhmiracleroad:gem`; without it the gem-slot check fails and focus items are rejected
  - `advanced_gem.json`: the rule requiring an Ancient Hammer for tier-3 schools; without it the restriction stopped working
- Both files restored with `replace: false` (append-only, Lhmr's own gems untouched)
- Tier-3 schools (Blood / Eldritch / Abyssal) require an Ancient Hammer again

## 3.2.2

**中文**

- 新增配置 `reactions.short_reaction_text`（默认 `false`）：关闭时使用 Spell Reaction 原本的提示文本，开启后使用本模组的「反应名：效果」短文本
- Patchouli 手册新增「配置与提示文本」页（`zh_cn` / `en_us`）：四个配置项一览 + 两种提示风格差异
- `THIRD_PARTY_NOTICES.md` 与手册补上 Spell Reaction 的授权声明（仅替换动作栏文本，判定/效果/NBT/冷却/网络包均未改动）

**English**

- New config `reactions.short_reaction_text` (default `false`): off = Spell Reaction's original message, on = this mod's short `Name: effect` text
- New Patchouli entry "Config & message text" (`zh_cn` / `en_us`): overview of the four options and the two message styles
- Spell Reaction permission notice added to `THIRD_PARTY_NOTICES.md` and the guidebook (only the action-bar message is replaced; checks, effects, NBT, cooldowns and packets are untouched)

## 3.2.1

**中文**

- `reactions.short_reaction_text` 的开关逻辑落地（关闭时 Mixin 完全不介入）
- 授权信息写入 `THIRD_PARTY_NOTICES.md`，README 与推送指南同步
- 与 3.2.0 相比仅 4 个文件变化（`MANIFEST.MF`、`mods.toml`、`TransmuteConfig`、`SpellReactionTextMixin`）

**English**

- Wired up the `reactions.short_reaction_text` switch (the mixin does nothing when it is off)
- Permission details added to `THIRD_PARTY_NOTICES.md`; README and push guide updated
- Only 4 files differ from 3.2.0 (`MANIFEST.MF`, `mods.toml`, `TransmuteConfig`, `SpellReactionTextMixin`)

## 3.2.0

**中文**

- 许可证由 MIT 改为 **GPL-3.0**（因注入了 GPL-3.0 的 Lhmr）
- 新增 `LICENSE`（GPL-3.0 全文）与 `THIRD_PARTY_NOTICES.md`（第三方许可表 + 源码获取说明）
- 作者署名 `knight826, dsh`；致谢 shuimo0413

**English**

- License changed from MIT to **GPL-3.0** (because the mod injects into GPL-3.0 Lhmr)
- Added `LICENSE` (full GPL-3.0 text) and `THIRD_PARTY_NOTICES.md` (third-party license table + source availability)
- Authors `knight826, dsh`; thanks to shuimo0413

## 3.1.6

**中文**

- 修正图标：羊皮纸满幅、去掉示例文字与水印残留

**English**

- Icon fixed: full-bleed parchment, sample text and watermark remnants removed

## 3.0.0

**中文**

- 饕魔 / 辉石 自建反应改为 13 条规则（G1–G6 / S1–S6 / X1），新增两档配置：
  - `reactions.enable_gluttony_glintstone`（默认 `true`）
  - `reactions.simplified_gluttony_glintstone`（默认 `false`，开启则退化为 2 条通用反应）
- 移除早期的「泛用派系放宽」实现（`SpellReactionCompat` / `SpellReactionExtendMixin`），反应判定交回 Spell Reaction

**English**

- Gluttony / Glintstone reactions reworked into 13 rules (G1–G6 / S1–S6 / X1), with two new options:
  - `reactions.enable_gluttony_glintstone` (default `true`)
  - `reactions.simplified_gluttony_glintstone` (default `false`; when on, collapses to 2 generic reactions)
- Removed the earlier "generic school widening" (`SpellReactionCompat` / `SpellReactionExtendMixin`); reaction checks are owned by Spell Reaction again

## 早期版本 / Earlier versions

**中文**：2.9.0 把 41 张宝箱表 + 7 张注入表并入模组本体；2.6–2.8 完成三档重锤、学派命名（饕魔 / 辉石）、提示短文本；2.5.x 自建粒子改用 `registerSprite` + `pickSprite`；2.0–2.4 铺开到 17 个学派；1.x 为炽焰单学派原型。

**English**: 2.9.0 moved the 41 chest tables + 7 inject tables into the mod itself; 2.6–2.8 brought the three hammer tiers, school naming (Gluttony / Glintstone) and short reaction text; 2.5.x rebuilt custom particles on `registerSprite` + `pickSprite`; 2.0–2.4 expanded to 17 schools; 1.x was the single-school (Fire) prototype.
