package com.lhmr.transmute;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 质变给装备挂的修正（v3.2.6-test5：近战 / 远程 / 法杖 / 盔甲四种口径）。
 *
 * <pre>
 *   近战武器（保持原生手感）
 *     lhmr_transmute:spell_&lt;流派&gt;_attribute_damage + (2 + 攻击力/2)
 *     ATTACK_DAMAGE −攻击力/2
 *
 *   远程武器（弓 / 弩，参考 lhmr 原生远程质变）
 *     lhweaponstrengthen:ranged_damage ×0.9（−10% 远程攻击力）
 *     lhmr_transmute:spell_&lt;流派&gt;_attribute_damage + 5 × (1 + 强化等级/10)
 *
 *   法杖（参考「物理面板降为 1 + 学派法强」）
 *     ATTACK_DAMAGE 压到 1（下限 0.5，避免其它 mod 把面板打成 0 / 负数）
 *     &lt;学派&gt;_spell_power + 5% × (1 + 强化等级/10)
 *
 *   盔甲（v3.2.6-test5 新增）
 *     &lt;学派&gt;_spell_power  + 5% × (1 + 强化等级/10)
 *     &lt;学派&gt;_magic_resist + 5% × (1 + 强化等级/10)
 * </pre>
 *
 * <p>百分比的修正是 {@link AttributeModifier.Operation#MULTIPLY_BASE}（按属性基础值放大）；
 * 若某条属性的默认值是 0（部分附属 mod 的抗性属性如此），
 * {@code MULTIPLY_BASE} 会算成 0，此时自动改用 {@code ADDITION}，保证至少有等值增益。</p>
 */
public final class TransmuteHandler {

    /** 攻击力削减用的固定 UUID（每个物品同时只有一个质变，故各流派共用即可）。 */
    private static final UUID DAMAGE_PENALTY_UUID = UUID.fromString("2f6a7c31-9d84-4b16-8f2e-5c0d3a7b91e4");

    /** 原版武器自带的那条攻击力修正（Item.BASE_ATTACK_DAMAGE_UUID，protected 访问不到，直接写死）。 */
    private static final UUID BASE_ATTACK_DAMAGE_UUID =
            UUID.fromString("cb3f55d3-645c-4f38-a497-9c13a33db5cf");

    /** 属性伤害用的固定 UUID。 */
    private static final UUID ATTRIBUTE_DAMAGE_UUID = UUID.fromString("8c41d0e2-6b57-4f39-9a1d-3e7b2c5d84f6");

    /** 远程「−10% 远程攻击力」用的固定 UUID。 */
    private static final UUID RANGED_PENALTY_UUID = UUID.fromString("3b9d51c8-2a67-4e0f-9c31-7d5a8e2b6f04");

    /** 法杖法强加成用的固定 UUID。 */
    private static final UUID STAFF_POWER_UUID = UUID.fromString("c47e9a12-58b3-4d06-a7f2-6e91b0c3d5a8");

    /** 盔甲法强加成用的固定 UUID。 */
    private static final UUID ARMOR_POWER_UUID = UUID.fromString("5d1b7e63-0c94-4a28-bf71-2e3c6a9d04f8");

    /** 盔甲法抗加成用的固定 UUID。 */
    private static final UUID ARMOR_RESIST_UUID = UUID.fromString("9a6d2f41-7b3e-4c58-8d05-1f7e93b2c6a4");

    /** 武器本体伤害的削减比例（近战：相对武器最终攻击力）。 */
    public static final double DAMAGE_PENALTY_RATIO = 0.50D;

    /** 近战属性伤害的固定起步值（对应原生烈焰宝石的「2」）。 */
    public static final double EXTRA_BASE = 2.0D;

    /** 远程属性伤害的初始值（强化 +0 时；原生远程火/圣/电/暗/魂质变是 +5）。 */
    public static final double RANGED_EXTRA = 5.0D;

    /** 远程攻击力惩罚：−10%（原生远程毒/冰/血质变同款）。 */
    public static final double RANGED_PENALTY = -0.10D;

    /** 法杖的目标物理面板。 */
    public static final double STAFF_ATTACK = 1.0D;

    /** 物理面板下限：无论怎么叠加修正都不低于这个值。 */
    public static final double MIN_ATTACK = 0.5D;

    /** 法杖给对应学派的法术强度初始加成（+0 时 5%，+10 时 10%）。 */
    public static final double STAFF_POWER_BONUS = 0.05D;

    /** 盔甲给对应学派的法术强度初始加成（+0 时 5%，+10 时 10%）。 */
    public static final double ARMOR_POWER_BONUS = 0.05D;

    /** 盔甲给对应学派的法术抗性初始加成（+0 时 5%，+10 时 10%）。 */
    public static final double ARMOR_RESIST_BONUS = 0.05D;

    /** 有独立「<流派>_spell_power」属性的铁魔法本体学派。 */
    private static final Set<String> ISS_SCHOOLS = Set.of(
            "fire", "ice", "lightning", "holy", "ender", "blood", "evocation", "nature", "eldritch");

    /** lhmr 的「远程攻击力」属性（2.3 才有，取不到就只走伤害部分）。 */
    private static final ResourceLocation RANGED_DAMAGE_ID =
            new ResourceLocation("lhweaponstrengthen", "ranged_damage");

    /** 盔甲统一用通用的法术抗性（饕魔等少数流派没有自己的抗性属性）。 */
    private static final ResourceLocation GENERIC_SPELL_RESIST =
            new ResourceLocation("irons_spellbooks", "spell_resist");

    /** 装备的四类口径。 */
    public enum Kind {
        MELEE, RANGED, STAFF, ARMOR
    }

    private TransmuteHandler() {
    }

    public static Kind kindOf(ItemStack stack) {
        if (TransmuteHelper.isStaff(stack)) {
            return Kind.STAFF;
        }
        if (stack.m_41720_() instanceof ArmorItem || stack.m_41720_() instanceof ElytraItem) {
            return Kind.ARMOR;
        }
        if (stack.m_41720_() instanceof ProjectileWeaponItem) {
            return Kind.RANGED;
        }
        return Kind.MELEE;
    }

    @SubscribeEvent
    public static void onItemAttributeModifier(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        Kind kind = kindOf(stack);
        if (kind == Kind.ARMOR) {
            // Forge 对同一件物品会按 MAINHAND/OFFHAND/HEAD/CHEST/LEGS/FEET 各触发一次事件，
            // 只在它自己的装备槽挂修正，否则 tooltip 会把「穿在头/身/腿/脚上时」四条全列出来。
            if (event.getSlotType() != LivingEntity.m_147233_(stack)) {
                return;
            }
        } else if (event.getSlotType() != EquipmentSlot.MAINHAND) {
            return;
        }

        TransmuteSchool school = TransmuteHelper.schoolOf(stack);
        if (school == null) {
            return;
        }

        // 占位流派：伤害类型还没注册（提供者 mod 没装）→ 不挂任何修正
        if (!TransmuteHelper.damageTypeExists(school)) {
            return;
        }

        double baseAttack = 1.0D + itemBonus(event);
        switch (kind) {
            case STAFF -> applyStaff(event, school, baseAttack);
            case RANGED -> applyRanged(event, school);
            case ARMOR -> applyArmor(event, school);
            default -> applyMelee(event, school, baseAttack);
        }
    }

    private static boolean isArmorSlot(EquipmentSlot slot) {
        return slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST
                || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET;
    }

    /** 近战：−攻击力/2，+（2 + 攻击力/2）属性伤害。 */
    private static void applyMelee(ItemAttributeModifierEvent event, TransmuteSchool school, double baseAttack) {
        setAttack(event, school.id(), -baseAttack * DAMAGE_PENALTY_RATIO);
        setSchoolDamage(event, school, EXTRA_BASE + baseAttack * DAMAGE_PENALTY_RATIO);
    }

    /**
     * 远程：−10% 远程攻击力，属性伤害 {@code 5 × (1 + 强化等级 / 10)}。
     *
     * <p>强化 +0 = 5，+5 = 7.5，+10 = 10。</p>
     */
    private static void applyRanged(ItemAttributeModifierEvent event, TransmuteSchool school) {
        double extra = RANGED_EXTRA * strengthenScale(event.getItemStack());
        setSchoolDamage(event, school, extra);

        Attribute ranged = ForgeRegistries.ATTRIBUTES.getValue(RANGED_DAMAGE_ID);
        if (ranged == null) {
            return;
        }
        clearOwnModifiers(event, ranged, RANGED_PENALTY_UUID);
        event.addModifier(ranged, new AttributeModifier(
                RANGED_PENALTY_UUID, "lhmr_transmute_" + school.id() + "_ranged_penalty",
                RANGED_PENALTY, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    /**
     * 法杖：物理面板压到 1（下限 0.5），给对应学派法术强度
     * {@code 5% × (1 + 强化等级 / 10)}（+10 时 10%）。
     *
     * <p>只缩放我们自己这一条修正，ISS 升级法球给的 {@code spell_power}
     * 是另一条 {@code MULTIPLY_TOTAL} 修正，互不影响。</p>
     */
    private static void applyStaff(ItemAttributeModifierEvent event, TransmuteSchool school, double baseAttack) {
        double target = Math.max(MIN_ATTACK, Math.min(STAFF_ATTACK, baseAttack));
        setAttack(event, school.id(), target - baseAttack);

        addRelative(event, spellPowerAttribute(school.id()), STAFF_POWER_UUID,
                "lhmr_transmute_" + school.id() + "_staff_power",
                STAFF_POWER_BONUS * strengthenScale(event.getItemStack()));
    }

    /**
     * 盔甲：给对应学派 {@code 5% × (1 + 强化等级 / 10)} 的法术强度，
     * 外加同比例的**通用**法术抗性（不再分学派，见 {@link #GENERIC_SPELL_RESIST}）。
     *
     * <p>四件盔甲会同时生效，所以修正的 UUID 必须按「槽位 + 流派」派生：Minecraft 的同一条属性
     * 上 UUID 相同的修正只会保留一条，用固定 UUID 的话四件里只有一件算数。</p>
     */
    private static void applyArmor(ItemAttributeModifierEvent event, TransmuteSchool school) {
        double scale = strengthenScale(event.getItemStack());
        String slot = event.getSlotType().m_20751_();

        addRelative(event, spellPowerAttribute(school.id()), uuidFor("armor_power", school.id(), slot),
                "lhmr_transmute_" + school.id() + "_armor_power",
                ARMOR_POWER_BONUS * scale);

        addRelative(event, ForgeRegistries.ATTRIBUTES.getValue(GENERIC_SPELL_RESIST),
                uuidFor("armor_resist", school.id(), slot),
                "lhmr_transmute_armor_resist",
                ARMOR_RESIST_BONUS * scale);
    }

    /** 由「用途 + 流派 + 槽位」派生一个稳定 UUID。 */
    private static UUID uuidFor(String kind, String schoolId, String slot) {
        return UUID.nameUUIDFromBytes((("lhmr_transmute:" + kind + ":" + schoolId + ":" + slot)
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    /** 本模组的加成曲线：{@code 1 + 强化等级 / 10}。 */
    private static double strengthenScale(ItemStack stack) {
        return 1.0D + strengthenLevel(stack) / 10.0D;
    }

    /** 读 {@code lh_gem.strengthen_lv}（lhmr 的强化等级）。 */
    private static int strengthenLevel(ItemStack stack) {
        if (stack == null || stack.m_41619_()) {
            return 0;
        }
        CompoundTag tag = stack.m_41737_("lh_gem");
        return tag == null ? 0 : Math.max(0, tag.m_128451_("strengthen_lv"));
    }

    /**
     * 改武器自带的攻击力修正（而不是再挂一条）。
     *
     * <p>原因：Forge 的 tooltip 是「一条 modifier 一行、每行都显示该属性的最终值」，
     * 多挂一条就会出现两行一模一样的「5.55 攻击伤害」；合并成一条后只剩一行。</p>
     */
    private static void setAttack(ItemAttributeModifierEvent event, String schoolId, double delta) {
        if (delta == 0.0D) {
            return;
        }
        AttributeModifier baseAttackModifier = findModifier(event, Attributes.f_22281_, BASE_ATTACK_DAMAGE_UUID);
        if (baseAttackModifier != null) {
            event.removeModifier(Attributes.f_22281_, baseAttackModifier);
            event.addModifier(Attributes.f_22281_, new AttributeModifier(
                    baseAttackModifier.m_22209_(), baseAttackModifier.m_22214_(),
                    baseAttackModifier.m_22218_() + delta, baseAttackModifier.m_22217_()));
        } else {
            clearOwnModifiers(event, Attributes.f_22281_, DAMAGE_PENALTY_UUID);
            event.addModifier(Attributes.f_22281_, new AttributeModifier(
                    DAMAGE_PENALTY_UUID, "lhmr_transmute_" + schoolId + "_attack",
                    delta, AttributeModifier.Operation.ADDITION));
        }
    }

    /** 挂「属性伤害」修正（近战 / 远程都走这里，数值不同）。 */
    private static void setSchoolDamage(ItemAttributeModifierEvent event, TransmuteSchool school, double extra) {
        Attribute extraAttribute = TransmuteAttributes.of(school.id()).get();
        clearOwnModifiers(event, extraAttribute, ATTRIBUTE_DAMAGE_UUID);
        event.addModifier(extraAttribute, new AttributeModifier(
                ATTRIBUTE_DAMAGE_UUID, "lhmr_transmute_" + school.attributeId(),
                extra, AttributeModifier.Operation.ADDITION));
    }

    /**
     * 按「基础值的百分比」挂修正。
     *
     * <p>属性默认值 &gt; 0 时用 {@code MULTIPLY_BASE}（+5% = 基础值 × 0.05）；
     * 默认值为 0 时 {@code MULTIPLY_BASE} 恒等于 0，改用 {@code ADDITION}（直接 +0.05）。</p>
     */
    private static void addRelative(ItemAttributeModifierEvent event, Attribute attribute,
                                    UUID uuid, String name, double fraction) {
        if (attribute == null || fraction == 0.0D) {
            return;
        }
        clearOwnModifiers(event, attribute, uuid);
        AttributeModifier.Operation operation = attribute.m_22082_() > 0.0D
                ? AttributeModifier.Operation.MULTIPLY_BASE
                : AttributeModifier.Operation.ADDITION;
        event.addModifier(attribute, new AttributeModifier(uuid, name, fraction, operation));
    }

    /** 取武器的攻击力加成（物品默认修正里所有正向 ADDITION 之和）。 */
    private static double itemBonus(ItemAttributeModifierEvent event) {
        double itemBonus = 0.0D;
        for (Map.Entry<Attribute, AttributeModifier> entry : event.getModifiers().entries()) {
            if (entry.getKey() != Attributes.f_22281_) {
                continue;
            }
            AttributeModifier modifier = entry.getValue();
            if (modifier.m_22217_() == AttributeModifier.Operation.ADDITION && modifier.m_22218_() > 0.0D) {
                itemBonus += modifier.m_22218_();
            }
        }
        return itemBonus;
    }

    /** 学派的法术强度属性；取不到（提供者 mod 没装）时退回通用 spell_power。 */
    private static Attribute spellPowerAttribute(String schoolId) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(schoolPowerId(schoolId));
        if (attribute == null) {
            attribute = ForgeRegistries.ATTRIBUTES.getValue(
                    new ResourceLocation("irons_spellbooks", "spell_power"));
        }
        return attribute;
    }

    /**
     * 学派的法术抗性属性。
     *
     * <p>各 mod 的命名不完全一致：铁魔法本体、源流、岩土、疾风、深渊、械术、辉石、律灵都用
     * {@code <学派>_magic_resist}；饕魔（{@code farmers_spell}）没有抗性属性 → 返回 null，
     * 盔甲对饕魔只加法强。</p>
     */
    private static Attribute spellResistAttribute(String schoolId) {
        ResourceLocation id = schoolResistId(schoolId);
        return id == null ? null : ForgeRegistries.ATTRIBUTES.getValue(id);
    }

    /**
     * 学派 → 法术强度属性的注册名。
     *
     * <p>九个铁魔法本体学派在 {@code irons_spellbooks}；其余八个是附属 mod 的学派，
     * 各自在自己的 mod 里注册了「<流派>法术强度」。律灵（sound）用的是
     * {@code familiarslib} 的属性 —— {@code tunes_n_tomes} 与 {@code familiarslib}
     * 都读这一条（只是显示名不同）。</p>
     */
    private static ResourceLocation schoolPowerId(String schoolId) {
        if (ISS_SCHOOLS.contains(schoolId)) {
            return new ResourceLocation("irons_spellbooks", schoolId + "_spell_power");
        }
        return switch (schoolId) {
            case "aqua" -> new ResourceLocation("traveloptics", "aqua_spell_power");
            case "geo" -> new ResourceLocation("gtbcs_geomancy_plus", "geo_spell_power");
            case "abyssal" -> new ResourceLocation("cataclysm_spellbooks", "abyssal_spell_power");
            case "technomancy" -> new ResourceLocation("cataclysm_spellbooks", "technomancy_spell_power");
            case "wind" -> new ResourceLocation("wind_spellbooks", "wind_spell_power");
            case "gluttony" -> new ResourceLocation("farmers_spell", "gluttony_spell_power");
            case "glintstone" -> new ResourceLocation("iss_elden_ring", "glintstone_spell_power");
            case "sound" -> new ResourceLocation("familiarslib", "sound_spell_power");
            default -> new ResourceLocation("irons_spellbooks", "spell_power");
        };
    }

    /** 学派 → 法术抗性属性的注册名（{@code null} = 该学派没有抗性属性）。 */
    private static ResourceLocation schoolResistId(String schoolId) {
        if (ISS_SCHOOLS.contains(schoolId)) {
            return new ResourceLocation("irons_spellbooks", schoolId + "_magic_resist");
        }
        return switch (schoolId) {
            case "aqua" -> new ResourceLocation("traveloptics", "aqua_magic_resist");
            case "geo" -> new ResourceLocation("gtbcs_geomancy_plus", "geo_magic_resist");
            case "abyssal" -> new ResourceLocation("cataclysm_spellbooks", "abyssal_magic_resist");
            case "technomancy" -> new ResourceLocation("cataclysm_spellbooks", "technomancy_magic_resist");
            case "wind" -> new ResourceLocation("wind_spellbooks", "wind_magic_resist");
            case "glintstone" -> new ResourceLocation("iss_elden_ring", "glintstone_magic_resist");
            case "sound" -> new ResourceLocation("familiarslib", "sound_magic_resist");
            // farmers_spell 没有 gluttony 抗性属性
            default -> null;
        };
    }

    private static AttributeModifier findModifier(ItemAttributeModifierEvent event, Attribute attribute, UUID uuid) {
        for (AttributeModifier modifier : event.getModifiers().get(attribute)) {
            if (uuid.equals(modifier.m_22209_())) {
                return modifier;
            }
        }
        return null;
    }

    /**
     * 防止同一个修正被重复挂上（事件可能对同一物品触发多次，重复会让 tooltip 出现多行同样的数值）。
     */
    private static void clearOwnModifiers(ItemAttributeModifierEvent event, Attribute attribute, UUID uuid) {
        java.util.List<AttributeModifier> stale = new java.util.ArrayList<>();
        for (AttributeModifier modifier : event.getModifiers().get(attribute)) {
            if (uuid.equals(modifier.m_22209_())) {
                stale.add(modifier);
            }
        }
        for (AttributeModifier modifier : stale) {
            event.removeModifier(attribute, modifier);
        }
    }
}
