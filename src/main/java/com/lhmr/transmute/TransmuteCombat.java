package com.lhmr.transmute;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.inolia_zaicek.spell_reaction.util.SRUtil;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;

import net.minecraft.tags.TagKey;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * 质变武器的命中结算（v2.1.0：14 个流派通用）。
 *
 * <p>结算完全走 ISS 原版法术管道：伤害类型 = 该流派的 {@code DamageType}（经
 * {@code SpellDamageSource}）→ 发 {@code SpellDamageEvent}（GTBC 法术暴击等钩子生效）→
 * 乘目标法术抗性 × 学派抗性（含软上限）→ 进原版受击流程（护甲/保护/抗性/吸收）。</p>
 *
 * <p>学派不写死 id：按「伤害类型 id」在 {@code SpellRegistry} 里反查一个同类型的已注册法术，
 * 借它生成伤害来源，所以本体与附属 mod 的学派走同一套代码。</p>
 */
public final class TransmuteCombat {

    /** 间接伤害（龙息、折射、转移、追加段）标记：这些伤害不应再触发质变加成或反应。 */
    public static final ThreadLocal<Boolean> INDIRECT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** 防递归。 */
    private static final ThreadLocal<Boolean> APPLYING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** 流派 id → 该学派的一个已注册法术（只借用它的学派，用来生成 SpellDamageSource）。 */
    private static final Map<String, AbstractSpell> SPELL_CACHE = new ConcurrentHashMap<>();

    /** 已经报过「找不到法术」的流派，避免刷屏。 */
    private static final Map<String, Boolean> MISSING_REPORTED = new ConcurrentHashMap<>();

    /** 诊断用：每个伤害类型只记一次走法术分支还是被跳过的非武器伤害。 */
    private static final Set<String> LOGGED_SPELL_TYPES = ConcurrentHashMap.newKeySet();
    private static final Set<String> LOGGED_SKIPPED_TYPES = ConcurrentHashMap.newKeySet();

    private TransmuteCombat() {
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (INDIRECT.get()) {
            return; // 我们自己结算的间接伤害：不再加质变伤害，也不挂附着
        }
        if (APPLYING.get()) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target.m_9236_().m_5776_()) {
            return;
        }

        DamageSource source = event.getSource();

        // 法术命中：让「饕餮 / 星辉」的附着也能被法术触发（不再限定质变武器）。
        // 我们自己追打的那一段不会走到这里（APPLYING 在上面已经挡住）。
        String spellSchool = spellSchoolOfDamage(source);
        if (spellSchool != null || isSpellDamage(source)) {
            String typeId = damageTypeId(source);
            if (LOGGED_SPELL_TYPES.add(typeId + "|" + source.getClass().getSimpleName())) {
                LhmrTransmute.LOGGER.info("[lhmr_transmute] 法术伤害 type={} class={} school={}",
                        typeId, source.getClass().getSimpleName(), spellSchool);
            }
            if (source.m_7639_() instanceof Player caster && spellSchool != null) {
                TransmuteReaction.onHit(caster, target, spellSchool, event.getAmount());
            }
            return;
        }

        if (!(source.m_7639_() instanceof Player player)) {
            return;
        }
        ItemStack held = player.m_21205_();
        TransmuteHandler.Kind kind = TransmuteHandler.kindOf(held);
        if (kind != TransmuteHandler.Kind.MELEE && kind != TransmuteHandler.Kind.RANGED) {
            return; // 法杖 / 盔甲即使挂在主手也不是武器命中
        }
        TransmuteSchool school = TransmuteHelper.schoolOf(held);
        if (school == null) {
            return;
        }

        // v3.2.6-fix1-test2：只认真正的武器命中。
        // 旧写法把任何「玩家造成 / 玩家射出的投掷物」都当武器命中，结果施法产生的
        // 场地/云/弹射物等未识别法术伤害会落到这里，用主手质变学派触发反应。
        // 这里收紧为：
        //   近战：direct==玩家 且伤害类型是 player_attack（或玩家投出的三叉戟）；
        //   远程：玩家射出的 AbstractArrow（弓/弩）或 ThrownTrident。
        Entity direct = source.m_7640_();
        boolean weaponHit = isWeaponHit(player, held, kind, direct, source);
        if (!weaponHit) {
            String typeId = damageTypeId(source);
            if ((direct == player || (direct instanceof Projectile projectile && projectile.m_19749_() == player))
                    && LOGGED_SKIPPED_TYPES.add(typeId + "|" + source.getClass().getSimpleName())) {
                LhmrTransmute.LOGGER.info("[lhmr_transmute] 跳过非武器伤害 type={} class={} direct={} held={}",
                        typeId, source.getClass().getSimpleName(),
                        direct == null ? "null" : direct.getClass().getSimpleName(), school.id());
            }
            return;
        }

        // 饕餮 / 星辉的自建附着与反应（在附加伤害之前判，避免同一次命中既附着又触发）
        TransmuteReaction.onHit(player, target, school.id(), event.getAmount());

