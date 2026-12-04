package com.lhmr.transmute;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import com.lhmr.transmute.config.TransmuteConfig;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 饕魔（gluttony）与辉石（glintstone）的反应裁决器。
 *
 * <p>规则模型与 spell_reaction 一致：<b>只看组合，不看附着先后</b>。
 * 我们只补「新派系 × 老派系」的 33 对，用三档优先级裁决：</p>
 * <ol>
 *   <li>精确配对（圣筵 / 狂宴 / 虚空折射 / 深渊回响 / 星蚀）</li>
 *   <li>组规则（元素 / 神圣暗影 / 血肉 / 秘法 四组，各给饕魔、辉石一条）</li>
 *   <li>未命中 → 不触发</li>
 * </ol>
 */
public final class TransmuteReaction {

    /** 附着提示方框的颜色：饕餮取自食灵百味瓶（255,209,102）。 */
    private static final int GLUTTONY_COLOR = 0xFFD166;
    private static final int GLINTSTONE_COLOR = 0x66D9FF;

    private static final int ATTACH_TICKS = 200;
    private static final long ATTACH_MS = 10_000L;

    /** 反应后抑制 spell_reaction 重新附着的时长。 */
    private static final long SUPPRESS_MS = 400L;

    /** spell_reaction 的默认基础冷却（0.5 秒），实际值 = 基础 × (2 − 属性)。 */
    private static final double BASE_COOLDOWN_MS = 500.0D;

    private static final UUID GG_SELF_ATTACK = UUID.fromString("5d1c8a70-3f24-4b81-9a67-0e4c1d2b7f31");
    private static final UUID GG_TARGET_ATTACK = UUID.fromString("a3b6e294-7c15-4d8f-8b02-6f9d4c517e8a");
    private static final UUID GG_TARGET_RESIST = UUID.fromString("c97f2b41-8d63-4a5e-9c18-2b7d60f3a594");
    private static final UUID GG_SELF_POWER = UUID.fromString("1e6b3c85-49d2-4f07-8a31-5d2c98b6e470");
    private static final UUID GG_TARGET_MOVE = UUID.fromString("7a91c2d4-5b3e-4c86-a0f7-2d8b6e41c593");

    private static final Map<UUID, Mark> MARKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> COOLDOWN_BOOST = new ConcurrentHashMap<>();
    private static final List<Timed> TIMED = new CopyOnWriteArrayList<>();
    private static final List<Suppressed> SUPPRESSED = new CopyOnWriteArrayList<>();
    private static final List<PendingTransfer> TRANSFERS = new CopyOnWriteArrayList<>();
    private static final List<PendingReflect> REFLECTS = new CopyOnWriteArrayList<>();

    /** 流派 id → 中文名。 */
    private static final Map<String, String> NAMES = Map.ofEntries(
            Map.entry("fire", "炽焰"), Map.entry("ice", "冰霜"), Map.entry("lightning", "雷霆"),
            Map.entry("holy", "神圣"), Map.entry("blood", "猩红"), Map.entry("ender", "末影"),
            Map.entry("evocation", "唤魔"), Map.entry("nature", "自然"), Map.entry("eldritch", "邪术"),
            Map.entry("aqua", "源流"), Map.entry("geo", "岩土"), Map.entry("abyssal", "深渊"),
            Map.entry("technomancy", "械术"), Map.entry("wind", "疾风"), Map.entry("gluttony", "饕魔"),
            Map.entry("glintstone", "辉石"), Map.entry("arcane", "奥术"), Map.entry("sound", "律灵"));

    /** 元素 / 神圣暗影 / 血肉 / 秘法 四组（秘法含奥术与律灵）。 */
    private static final Set<String> ELEMENT = Set.of("fire", "ice", "lightning", "aqua");
    private static final Set<String> DIVINE = Set.of("holy", "ender", "eldritch");
    private static final Set<String> FLESH = Set.of("blood", "nature", "evocation");
    private static final Set<String> ARCANE = Set.of("geo", "abyssal", "technomancy", "wind", "sound", "arcane");

