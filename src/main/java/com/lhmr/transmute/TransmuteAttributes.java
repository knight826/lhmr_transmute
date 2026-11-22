package com.lhmr.transmute;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 本模组自己的「流派属性伤害」属性（v2.0.0：每个流派一条）。
 *
 * <p>名字就是 tooltip 里显示的那一行（例如「炽焰属性伤害」）。
 * 武器上挂多少，命中时就额外打多少——不碰 lhmr 原生的 *属性伤害 体系。</p>
 */
public final class TransmuteAttributes {

    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, LhmrTransmute.MODID);

    private static final Map<String, RegistryObject<Attribute>> BY_SCHOOL = new LinkedHashMap<>();

    static {
        for (TransmuteSchool school : TransmuteSchool.ALL.values()) {
            String key = school.attributeLangKey();
            BY_SCHOOL.put(school.id(), ATTRIBUTES.register(
                    school.attributeId(),
                    () -> new RangedAttribute(key, 0.0D, 0.0D, 1024.0D).m_22084_(true)));
        }
    }

    private TransmuteAttributes() {
    }

    public static RegistryObject<Attribute> of(String schoolId) {
        return BY_SCHOOL.get(schoolId);
    }

    public static Collection<RegistryObject<Attribute>> all() {
        return BY_SCHOOL.values();
    }

    /** 兼容旧名字（炽焰）。 */
    public static RegistryObject<Attribute> fire() {
        return BY_SCHOOL.get("fire");
    }
}
