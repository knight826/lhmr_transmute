package com.lhmr.transmute.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.lhmr.transmute.TransmuteHelper;

import dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool;
import net.minecraft.world.item.ItemStack;

/**
 * 放宽强化台第 0 槽的「可放入」判定。
 *
 * <p>lhmr 的 {@code itemIsWeaponsAndEquipmentAll} 只通过
 * {@code WeaponTypeConfig}（{@code config/lhweaponstrengthen/strengthen/weapon_types.json}）
 * 认 6 把 ISS 法杖，别的 mod 的法杖（traveloptics 的 {@code GeoStaffItem}、
 * 艾尔登法环的 {@code AstrologerStaffItem} 等）判定为不合格，根本放不进台面。</p>
 *
 * <p>这里在返回 false 时补一次 {@link TransmuteHelper#isStaff}：标签、或 ISS
 * {@code StaffItem} 子类都算。</p>
 */
@Mixin(LHWeaponStrengthenTool.class)
public abstract class ToolGateMixin {

    @Inject(method = "itemIsWeaponsAndEquipmentAll(Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At("RETURN"), require = 0, cancellable = true)
    private static void lhmr_transmute$allowAnyStaff(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            return;
        }
        try {
            if (TransmuteHelper.isStaff(stack)) {
                cir.setReturnValue(true);
            }
        } catch (Throwable ignored) {
            // 拿不到 StaffItem（没装 ISS）就维持 lhmr 原本的判定
        }
    }
}
