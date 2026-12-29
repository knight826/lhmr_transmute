package com.lhmr.transmute.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.lhmr.transmute.TransmuteHelper;
import com.lhmr.transmute.TransmuteSchool;

import dev.lhkongyu.lhweaponstrengthen.items.gem.AttributeGem;
import dev.lhkongyu.lhweaponstrengthen.tool.GemTool;
import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * LHWS（lhmr 3.0 拆分出的武器强化模组）的 {@code AttributeGem.attributeStrengthen} 开头对法杖直接返回空，
 * 使强化台放行后的法杖/盔甲质变无法写入 {@code lh_gem.type}。
 * 这里仅当底装备是法杖且石头是本模组的 {@code spell_*} 时，复刻写入逻辑。
 */
@Mixin(AttributeGem.class)
public abstract class AttributeGemMixin {

    @Inject(
            method = "attributeStrengthen(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"),
            require = 0,
            cancellable = true)
    private static void lhmr_transmute$allowStaffTransmute(ItemStack base, ItemStack gem, CallbackInfoReturnable<ItemStack> cir) {
        if (base == null || base.m_41619_() || gem == null || gem.m_41619_()) {
            return;
        }
        if (GemTool.hasFixedInfusion(base)) {
            return;
        }
        if (!LHWeaponStrengthenTool.itemIsMagicStaff(base) && !TransmuteHelper.isStaff(base)) {
            return;
        }
        CompoundTag tag = base.m_41737_("lh_gem");
        String gemId = lhmr_transmute$itemId(gem);
        if ("lhweaponstrengthen:whetstone".equals(gemId) && tag != null && tag.m_128441_("type")) {
            ItemStack out = base.m_41777_();
            out.m_41698_("lh_gem").m_128473_("type");
            cir.setReturnValue(out);
            return;
        }
        String type = GemTool.getGemType(gem);
        if (type == null || TransmuteSchool.byType(type) == null) {
            return;
        }
        ItemStack out = base.m_41777_();
        out.m_41698_("lh_gem").m_128359_("type", type);
        cir.setReturnValue(out);
    }

    private static String lhmr_transmute$itemId(ItemStack stack) {
        try {
            var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.m_41720_());
            return id == null ? "" : id.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }
}