        double attributeValue;
        try {
            attributeValue = player.m_21133_(TransmuteAttributes.of(school.id()).get());
        } catch (Throwable t) {
            return;
        }
        if (attributeValue <= 0.0D) {
            return;
        }

        AbstractSpell spell = resolveSpell(school);
        if (spell == null) {
            // 有伤害类型、但没有对应学派的法术（例如学徒秘典的奥术）→ 走普通伤害管道
            applyPlainDamage(target, player, school, attributeValue);
            return;
        }

        // 与 ISS 一致：乘 法术强度 × 学派强度（applyDamage 内部再乘抗性、走护甲）
        double spellPower = safeAttribute(player, AttributeRegistry.SPELL_POWER.get());
        double schoolPower = safeSchoolPower(spell, player);
        float amount = (float) (attributeValue * spellPower * schoolPower);
        if (amount <= 0.0F) {
            return;
        }

        SpellDamageSource spellSource = SpellDamageSource.source(player, spell);
        int previousInvulnerable = target.f_19802_;
        target.f_19802_ = 0;

        boolean applied = false;
        APPLYING.set(Boolean.TRUE);
        try {
            applied = DamageSources.applyDamage(target, amount, spellSource);
        } finally {
            APPLYING.set(Boolean.FALSE);
            if (!applied) {
                target.f_19802_ = previousInvulnerable;
            }
        }

