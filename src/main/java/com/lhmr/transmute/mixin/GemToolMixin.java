package com.lhmr.transmute.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.lhmr.transmute.TransmuteHelper;

import net.minecraft.world.item.ItemStack;

/**
 * 唯一需要改 lhmr 的地方：让它认得我们的「流派标志物」是宝石（v2.0.0：按物品表泛化）。
 * GemTool.getGemType 是静态方法，返回 String；我们只在它返回 null 时补值，
 * 因此完全不干扰原有 11 种质变石。
 */
@Mixin(targets = "dev.lhkongyu.lhmiracleroad.tool.GemTool")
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
}