    /** spell_reaction 的 element id → 流派 id（顺序取自它的 SPELL_ID_MAP）。 */
    private static final String[] ELEMENT_IDS = {
            "", "fire", "ice", "lightning", "holy", "blood", "ender", "evocation", "eldritch",
            "nature", "sound", "aqua", "geo", "abyssal", "technomancy", "arcane", "wind"};

    private static final String SR_TYPE = "spell_reaction:spell_type";
    private static final String SR_TIME = "spell_reaction:spell_time";
    private static final String SR_COOLDOWN = "spell_reaction:spell_cooldown";

    private static Method persistentDataMethod;

    private TransmuteReaction() {
    }

    /** 一条反应的结果：名字 + 一句效果（提示格式「名字：效果」）。 */

    /** 长文本（配置关闭「短文本」时使用）：带数值的完整效果说明。 */
    private static final java.util.Map<String, String> LONG = java.util.Map.ofEntries(
            java.util.Map.entry("饕食元素", "回复 4 饥饿、2 饱和，自身攻击提升 8%，持续 6 秒"),
            java.util.Map.entry("饕食神性", "目标法术抗性降低 10%，自身获得再生，持续 8 秒"),
            java.util.Map.entry("饕食血肉", "立即回复自身最大生命值的 15%"),
            java.util.Map.entry("饕食秘法", "下一次反应冷却缩短 25%，目标移动速度降低 10%"),
            java.util.Map.entry("圣筵", "目标法术抗性降低 10%，自身获得再生与 2 颗黄心"),
            java.util.Map.entry("狂宴", "吸取本次伤害的 15% 回复生命，自身攻击提升 10%，持续 8 秒"),
            java.util.Map.entry("星辉折射", "目标法术抗性降低 12%，自身法术强度提升 6%，持续 8 秒"),
            java.util.Map.entry("星辉洞见", "目标发光且法术抗性降低 10%，持续 8 秒"),
            java.util.Map.entry("星辉灼烧", "追加一段相当于本次伤害 30% 的辉石法术伤害"),
            java.util.Map.entry("星辉共鸣", "自身法术强度提升 8%，目标法术抗性降低 8%，持续 10 秒"),
            java.util.Map.entry("虚空折射", "取消下一次受到的伤害，并将其 30% 折射给附近随机一名敌对生物"),
            java.util.Map.entry("深渊回响", "取消下一次受到的伤害，并将其 30% 转移给该目标"),
            java.util.Map.entry("星蚀", "回复饱食度与饱和度，目标法术抗性降低 8%"));

    private record Result(String name, String text) {
    }

    private record Mark(String school, long until) {
    }

    private record Timed(LivingEntity entity, Attribute attribute, AttributeModifier modifier, long until) {
    }

    private record Suppressed(LivingEntity target, long until) {
    }

    /** 深渊回响：下一次受伤转移给目标。 */
    private record PendingTransfer(Player player, LivingEntity target, long until) {
    }

    /** 虚空折射：下一次受伤时取消，并把 30% 折射给附近随机一名敌对生物。 */
    private record PendingReflect(Player player, long until) {
    }

    // ------------------------------------------------------------------
    // 入口
    // ------------------------------------------------------------------

