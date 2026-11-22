package com.lhmr.transmute;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 一个「流派质变」的静态定义（v2.3.0：16 个流派，含 2 个占位）。
 *
 * <p>识别与结算都不写死学派 id：每个流派只认「伤害类型 id」，运行时再去
 * {@code SpellRegistry} 里找一个伤害类型相同的已注册法术，借它生成
 * {@code SpellDamageSource}。这样本体学派与附属学派走同一套代码。</p>
 *
 * <p>命中粒子见 {@link TransmuteFx}（按 id 分支，便于每个流派单独调参）。</p>
 *
 * @param id         内部短名，同时拼出质变类型 {@code spell_<id>}
 * @param gemItem    触发物（卷轴撰写台上该流派的标志物）；以 {@code #} 开头表示物品标签
 * @param damageType 该流派的伤害类型 id，用于反查学派与生成伤害来源
 * @param tier       需要的重锤档位：1 = 铁重锤、2 = 下界合金重锤、3 = 远古重锤
 */
public record TransmuteSchool(String id, String gemItem, String damageType, int tier) {

    /** 全部流派，按 id 保持插入顺序（lang / 自检的输出顺序就是它）。 */
    public static final Map<String, TransmuteSchool> ALL = new LinkedHashMap<>();

    private static void add(String id, String gemItem, String damageType, int tier) {
        ALL.put(id, new TransmuteSchool(id, gemItem, damageType, tier));
    }

    static {
        // 2 档（下界合金重锤）：炽焰、冰霜、雷霆、源流、岩土、末影
        add("fire", "minecraft:blaze_rod", "irons_spellbooks:fire_magic", 2);
        add("ice", "irons_spellbooks:frozen_bone", "irons_spellbooks:ice_magic", 2);
        add("lightning", "irons_spellbooks:lightning_bottle", "irons_spellbooks:lightning_magic", 2);
        add("blood", "irons_spellbooks:blood_vial", "irons_spellbooks:blood_magic", 3);
        add("aqua", "alexscaves:pearl", "traveloptics:aqua_magic", 2);
        add("geo", "mowziesmobs:bluff_rod", "gtbcs_geomancy_plus:geo_magic", 2);

        // 1 档（铁重锤）：神圣、自然、唤魔、疾风、械术
        add("holy", "irons_spellbooks:divine_pearl", "irons_spellbooks:holy_magic", 1);
        add("nature", "minecraft:poisonous_potato", "irons_spellbooks:nature_magic", 1);
        add("evocation", "minecraft:emerald", "irons_spellbooks:evocation_magic", 1);
        add("wind", "minecraft:feather", "wind_spellbooks:wind_magic", 1);
        add("ender", "minecraft:ender_pearl", "irons_spellbooks:ender_magic", 2);

        // 3 档（远古重锤）：邪术、深渊、猩红
        add("technomancy", "minecraft:redstone", "cataclysm_spellbooks:technomancy_magic", 1);
        add("eldritch", "minecraft:echo_shard", "irons_spellbooks:eldritch_magic", 3);
        add("abyssal", "cataclysm:crystallized_coral", "cataclysm_spellbooks:abyssal_magic", 3);

        // C 批（占位）：提供者 mod（apprenticecodex / familiarslib）未安装时伤害类型不存在，
        // 装备后不会挂任何修正；装上后自动生效，不需要再改代码。
        add("sound", "#tunes_n_tomes:melody_focus", "tunes_n_tomes:melody_magic", 1);

        // D 批：带自建泛用反应的两种流派
        add("gluttony", "farmers_spell:foodgeist_seasoning", "farmers_spell:gluttony_magic", 1);
        add("glintstone", "#iss_elden_ring:glintstone_focus", "iss_elden_ring:glintstone_magic", 1);
    }

    /** 归入某一档的流派 id（供数据包与自检使用）。 */
    public static java.util.List<TransmuteSchool> ofTier(int tier) {
        return ALL.values().stream().filter(s -> s.tier() == tier).toList();
    }

    /** 写进物品 NBT {@code lh_gem.type} 的字符串，与 lhmr 原生质变共用同一个槽。 */
    public String type() {
        return "spell_" + id;
    }

    /** 属性注册名，例如 {@code spell_fire_attribute_damage}。 */
    public String attributeId() {
        return "spell_" + id + "_attribute_damage";
    }

    /** 属性翻译键，例如 {@code attribute.lhmr_transmute.spell_fire_attribute_damage}。 */
    public String attributeLangKey() {
        return "attribute." + LhmrTransmute.MODID + "." + attributeId();
    }

    /** 触发物是否是一个物品标签（{@code #namespace:path}）。 */
    public boolean gemIsTag() {
        return gemItem.startsWith("#");
    }

    public static TransmuteSchool byId(String id) {
        return id == null ? null : ALL.get(id);
    }

    /** 由质变类型字符串反查流派（{@code spell_fire} → fire）。 */
    public static TransmuteSchool byType(String type) {
        if (type == null || !type.startsWith("spell_")) {
            return null;
        }
        return byId(type.substring("spell_".length()));
    }
}
