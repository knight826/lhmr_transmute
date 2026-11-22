package com.lhmr.transmute;

import java.util.Map;
import java.util.UUID;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * 质变给武器挂的两条修正（按 lhmr 原生质变的量级）：
 *
 * <pre>
 *   1. lhmr_transmute:spell_&lt;流派&gt;_attribute_damage +Y —— 我们自己的属性，
 *      tooltip 显示为「+Y XX属性伤害」；命中时由 {@link TransmuteCombat} 结算。
 *      数值 = 2 + 武器最终攻击力 / 2        （原生火焰宝石同款公式）
 *   2. ATTACK_DAMAGE −武器最终攻击力 / 2   —— 武器本体伤害减半。
 * </pre>
 *
 * <p>两条都用 ADDITION，与 lhmr 自身 10 种质变的算法保持一致（不是按比例乘）。</p>
 */
public final class TransmuteHandler {

    /** 攻击力削减用的固定 UUID（每个物品同时只有一个质变，故各流派共用即可）。 */
    private static final UUID DAMAGE_PENALTY_UUID = UUID.fromString("2f6a7c31-9d84-4b16-8f2e-5c0d3a7b91e4");

    /** 原版武器自带的那条攻击力修正（Item.BASE_ATTACK_DAMAGE_UUID，protected 访问不到，直接写死）。 */
    private static final UUID BASE_ATTACK_DAMAGE_UUID =
            UUID.fromString("cb3f55d3-645c-4f38-a497-9c13a33db5cf");

    /** 属性伤害用的固定 UUID。 */
    private static final UUID ATTRIBUTE_DAMAGE_UUID = UUID.fromString("8c41d0e2-6b57-4f39-9a1d-3e7b2c5d84f6");

    /** 武器本体伤害的削减比例（相对武器最终攻击力）。 */
    public static final double DAMAGE_PENALTY_RATIO = 0.50D;

    /** 属性伤害的固定起步值（对应原生火焰宝石的「+2」）。 */
    public static final double EXTRA_BASE = 2.0D;

    private TransmuteHandler() {
    }

    @SubscribeEvent
    public static void onItemAttributeModifier(ItemAttributeModifierEvent event) {
        if (event.getSlotType() != EquipmentSlot.MAINHAND) {
            return;
        }
        ItemStack stack = event.getItemStack();
        TransmuteSchool school = TransmuteHelper.schoolOf(stack);
        if (school == null) {
            return;
        }

        // 占位流派：伤害类型还没注册（提供者 mod 没装）→ 不扣攻击力、也不加属性伤害
        if (!TransmuteHelper.damageTypeExists(school)) {
            return;
        }

        // 武器自身的攻击力加成（物品默认修正里所有正向 ADDITION 之和）
        double itemBonus = 0.0D;
        for (Map.Entry<net.minecraft.world.entity.ai.attributes.Attribute, AttributeModifier> entry
                : event.getModifiers().entries()) {
            if (entry.getKey() != Attributes.f_22281_) {
                continue;
            }
            AttributeModifier modifier = entry.getValue();
            if (modifier.m_22217_() == AttributeModifier.Operation.ADDITION && modifier.m_22218_() > 0.0D) {
                itemBonus += modifier.m_22218_();
            }
        }

        // 玩家基础攻击力是 1.0，物品加成叠在它上面 —— 与 lhmr 的 d6 = 1.0 + Σ修正 一致
        double baseAttack = 1.0D + itemBonus;

        // 本体伤害 −base/2
        //
        // 注意：这里不新增一条 ATTACK_DAMAGE 修正，而是直接改写武器自带的那一条
        // （UUID = Item.BASE_ATTACK_DAMAGE_UUID）。原因：Forge 的 tooltip 是「一条
        // modifier 一行、每行都显示该属性的最终值」，多挂一条就会出现两行一模一样
        // 的「5.55 攻击伤害」；合并成一条后只剩一行，数值也仍然是减半后的。
        double penalty = -baseAttack * DAMAGE_PENALTY_RATIO;
        AttributeModifier baseAttackModifier = findModifier(event, Attributes.f_22281_,
                BASE_ATTACK_DAMAGE_UUID);
        if (baseAttackModifier != null) {
            event.removeModifier(Attributes.f_22281_, baseAttackModifier);
            event.addModifier(Attributes.f_22281_, new AttributeModifier(
                    baseAttackModifier.m_22209_(), baseAttackModifier.m_22214_(),
                    baseAttackModifier.m_22218_() + penalty, baseAttackModifier.m_22217_()));
        } else {
            clearOwnModifiers(event, Attributes.f_22281_, DAMAGE_PENALTY_UUID);
            event.addModifier(Attributes.f_22281_, new AttributeModifier(
                    DAMAGE_PENALTY_UUID, "lhmr_transmute_" + school.id() + "_penalty",
                    penalty, AttributeModifier.Operation.ADDITION));
        }

        // 属性伤害 = 2 + base/2
        double extra = EXTRA_BASE + baseAttack * DAMAGE_PENALTY_RATIO;
        net.minecraft.world.entity.ai.attributes.Attribute extraAttribute =
                TransmuteAttributes.of(school.id()).get();
        clearOwnModifiers(event, extraAttribute, ATTRIBUTE_DAMAGE_UUID);
        event.addModifier(extraAttribute, new AttributeModifier(
                ATTRIBUTE_DAMAGE_UUID, "lhmr_transmute_" + school.attributeId(),
                extra, AttributeModifier.Operation.ADDITION));
    }

    private static AttributeModifier findModifier(ItemAttributeModifierEvent event,
                                                  net.minecraft.world.entity.ai.attributes.Attribute attribute,
                                                  UUID uuid) {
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
    private static void clearOwnModifiers(ItemAttributeModifierEvent event,
                                          net.minecraft.world.entity.ai.attributes.Attribute attribute,
                                          UUID uuid) {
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
