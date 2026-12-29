package com.lhmr.transmute.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.lhmr.transmute.TransmuteHelper;
import com.lhmr.transmute.TransmuteSchool;

import net.minecraft.world.item.ItemStack;

/**
 * 唯一需要改 lhmr 的地方：让它认得我们的「流派标志物」是宝石（v2.0.0：按物品表泛化）。
 * GemTool.getGemType 是静态方法，返回 String；我们只在它返回 null 时补值，
 * 因此完全不干扰原有 11 种质变石。
 */
@Mixin(targets = "dev.lhkongyu.lhweaponstrengthen.tool.GemTool")
public abstract class GemToolMixin {

    @Inject(
            method = "getGemType(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/String;",
            at = @At("RETURN"),
            cancellable = true)
    private static void lhmr_transmute$recognizeSchools(ItemStack stack, CallbackInfoReturnable<String> cir) {
        if (cir.getReturnValue() != null) {
            return;
        }
        String type = TransmuteHelper.typeForItem(stack);
        if (type != null) {
            cir.setReturnValue(type);
        }
    }

    /**
     * LHWS 起 {@code getInfusion} 对法杖固定返回空串，导致我们放行质变的法杖
     * 读不到自己的流派：描边、弹射物拖尾、砥石清除（createStoneResult 的
     * removableInfusion 判定）都会失效。这里仅在自己的 {@code spell_*} 流派上补回。
     */
    @Inject(
            method = "getInfusion(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/String;",
            at = @At("RETURN"),
            require = 0,
            cancellable = true)
    private static void lhmr_transmute$restoreStaffInfusion(ItemStack stack, CallbackInfoReturnable<String> cir) {
        String ret = cir.getReturnValue();
        if (ret != null && !ret.isEmpty()) {
            return;
        }
        if (TransmuteSchool.byType(TransmuteHelper.getGemType(stack)) != null) {
            cir.setReturnValue(TransmuteHelper.getGemType(stack));
        }
    }
}
