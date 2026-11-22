# Changelog

## 3.2.3

- **修复：质变石放不进强化台**。3.1.0 清理 lhmr 2.0 失效文件时，误删了 `data/lhmiracleroad/tags/items/` 下的两个标签文件：
  - `gem.json`（把 17 个学派标志物并入 `#lhmiracleroad:gem`）—— 缺失后宝石槽的 `#gem` 判定不通过，标志物根本无法放入
  - `advanced_gem.json`（3 档流派 → 需远古重锤）—— 缺失后 3 档学派的锤子需求失效
  两个文件已恢复，并保持 `replace: false`（只追加、不覆盖 lhmr 原版内容）

## 3.2.2

- 新增配置 `reactions.short_reaction_text`（默认 `false`）：关闭时使用 Spell Reaction 原本的提示文本，开启后使用本模组的「反应名：效果」短文本
- Patchouli 手册新增「配置与提示文本」页（`zh_cn` / `en_us`）：四个配置项一览 + 两种提示风格的差异
- `THIRD_PARTY_NOTICES.md` 与手册补上 Spell Reaction 的授权声明（仅替换动作栏文本，判定/效果/NBT/冷却/网络包均未改动）

## 3.2.1

- 配置项 `reactions.short_reaction_text` 的开关逻辑落地（Mixin 在关闭时完全不介入）
- 授权信息写入 `THIRD_PARTY_NOTICES.md`；README 与推送指南同步
- 与 3.2.0 相比仅 4 个文件变化（`MANIFEST.MF`、`mods.toml`、`TransmuteConfig`、`SpellReactionTextMixin`）

## 3.2.0

- 许可证由 MIT 改为 **GPL-3.0**（因注入了 GPL-3.0 的 Lhmr）
- 新增 `LICENSE`（GPL-3.0 全文）、`THIRD_PARTY_NOTICES.md`（含第三方许可表与源码获取说明）
- 作者署名 `knight826, dsh`；致谢 shuimo0413

## 3.1.6

- 修正图标：羊皮纸满幅、去掉示例文字与水印残留

## 3.0.0

- 饕魔 / 辉石 自建反应改为 13 条规则（G1–G6 / S1–S6 / X1），新增两档配置：
  - `reactions.enable_gluttony_glintstone`（默认 `true`）
  - `reactions.simplified_gluttony_glintstone`（默认 `false`，开启则退化为 2 条通用反应）
- 移除早期的「泛用派系放宽」实现（`SpellReactionCompat` / `SpellReactionExtendMixin`），反应判定交回 Spell Reaction

## 早期版本（简）

- 2.9.0：41 张原版宝箱表 + 7 张注入表的战利品注入并入模组本体
- 2.6.0–2.8.2：三档重锤、学派命名（饕魔 / 辉石）、反应提示短文本与命名修复
- 2.5.x：自建粒子改为 `registerSprite` + `pickSprite`（律灵乐谱、辉石星云）
- 2.0.0–2.4.x：14→17 学派铺开、附属学派粒子、泛用反应试作
- 1.x：炽焰单学派原型（烈焰棒质变、−50% 攻击 / +追加法术伤害）