    /**
     * 命中时调用（质变武器命中、以及任何法术命中都会走这里）。
     *
     * @param attacker 造成伤害的玩家
     * @param target   被命中的实体
     * @param schoolId 这一下的流派 id
     * @param trigger  这一下的伤害（用于吸血、灼烧、龙息云的数值）
     */
    public static void onHit(Player attacker, LivingEntity target, String schoolId, float trigger) {
        if (attacker == null || target == null || schoolId == null) {
            return;
        }
        long now = System.currentTimeMillis();
        UUID id = target.m_20148_();
        if (now < COOLDOWNS.getOrDefault(id, 0L)) {
            return;
        }

        Mark mark = MARKS.get(id);
        if (mark != null && mark.until() < now) {
            MARKS.remove(id);
            mark = null;
        }

        if (mark != null) {
            if (mark.school().equals(schoolId)) {
                return; // 同流派：不刷新也不触发
            }
            fire(mark.school(), schoolId, attacker, target, trigger, now);
            return;
        }

        if (!isOurs(schoolId)) {
            return; // 没有我们的附着、又不是我们的流派 —— 交给 spell_reaction
        }

        int other = readSpellType(target);
        if (other > 0) {
            fire(schoolId, elementSchool(other), attacker, target, trigger, now);
            return;
        }
        attach(schoolId, target, now);
    }

    private static boolean isOurs(String schoolId) {
        return "gluttony".equals(schoolId) || "glintstone".equals(schoolId);
    }

    private static String elementSchool(int element) {
        return element > 0 && element < ELEMENT_IDS.length ? ELEMENT_IDS[element] : "unknown";
    }

    private static void attach(String schoolId, LivingEntity target, long now) {
        MARKS.put(target.m_20148_(), new Mark(schoolId, now + ATTACH_MS));
        int color = "gluttony".equals(schoolId) ? GLUTTONY_COLOR : GLINTSTONE_COLOR;
        TransmuteNetwork.send(target, color, ATTACH_TICKS);
        LhmrTransmute.LOGGER.info("[lhmr_transmute] 附着 {} -> {}", schoolId, target.m_20148_());
    }

    // ------------------------------------------------------------------
    // 裁决
    // ------------------------------------------------------------------

    private static void fire(String attached, String incoming, Player attacker, LivingEntity target,
                             float trigger, long now) {
        if (!TransmuteConfig.ggEnabled()) {
            return;
        }
        boolean gluttony = "gluttony".equals(attached);
        if (!gluttony && !"glintstone".equals(attached)) {
            return;
        }

        double mastery = mastery(attacker);
        Result result = TransmuteConfig.ggSimplified()
                ? (gluttony ? simplifiedGluttony(attacker, target, mastery)
                            : simplifiedGlintstone(attacker, target, mastery))
                : (gluttony ? gluttonyRule(attached, incoming, attacker, target, trigger, mastery)
                            : glintstoneRule(attached, incoming, attacker, target, trigger, mastery));
        if (result == null) {
            return;
        }

        UUID id = target.m_20148_();
        MARKS.remove(id);
        long cooldown = cooldownMs(attacker);
        COOLDOWNS.put(id, now + cooldown);
        TransmuteNetwork.send(target, 0, 0);
        clearSpellAttachment(target, cooldown);
        SUPPRESSED.add(new Suppressed(target, now + SUPPRESS_MS));

        LhmrTransmute.LOGGER.info("[lhmr_transmute] 反应触发 {} + {} -> {}（冷却 {} ms，精通 {}）",
                attached, incoming, id, cooldown, String.format("%.2f", mastery));
        announce(attacker, gluttony, result);
    }

    /** 饕餮的细则：先精确配对，再按组。 */
    private static Result gluttonyRule(String attached, String incoming, Player p, LivingEntity t,
                                      float trigger, double m) {
        if ("glintstone".equals(incoming)) {
            feed(p, 4, 2);
            resistDown(t, -0.08D, 8_000L);
            fx(t, ParticleTypes.f_123760_, 0.28D, 12);
            return new Result("星蚀", "回饱食，目标法抗下降");
        }
        if ("holy".equals(incoming)) {
            resistDown(t, -0.10D, 8_000L);
            regen(p, 100);
            absorption(p, 0);
            return new Result("圣筵", "目标法抗下降，自身获黄心");
        }
        if ("blood".equals(incoming)) {
            lifeSteal(p, trigger * 0.15D);
            attackUp(p, 0.10D, 8_000L);
            return new Result("狂宴", "吸血并提升攻击");
        }
        if (ELEMENT.contains(incoming)) {
            feed(p, 4, 2);
            attackUp(p, 0.08D, 6_000L);
            return new Result("饕食元素", "回饱食，攻击提升");
        }
        if (DIVINE.contains(incoming)) {
            resistDown(t, -0.10D, 8_000L);
            regen(p, 100);
            return new Result("饕食神性", "目标法抗下降，自身再生");
        }
        if (FLESH.contains(incoming)) {
            healPercent(p, 0.15D);
            return new Result("饕食血肉", "回复自身生命");
        }
        if (ARCANE.contains(incoming)) {
            cooldownBoost(p, 10_000L);
            moveSlow(t, -0.10D, 6_000L);
            return new Result("饕食秘法", "冷却缩短，目标减速");
        }
        return null;
    }

