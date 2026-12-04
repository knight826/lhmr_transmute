package com.lhmr.transmute.compat;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * 反应提示的「短句版」。
 *
 * <p>spell_reaction 自己的提示是 {@code 名字 + 一长串带数值的句子}，例如
 * 「融化 本次伤害+60%」后面还会跟一串参数化文本，动作栏一下就刷满了。
 * 这里改成 {@code 名字：一句话}，数值和细节留给手册。</p>
 *
 * <p>短句按反应的<b>中文名</b>查表（名字由它自己的 lang 解析出来）。
 * 找不到（例如客户端是英文）就返回 false，让原版提示照旧播 —— 宁可长，不要错。</p>
 */
public final class ReactionText {

    /** 元素编号 → 存档路径，下标即 spell_reaction 的 element id（1..16）。 */
    private static final String[] PATHS = {
            "", "fire", "ice", "lightning", "holy", "blood", "ender", "evocation", "eldritch",
            "nature", "sound", "aqua", "geo", "abyssal", "technomancy", "arcane", "wind"};

    /**
     * 六个泛用派系<b>各自</b>的反应名。
     *
     * <p>spell_reaction 的 lang 对「泛用×泛用」只给了一个名字（方向无关），
     * 例如 {@code geo.and.sound} 与 {@code sound.and.geo} 都是「调律」，
     * 但实际生效的是「先附着那一支」的效果（岩土先附着 → 结晶）。
     * 所以这一种组合不能查它的 key，得用我们自己的名字表。</p>
     */
    private static final Map<String, String> GENERIC_NAME = Map.of(
            "geo", "结晶",
            "sound", "调律",
            "abyssal", "侵蚀",
            "technomancy", "解析",
            "arcane", "明晰",
            "wind", "扩散");

    private static final java.util.Set<String> MISSING = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Spell Reaction 1.1.1 起「同一对、方向不同则效果不同」的 9 对短句。键 = 已附着>命中。 */
    private static final Map<String, String> DIRECTIONAL = Map.ofEntries(
            Map.entry("ice>lightning", "9×9 冰霜伤害并附加易碎"),
            Map.entry("lightning>ice", "9×9 冰霜伤害并降低移速"),
            Map.entry("holy>lightning", "5×5 造成 50％ 雷霆伤害"),
            Map.entry("lightning>holy", "5×5 造成 30％ 雷霆伤害"),
            Map.entry("blood>lightning", "15×15 同类型猩红伤害"),
            Map.entry("lightning>blood", "11×11 同类型猩红伤害"),
            Map.entry("ice>blood", "减速并降低生命恢复 40％"),
            Map.entry("blood>ice", "减速并降低生命恢复 60％"),
            Map.entry("holy>blood", "回复 5％ 伤害等量生命"),
            Map.entry("blood>holy", "回复 4％ 伤害等量生命"),
            Map.entry("ice>evocation", "减速并获得 15％ 冷却缩减"),
            Map.entry("evocation>ice", "减速并获得 10％ 冷却缩减"),
            Map.entry("fire>eldritch", "伤害提升，炽焰法强 +10％"),
            Map.entry("eldritch>fire", "伤害提升，炽焰法强 +5％"),
            Map.entry("blood>nature", "范围猩红持续伤害"),
            Map.entry("nature>blood", "2 倍自然伤害并波及周围"),
            Map.entry("ender>nature", "降低护甲并施加虚弱"),
            Map.entry("nature>ender", "额外 150％ 自然伤害并施加腐败"));

