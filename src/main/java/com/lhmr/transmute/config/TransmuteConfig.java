package com.lhmr.transmute.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 本模组的可配置项（Forge COMMON config，Configured 可直接识别并编辑）。
 *
 * <p>生成的文件是 {@code config/lhmr_transmute-common.toml}。</p>
 */
public final class TransmuteConfig {

    public static final ForgeConfigSpec SPEC;

    /** 质变石等级：false = lhmr 原版规则；true = 本模组的三档分配。 */
    public static final ForgeConfigSpec.BooleanValue GEM_TIERS;

    /** 是否启用饕魔 / 辉石反应（默认开）。关 = 这两条派系完全不反应。 */
    public static final ForgeConfigSpec.BooleanValue ENABLE_GG;

    /** 是否启用「简化」的饕魔 / 辉石反应（默认关）。关 = 31 对细则；开 = 只保留 2 条通用反应。 */
    public static final ForgeConfigSpec.BooleanValue SIMPLIFIED_GG;

    /** 反应提示是否用本模组的短文本（默认关）。关 = Spell Reaction 原本的长句；开 = 「反应名：效果」。 */
    public static final ForgeConfigSpec.BooleanValue SHORT_TEXT;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment(
                "质变石等级 / Gem tier requirement",
                "false（默认）: 按 lhmr 原版规则 —— 原版质变石保持原生等级（火焰/冰霜/毒/血/锋利/沉重/砥石 需下界合金重锤，",
                "              闪电/暗影/神圣/灵魂 需远古重锤）；本模组新增的所有质变石一律视为「高级质变石」，需要远古重锤。",
                "              强化石不限制重锤等级。",
                "true         : 启用本模组的三档分配 —— 1 档（铁重锤）/ 2 档（下界合金重锤）/ 3 档（远古重锤），",
                "              强化石也按 1-3 / 4-6 / 7-9 与陨石盘分级。")
                .push("gems");
        GEM_TIERS = b.define("use_gem_tiers", false);
        b.pop();

        b.comment(
                "饕魔 / 辉石反应 / Gluttony & Glintstone reactions",
                "true（默认） : 本模组为饕魔、辉石补充的反应正常生效。",
                "false        : 这两个派系完全不触发反应（等同于未安装扩展）。")
                .push("reactions");
        ENABLE_GG = b.define("enable_gluttony_glintstone", true);

        b.comment(
                "简化的饕魔 / 辉石反应 / Simplified reactions",
                "false（默认）: 按细则表生效 —— 饕魔与其它 16 个派系、辉石与其它 16 个派系各按分组走 13 条规则（共 33 对）。",
                "true         : 只保留 2 条通用反应（饕餮：攻击提升/目标攻击下降 + 回饱食；星辉：目标法抗下降/自身法强提升）。")
                ;
        SIMPLIFIED_GG = b.define("simplified_gluttony_glintstone", false);

        b.comment(
                "反应提示用短文本 / Short reaction text",
                "false（默认）: 使用 Spell Reaction 原本的提示文本（带数值的长句）。",
                "true         : 使用本模组提供的短文本「反应名：效果」，例如「虚空折射：折射伤害给附近的敌对单位」。")
                ;
        SHORT_TEXT = b.define("short_reaction_text", false);
        b.pop();

        SPEC = b.build();
    }

    private TransmuteConfig() {
    }

    /** 读值时的安全包装：配置尚未加载时按默认值处理，不让游戏崩。 */
    public static boolean gemTiers() {
        try {
            return GEM_TIERS.get();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean ggEnabled() {
        try {
            return ENABLE_GG.get();
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static boolean shortText() {
        try {
            return SHORT_TEXT.get();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean ggSimplified() {
        try {
            return SIMPLIFIED_GG.get();
        } catch (Throwable ignored) {
            return false;
        }
    }
}