    /** 星辉的细则：先精确配对，再按组。 */
    private static Result glintstoneRule(String attached, String incoming, Player p, LivingEntity t,
                                         float trigger, double m) {
        if ("gluttony".equals(incoming)) {
            feed(p, 4, 2);
            resistDown(t, -0.08D, 8_000L);
            return new Result("星蚀", "回饱食，目标法抗下降");
        }
        if ("ender".equals(incoming)) {
            scheduleReflect(p, 10_000L);
            return new Result("虚空折射", "折射伤害给附近的敌对单位");
        }
        if ("abyssal".equals(incoming)) {
            scheduleTransfer(p, t, 10_000L);
            return new Result("深渊回响", "下一次受伤转给目标");
        }
        if (ELEMENT.contains(incoming)) {
            resistDown(t, -0.12D, 8_000L);
            spellPowerUp(p, 0.06D, 8_000L);
            return new Result("星辉折射", "目标法抗下降，自身法强提升");
        }
        if (DIVINE.contains(incoming)) {
            resistDown(t, -0.10D, 8_000L);
            glowing(t, 160);
            return new Result("星辉洞见", "目标发光，法抗下降");
        }
        if (FLESH.contains(incoming)) {
            plainDamage(t, p, "irons_spellbooks:holy_magic", trigger * 0.30F);
            resistDown(t, -0.06D, 5_000L);
            return new Result("星辉灼烧", "追加辉石法术伤害");
        }
        if (ARCANE.contains(incoming)) {
            spellPowerUp(p, 0.08D, 10_000L);
            resistDown(t, -0.08D, 10_000L);
            return new Result("星辉共鸣", "自身法强提升、目标法抗下降");
        }
        return null;
    }

    /** 简化模式：饕魔与任意搭档都走同一条。 */
    private static Result simplifiedGluttony(Player p, LivingEntity t, double m) {
        attackUp(p, 0.10D, 8_000L);
        apply(t, Attributes.f_22281_, GG_TARGET_ATTACK, "lhmr_transmute_gg_target_attack",
                -0.10D, AttributeModifier.Operation.MULTIPLY_TOTAL, System.currentTimeMillis() + 8_000L);
        feed(p, 6, 4);
        return new Result("饕餮", "攻击提升，目标攻击下降，回饱食");
    }

    /** 简化模式：星辉与任意搭档都走同一条。 */
    private static Result simplifiedGlintstone(Player p, LivingEntity t, double m) {
        resistDown(t, -0.15D, 10_000L);
        spellPowerUp(p, 0.10D, 10_000L);
        return new Result("星辉", "目标法抗下降，自身法强提升");
    }

    private static void announce(Player attacker, boolean gluttony, Result result) {
        try {
            String color = gluttony ? "§6" : "§b";
            String body = com.lhmr.transmute.config.TransmuteConfig.shortText()
                    ? result.text()
                    : LONG.getOrDefault(result.name(), result.text());
            attacker.m_5661_(Component.m_237113_(color + result.name() + "§f：" + body), true);
        } catch (Throwable ignored) {
            // 提示失败不影响反应本体
        }
    }

    // ------------------------------------------------------------------
    // 效果
    // ------------------------------------------------------------------

