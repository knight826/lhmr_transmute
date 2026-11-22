package com.lhmr.transmute;

import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.RegistryObject;

/**
 * 模组事件总线上的监听（IModBusEvent）。
 *
 * <p>单独成类的原因：Forge 会校验「注册到模组总线的类里，所有 @SubscribeEvent 方法的参数
 * 必须是 IModBusEvent 的子类型」，只要混进一个游戏总线事件（例如 ServerStartedEvent），
 * 整个类注册就会抛 IllegalArgumentException，模组直接进入 ERROR 状态。</p>
 */
public final class ModEvents {

    private ModEvents() {
    }

    /** 把我们自己的属性挂到玩家属性表上，否则 getAttributeValue 会抛 "Can't find attribute"。 */
    @SubscribeEvent
    public static void onEntityAttributeModification(EntityAttributeModificationEvent event) {
        for (RegistryObject<net.minecraft.world.entity.ai.attributes.Attribute> attribute
                : TransmuteAttributes.all()) {
            event.add(EntityType.f_20532_, attribute.get());
        }
    }
}