    private static final Map<String, String> SHORT = Map.ofEntries(
            Map.entry("融化", "本次伤害提升"),
            Map.entry("光灼", "伤害提升，打亡灵更痛"),
            Map.entry("焚影", "末影伤害提升并削甲"),
            Map.entry("蒸发", "伤害提升、目标法术抗性下降"),
            Map.entry("唤火", "伤害与法力回复提升"),
            Map.entry("邪焰", "伤害与炽焰法术强度提升"),
            Map.entry("超载", "范围炽焰伤害"),
            Map.entry("燃烧", "记录伤害，持续灼烧"),
            Map.entry("蒸血", "伤害提升、目标回血受抑"),
            Map.entry("圣霜", "减速，打亡灵更痛"),
            Map.entry("唤雪", "减速并提升冷却缩减"),
            Map.entry("霜华", "减速并附加枯萎"),
            Map.entry("邪霜", "减速并提升冰霜法术强度"),
            Map.entry("超导", "范围冰霜伤害并减速"),
            Map.entry("冰封", "冰封目标并积累冰冻"),
            Map.entry("抑影", "禁止传送并减速"),
            Map.entry("血凝", "减速并压制目标回血"),
            Map.entry("天罚", "范围雷霆伤害，亡灵追加神圣伤害"),
            Map.entry("隙雷", "范围末影伤害并削甲"),
            Map.entry("唤雷", "范围唤魔伤害并提升吟唱缩减"),
            Map.entry("邪霆", "范围邪术伤害并提升雷霆法术强度"),
            Map.entry("激化", "伤害提升并附加破甲"),
            Map.entry("感电", "范围雷霆伤害（潮湿目标）"),
            Map.entry("血超导", "范围猩红伤害"),
            Map.entry("驭光", "冷却、吟唱、回蓝提升，亡灵更甚"),
            Map.entry("末光", "削甲与韧性，亡灵更甚"),
            Map.entry("圣涤", "亡灵增伤，否则回复生命"),
            Map.entry("光绽放", "范围回复生命"),
            Map.entry("幽光", "回复生命并提升神圣法术强度"),
            Map.entry("圣血", "按本次伤害回复生命"),
            Map.entry("封血", "压制目标回血"),
            Map.entry("驭血", "冷却缩减并回复生命"),
            Map.entry("幽血", "压制回血并提升血腥法术强度"),
            Map.entry("血绽放", "范围猩红持续伤害"),
            Map.entry("穿血", "本次伤害无视部分护甲"),
            Map.entry("驭影", "冷却、吟唱、回蓝提升"),
            Map.entry("腐败", "削甲并附加虚弱"),
            Map.entry("幽影", "削甲并提升末影法术强度"),
            Map.entry("暗流", "目标法术抗性下降"),
            Map.entry("唤灵", "冷却、吟唱、回蓝提升并回复法力"),
            Map.entry("生息", "回复法力并提升法力回复"),
            Map.entry("织邪", "冷却、吟唱、回蓝与唤魔强度提升"),
            Map.entry("绽放", "范围自然伤害"),
            Map.entry("怒放", "2 倍自然伤害并波及周围"),
            Map.entry("衰弱", "破甲、虚弱、枯萎"),
            Map.entry("幽泉", "目标法术抗性下降并提升源流法术强度"),
            Map.entry("结晶", "获得伤害数额的护盾，可叠加"),
            Map.entry("调律", "自身与随从获得随机增益"),
            Map.entry("侵蚀", "记录伤害，持续造成深渊伤害"),
            Map.entry("解析", "目标受伤提高、伤害降低"),
            Map.entry("明晰", "恢复法力"),
            Map.entry("扩散", "范围扩散伤害并降低抗性"));

    /** 每种提示只记一次日志，方便对照「提示名 / 实际效果」。 */
    /** 下一 tick 才播：SR 的提示在同一 tick 里更晚发出，立即播会被它覆盖。 */
    private static final java.util.ArrayDeque<Runnable> PENDING = new java.util.ArrayDeque<>();

    private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("lhmr_transmute");

    private ReactionText() {
    }

    /**
     * 取「名字：短句」。
     *
     * <p>名字优先按<b>已附着方在前</b>的方向查 key —— 泛用 × 泛用时，反应名就是
     * 先附着那一派的反应名（岩土先附着 → 结晶，律灵先附着 → 调律），这与实际生效的效果同源。
     * 该方向的 key 没翻译（例如英文客户端只补了一半）时，退回 spell_reaction 的规范方向
     * （元素编号小在前），与它原本的取名方式一致。</p>
     */
    public static String line(int attachedId, int incomingId) {
        if (attachedId <= 0 || incomingId <= 0
                || attachedId >= PATHS.length || incomingId >= PATHS.length) {
            return null;
        }
        // 名字走 spell_reaction 的规范方向（元素编号小在前），与它原版的效果同源。
        String name = ReactionNames.name(PATHS[attachedId], PATHS[incomingId]);
        String dir = PATHS[attachedId] + ">" + PATHS[incomingId];
        String clause = DIRECTIONAL.get(dir);
        if (clause == null) {
            clause = SHORT.get(name);
        }
        if (clause == null) {
            if (MISSING.add(name)) {
                LOGGER.warn("[lhmr_transmute] 短文本缺少词条：{}（{}），本条沿用 Spell Reaction 原文", name, dir);
            }
            return null;
        }
        return name + "：" + clause;
    }

    /** 翻译 key 取字符串；没翻译（返回 key 本身）时给 null。 */
    private static String translated(String key) {
        String s = Component.m_237115_(key).getString();
        return s.equals(key) ? null : s;
    }

    /**
     * 播报短句（动作栏）。
     *
     * @return 真的播了才 true；调用方据此决定要不要拦下原版提示
     */
    public static boolean send(LivingHurtEvent event, int idA, int idB, Entity attacker) {
        String text = line(idA, idB);
        if (text == null || !(attacker instanceof Player player)) {
            return false;
        }
        if (LOGGED.add(text)) {
            LOGGER.info("[lhmr_transmute] 反应提示（下一 tick 播）：{}", text);
        }
        PENDING.add(() -> player.m_5661_(Component.m_237113_(text), true));
        return true;
    }

    /** 每个 server tick 调用一次，把上一 tick 入队的短句真正播出去。 */
    public static void flush() {
        Runnable r;
        while ((r = PENDING.poll()) != null) {
            try {
                r.run();
            } catch (Throwable ignored) {
            }
        }
    }
}