    private static void feed(Player player, int hunger, int saturation) {
        try {
            player.m_36324_().m_38707_(hunger, saturation / 2.0F);
        } catch (Throwable ignored) {
        }
    }

    private static void healPercent(Player player, double ratio) {
        try {
            player.m_5634_((float) (player.m_21233_() * ratio));
        } catch (Throwable ignored) {
        }
    }

    private static void lifeSteal(Player player, double amount) {
        try {
            player.m_5634_((float) amount);
        } catch (Throwable ignored) {
        }
    }

    private static void absorption(Player player, int amplifier) {
        effect(player, "minecraft:absorption", 20 * 60 * 5, amplifier);
    }

    private static void regen(Player player, int ticks) {
        effect(player, "minecraft:regeneration", ticks, 0);
    }

    private static void glowing(LivingEntity target, int ticks) {
        effect(target, "minecraft:glowing", ticks, 0);
    }

    private static void effect(LivingEntity entity, String id, int ticks, int amplifier) {
        try {
            MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation(id));
            if (effect != null) {
                entity.m_7292_(new MobEffectInstance(effect, ticks, amplifier));
            }
        } catch (Throwable ignored) {
        }
    }

    private static void attackUp(Player player, double amount, long duration) {
        apply(player, Attributes.f_22281_, GG_SELF_ATTACK, "lhmr_transmute_gg_self_attack",
                amount, AttributeModifier.Operation.MULTIPLY_TOTAL, System.currentTimeMillis() + duration);
    }

    private static void resistDown(LivingEntity target, double amount, long duration) {
        apply(target, AttributeRegistry.SPELL_RESIST.get(), GG_TARGET_RESIST, "lhmr_transmute_gg_resist",
                amount, AttributeModifier.Operation.MULTIPLY_TOTAL, System.currentTimeMillis() + duration);
    }

    private static void spellPowerUp(Player player, double amount, long duration) {
        apply(player, AttributeRegistry.SPELL_POWER.get(), GG_SELF_POWER, "lhmr_transmute_gg_power",
                amount, AttributeModifier.Operation.MULTIPLY_TOTAL, System.currentTimeMillis() + duration);
    }

    private static void moveSlow(LivingEntity target, double amount, long duration) {
        apply(target, Attributes.f_22279_, GG_TARGET_MOVE, "lhmr_transmute_gg_slow",
                amount, AttributeModifier.Operation.MULTIPLY_TOTAL, System.currentTimeMillis() + duration);
    }

    private static void cooldownBoost(Player player, long duration) {
        COOLDOWN_BOOST.put(player.m_20148_(), System.currentTimeMillis() + duration);
    }

    /** 直接结算一段普通伤害（用于龙息云与星辉灼烧）。 */
    private static void plainDamage(LivingEntity target, Player owner, String typeId, float amount) {
        if (amount <= 0.0F || target == null || owner == null) {
            return;
        }
        try {
            ResourceKey<net.minecraft.world.damagesource.DamageType> key =
                    ResourceKey.m_135785_(Registries.f_268580_, new ResourceLocation(typeId));
            var holder = DamageSources.getHolderFromResource(target, key);
            if (holder == null) {
                return;
            }
            target.f_19802_ = 0;
            TransmuteCombat.INDIRECT.set(Boolean.TRUE);
            try {
                target.m_6469_(new DamageSource(holder, owner), amount);
            } finally {
                TransmuteCombat.INDIRECT.set(Boolean.FALSE);
            }
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------------
    // 虚空折射：伤害折射
    // ------------------------------------------------------------------

    private static void scheduleReflect(Player player, long duration) {
        REFLECTS.removeIf(r -> r.player().m_20148_().equals(player.m_20148_()));
        REFLECTS.add(new PendingReflect(player, System.currentTimeMillis() + duration));
    }

    /** 附近随机一名敌对生物：排除玩家、随从/宠物、村民、中立与被动生物。 */
    private static LivingEntity randomEnemy(Player player) {
        try {
            AABB box = player.m_20191_().m_82400_(12.0D);
            List<LivingEntity> candidates = new ArrayList<>();
            for (LivingEntity e : player.m_9236_().m_45976_(LivingEntity.class, box)) {
                if (e instanceof Player || e.m_213877_() || !e.m_6084_()) {
                    continue;
                }
                if (!(e instanceof net.minecraft.world.entity.monster.Enemy)) {
                    continue;
                }
                if (e instanceof OwnableEntity ownable && ownable.m_269323_() != null) {
                    continue;
                }
                candidates.add(e);
            }
            return candidates.isEmpty() ? null : candidates.get(player.m_217043_().m_188503_(candidates.size()));
        } catch (Throwable ignored) {
            return null;
        }
    }

    // ------------------------------------------------------------------
    // 深渊回响：伤害转移
    // ------------------------------------------------------------------

    private static void scheduleTransfer(Player player, LivingEntity target, long duration) {
        TRANSFERS.removeIf(t -> t.player().m_20148_().equals(player.m_20148_()));
        TRANSFERS.add(new PendingTransfer(player, target, System.currentTimeMillis() + duration));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        long now = System.currentTimeMillis();
        for (PendingTransfer transfer : TRANSFERS) {
            if (!transfer.player().m_20148_().equals(player.m_20148_())) {
                continue;
            }
            TRANSFERS.remove(transfer);
            if (transfer.until() < now || transfer.target().m_213877_()) {
                return;
            }
            float amount = event.getAmount();
            event.setCanceled(true);
            plainDamage(transfer.target(), player, "minecraft:magic", amount * 0.30F);
            LhmrTransmute.LOGGER.info("[lhmr_transmute] 深渊回响：转移 {} 点伤害给 {}", amount * 0.30F,
                    transfer.target().m_20148_());
            return;
        }

        for (PendingReflect reflect : REFLECTS) {
            if (!reflect.player().m_20148_().equals(player.m_20148_())) {
                continue;
            }
            REFLECTS.remove(reflect);
            if (reflect.until() < now) {
                return;
            }
            LivingEntity victim = randomEnemy(player);
            if (victim == null) {
                return;
            }
            float amount = event.getAmount();
            event.setCanceled(true);
            plainDamage(victim, player, "minecraft:magic", amount * 0.30F);
            LhmrTransmute.LOGGER.info("[lhmr_transmute] 虚空折射：{} 点伤害折射给 {}", amount * 0.30F,
                    victim.m_20148_());
            return;
        }
    }

    // ------------------------------------------------------------------
    // 与 spell_reaction 的附着互通
    // ------------------------------------------------------------------

    private static CompoundTag forgeData(Entity entity) {
        try {
            if (persistentDataMethod == null) {
                persistentDataMethod = Entity.class.getMethod("getPersistentData");
            }
            return (CompoundTag) persistentDataMethod.invoke(entity);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int readSpellType(LivingEntity target) {
        CompoundTag data = forgeData(target);
        return data == null ? 0 : data.m_128451_(SR_TYPE);
    }

    private static void clearSpellAttachment(LivingEntity target, long cooldownMs) {
        CompoundTag data = forgeData(target);
        if (data == null) {
            return;
        }
        int previous = data.m_128451_(SR_TYPE);
        data.m_128405_(SR_TYPE, 0);
        data.m_128405_(SR_TIME, 0);
        data.m_128405_(SR_COOLDOWN, (int) Math.max(1L, cooldownMs / 50L));
        if (previous > 0) {
            syncSpellReaction(target, 0, 0);
        }
    }

    private static void clearSpellAttachmentQuiet(LivingEntity target) {
        CompoundTag data = forgeData(target);
        if (data == null) {
            return;
        }
        int previous = data.m_128451_(SR_TYPE);
        if (previous == 0 && data.m_128451_(SR_TIME) == 0) {
            return;
        }
        data.m_128405_(SR_TYPE, 0);
        data.m_128405_(SR_TIME, 0);
        syncSpellReaction(target, 0, 0);
    }

    private static void syncSpellReaction(LivingEntity target, int element, int ticks) {
        try {
            Class<?> packet = Class.forName("com.inolia_zaicek.spell_reaction.network.parket.ServerToClientPacket");
            packet.getMethod("syncElementData", LivingEntity.class, int.class, int.class)
                    .invoke(null, target, element, ticks);
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------------
    // 冷却 / 精通 / 通用工具
    // ------------------------------------------------------------------

    private static double attribute(Player player, String id) {
        try {
            Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation(id));
            return attribute == null ? 1.0D : player.m_21133_(attribute);
        } catch (Throwable ignored) {
            return 1.0D;
        }
    }

    private static long cooldownMs(Player player) {
        double value = attribute(player, "spell_reaction:spell_reaction_cooldown");
        double factor = Math.max(0.0D, 2.0D - value);
        long base = (long) Math.max(0.0D, BASE_COOLDOWN_MS * factor);
        Long boost = COOLDOWN_BOOST.get(player.m_20148_());
        if (boost != null && boost > System.currentTimeMillis()) {
            base = (long) (base * 0.75D); // 饕食秘法：冷却 −25%
        }
        return base;
    }

    private static double mastery(Player player) {
        double value = attribute(player, "spell_reaction:spell_reaction_mastery");
        return Math.min(10.0D, Math.max(0.1D, value));
    }

    private static void apply(LivingEntity entity, Attribute attribute, UUID uuid, String name,
                              double amount, AttributeModifier.Operation operation, long until) {
        if (entity == null || attribute == null) {
            return;
        }
        AttributeInstance instance = entity.m_21051_(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier modifier = new AttributeModifier(uuid, name, amount, operation);
        try {
            AttributeModifier existing = instance.m_22111_(uuid);
            if (existing != null) {
                instance.m_22130_(existing);
            }
            instance.m_22118_(modifier);
            TIMED.add(new Timed(entity, attribute, modifier, until));
        } catch (Throwable ignored) {
        }
    }

    private static void fx(LivingEntity target, net.minecraft.core.particles.ParticleOptions particle,
                           double spread, int count) {
        try {
            Level level = target.m_9236_();
            if (level == null || level.m_5776_()) {
                return;
            }
            io.redspace.ironsspellbooks.capabilities.magic.MagicManager.spawnParticles(level, particle,
                    target.m_20185_(), target.m_20186_() + target.m_20206_() * 0.6D, target.m_20189_(),
                    count, spread, spread * 0.8D, spread, 0.02D, true);
        } catch (Throwable ignored) {
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        com.lhmr.transmute.compat.ReactionText.flush();
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        long now = System.currentTimeMillis();

        for (Suppressed suppressed : SUPPRESSED) {
            if (suppressed.until() < now) {
                SUPPRESSED.remove(suppressed);
                continue;
            }
            clearSpellAttachmentQuiet(suppressed.target());
        }

        TRANSFERS.removeIf(t -> t.until() < now);
        REFLECTS.removeIf(r -> r.until() < now);

        if (event.getServer().m_129921_() % 20 != 0) {
            return;
        }
        List<Timed> expired = new ArrayList<>();
        for (Timed timed : TIMED) {
            if (timed.until() > now) {
                continue;
            }
            expired.add(timed);
            try {
                AttributeInstance instance = timed.entity().m_21051_(timed.attribute());
                if (instance != null) {
                    instance.m_22130_(timed.modifier());
                }
            } catch (Throwable ignored) {
            }
        }
        TIMED.removeAll(expired);
        MARKS.entrySet().removeIf(entry -> entry.getValue().until() < now);
        COOLDOWNS.entrySet().removeIf(entry -> entry.getValue() < now);
        COOLDOWN_BOOST.entrySet().removeIf(entry -> entry.getValue() < now);
    }
}