        if (applied) {
            TransmuteFx.impact(target, school);
        }
    }

    /**
     * 没有对应学派法术时的退路：直接用该流派的 {@code DamageType} 造一个普通伤害源。
     *
     * <p>与 ISS 管道的差别：不发 {@code SpellDamageEvent}（所以没有 GTBC 法术暴击），
     * 学派强度按 1.0 处理，但仍然乘通用法术抗性（软上限公式同 ISS）。</p>
     */
    private static void applyPlainDamage(LivingEntity target, Player player, TransmuteSchool school,
            double attributeValue) {
        if (!TransmuteHelper.damageTypeExists(school)) {
            return;
        }
        ResourceKey<DamageType> key;
        net.minecraft.core.Holder<DamageType> holder;
        try {
            key = ResourceKey.m_135785_(net.minecraft.core.registries.Registries.f_268580_,
                    new net.minecraft.resources.ResourceLocation(school.damageType()));
            holder = DamageSources.getHolderFromResource(player, key);
        } catch (Throwable t) {
            return;
        }
        double spellPower = safeAttribute(player, AttributeRegistry.SPELL_POWER.get());
        float amount = (float) (attributeValue * spellPower);
        try {
            amount *= DamageSources.getResist(target, null);
        } catch (Throwable ignored) {
            // 抗性读不到就按 1.0 处理
        }
        if (amount <= 0.0F) {
            return;
        }

        DamageSource source = new DamageSource(holder, player);
        int previousInvulnerable = target.f_19802_;
        target.f_19802_ = 0;

        boolean applied = false;
        APPLYING.set(Boolean.TRUE);
        try {
            applied = target.m_6469_(source, amount);
        } finally {
            APPLYING.set(Boolean.FALSE);
            if (!applied) {
                target.f_19802_ = previousInvulnerable;
            }
        }

        if (applied) {
            TransmuteFx.impact(target, school);
        }
    }

    /** 自检用：该流派是否能在运行时找到可借用的法术。 */
    public static boolean spellAvailable(TransmuteSchool school) {
        return resolveSpell(school) != null;
    }

    /**
     * 找到一个「伤害类型 = {@code school.damageType()}」的已注册法术。
     *
     * <p>不用 {@code getSpellsForSchool}：那张表只由 ISS 自己的注册流程填充，
     * 附属 mod 注册进来的法术不一定在里面，直接遍历 Forge 注册表最稳。</p>
     */
    private static AbstractSpell resolveSpell(TransmuteSchool school) {
        AbstractSpell cached = SPELL_CACHE.get(school.id());
        if (cached != null) {
            return cached;
        }
        String wanted = school.damageType();
        try {
            for (AbstractSpell candidate : SpellRegistry.REGISTRY.get()) {
                if (candidate == null) {
                    continue;
                }
                SchoolType type;
                try {
                    type = candidate.getSchoolType();
                } catch (Throwable ignored) {
                    continue;
                }
                if (type == null) {
                    continue;
                }
                ResourceKey<DamageType> key;
                try {
                    key = type.getDamageType();
                } catch (Throwable ignored) {
                    continue;
                }
                if (key == null) {
                    continue;
                }
                if (wanted.equals(key.m_135782_().toString())) {
                    SPELL_CACHE.put(school.id(), candidate);
                    return candidate;
                }
            }
        } catch (Throwable ignored) {
            // 注册表还没就绪时静默跳过，下次命中再试
        }
        // 有伤害类型但没有学派法术是正常情况（奥术走普通伤害管道），只在真缺伤害类型时报错
        if (!TransmuteHelper.damageTypeExists(school)
                && MISSING_REPORTED.putIfAbsent(school.id(), Boolean.TRUE) == null) {
            LhmrTransmute.LOGGER.error("[lhmr_transmute] 伤害类型 {} 未注册，{} 的附加段暂不可用",
                    school.damageType(), school.type());
        }
        return null;
    }

    /** 把伤害类型（如 {@code irons_spellbooks:fire_magic}）反查成我们的流派 id。 */
    private static String schoolIdOfDamageType(DamageSource source) {
        try {
            var key = source.m_269150_().m_203543_().orElse(null);
            if (key == null) {
                return null;
            }
            String id = key.m_135782_().toString();
            for (TransmuteSchool school : TransmuteSchool.ALL.values()) {
                if (school.damageType().equals(id)) {
                    return school.id();
                }
            }
        } catch (Throwable ignored) {
            // 伤害类型注册表未就绪时忽略
        }
        return null;
    }

    /**
     * 是否属于法术伤害。除了 ISS 的 {@link SpellDamageSource}，法术的场地/云/召唤物
     * 伤害（如 {@code irons_spellbooks:fire_field}、{@code poison_cloud}）可能是普通
     * {@link DamageSource}，这里用 SR 的伤害类型标签兜底识别，避免被误判成手持武器命中。
     */
    private static boolean isSpellDamage(DamageSource source) {
        if (source instanceof SpellDamageSource) {
            return true;
        }
        try {
            if (SRUtil.getSpellTagFromSource(source) != null) {
                return true;
            }
        } catch (Throwable ignored) {
            // SR 调用异常时仍继续按伤害类型 id 判断
        }
        try {
            String id = damageTypeId(source);
            if (id != null) {
                if (id.endsWith("_magic") || id.endsWith(":magic")) {
                    return true;
                }
                for (String ns : SPELL_NAMESPACES) {
                    if (id.startsWith(ns)) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {
            // 注册表未就绪时按普通伤害处理
        }
        return false;
    }

    /** 只把真正的武器命中交给手持物品分支。 */
    private static boolean isWeaponHit(Player player, ItemStack held, TransmuteHandler.Kind kind,
                                       Entity direct, DamageSource source) {
        if (kind == TransmuteHandler.Kind.MELEE) {
            if (direct == player) {
                String id = damageTypeId(source);
                return "minecraft:player_attack".equals(id);
            }
            return held.m_41720_() instanceof TridentItem
                    && direct instanceof ThrownTrident trident
                    && trident.m_19749_() == player;
        }
        if (kind == TransmuteHandler.Kind.RANGED) {
            if (!(direct instanceof Projectile projectile) || projectile.m_19749_() != player) {
                return false;
            }
            if (direct instanceof AbstractArrow) {
                return true;
            }
            String id = damageTypeId(source);
            // 部分 mod 的弓弩投射物不继承 AbstractArrow，但伤害类型仍是原版箭矢类
            return "minecraft:arrow".equals(id) || "minecraft:trident".equals(id)
                    || "minecraft:fireworks".equals(id);
        }
        return false;
    }

    private static String damageTypeId(DamageSource source) {
        try {
            var key = source.m_269150_().m_203543_().orElse(null);
            return key == null ? "unknown" : key.m_135782_().toString();
        } catch (Throwable ignored) {
            return "unknown";
        }
    }

    /** 已知会通过普通 DamageSource 结算场地/云/附属伤害的法术模组命名空间。 */
    private static final String[] SPELL_NAMESPACES = {
            "irons_spellbooks:",
            "traveloptics:",
            "farmers_spell:",
            "gtbcs_geomancy_plus:",
            "cataclysm_spellbooks:",
            "wind_spellbooks:",
            "apprenticecodex:",
            "iss_elden_ring:",
            "familiarslib:",
            "ice_and_fire_spellbooks:",
            "touhou_little_maid_spell:"
    };

    /** 先按我们的主伤害类型精确匹配，再按 SR 的学派标签路径匹配。 */
    private static String spellSchoolOfDamage(DamageSource source) {
        String exact = schoolIdOfDamageType(source);
        if (exact != null) {
            return exact;
        }
        try {
            TagKey<DamageType> tag = SRUtil.getSpellTagFromSource(source);
            if (tag != null) {
                String path = tag.f_203868_().m_135815_();
                return TransmuteSchool.byId(path) == null ? null : path;
            }
        } catch (Throwable ignored) {
            // SR 尚未初始化时按普通伤害处理
        }
        return null;
    }

    private static double safeAttribute(Player player, net.minecraft.world.entity.ai.attributes.Attribute attribute) {
        try {
            return player.m_21133_(attribute);
        } catch (Throwable t) {
            return 1.0D;
        }
    }

    private static double safeSchoolPower(AbstractSpell spell, Player player) {
        try {
            SchoolType type = spell.getSchoolType();
            return type == null ? 1.0D : type.getPowerFor(player);
        } catch (Throwable t) {
            return 1.0D;
        }
    }
}
