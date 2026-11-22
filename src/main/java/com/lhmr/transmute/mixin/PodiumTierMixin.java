package com.lhmr.transmute.mixin;

import java.lang.reflect.Field;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.lhmr.transmute.TransmuteHelper;
import com.lhmr.transmute.TransmuteSchool;

import dev.lhkongyu.lhmiracleroad.client.screen.weaponPodium.WeaponPodiumError;
import dev.lhkongyu.lhmiracleroad.client.screen.weaponPodium.WeaponPodiumMenu;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 三档重锤需求（v2.2.6）。
 *
 * <p>质变石：1 档铁 / 2 档下界合金 / 3 档远古（2、3 档靠原版标签规则，
 * 1 档由本 mixin 放行铁锤）。强化石：按种类校验锤子档位。</p>
 *
 * <p>父类的输入槽/结果槽是 protected 字段，直接 {@code @Shadow} 继承字段不被
 * Mixin 支持（v2.2.4 的崩溃原因），这里改用反射读取，并按类型兜底。</p>
 */
@Mixin(WeaponPodiumMenu.class)
public abstract class PodiumTierMixin {

    private static final Field F_INPUT = lhmr_transmute$find(ItemCombinerMenu.class, "f_39769_", Container.class, 0);
    private static final Field F_RESULT = lhmr_transmute$find(ItemCombinerMenu.class, "f_39768_", Container.class, 1);
    private static final Field F_ERROR = lhmr_transmute$findDeclared(WeaponPodiumMenu.class, "error");

    /** 1 档宝石（原版 7 个）。我们的 1 档流派另按 {@link TransmuteSchool#tier()} 判定。 */
    private static final java.util.Set<String> TIER_ONE_GEMS = java.util.Set.of(
            "lhmiracleroad:flame_gem",
            "lhmiracleroad:ice_gem",
            "lhmiracleroad:poison_gem",
            "lhmiracleroad:blood_gem",
            "lhmiracleroad:sharp_gem",
            "lhmiracleroad:heavy_gem",
            "lhmiracleroad:whetstone");

    private static Field lhmr_transmute$findDeclared(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 先按名字找，找不到再按类型找第 n 个（防止映射差异）。 */
    private static Field lhmr_transmute$find(Class<?> owner, String name, Class<?> type, int nth) {
        Field byName = lhmr_transmute$findDeclared(owner, name);
        if (byName != null && type.isAssignableFrom(byName.getType())) {
            return byName;
        }
        int seen = 0;
        for (Field f : owner.getDeclaredFields()) {
            if (type.isAssignableFrom(f.getType())) {
                if (seen++ == nth) {
                    f.setAccessible(true);
                    return f;
                }
            }
        }
        return null;
    }

    private Container lhmr_transmute$input() {
        try {
            return F_INPUT == null ? null : (Container) F_INPUT.get(this);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String lhmr_transmute$itemId(ItemStack stack) {
        if (stack.m_41619_()) {
            return "";
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.m_41720_());
        return id == null ? "" : id.toString();
    }

    private static int lhmr_transmute$hammerTier(ItemStack hammer) {
        return switch (lhmr_transmute$itemId(hammer)) {
            case "lhmiracleroad:hammer_iron" -> 1;
            case "lhmiracleroad:hammer_netherite" -> 2;
            case "lhmiracleroad:hammer_ancient" -> 3;
            default -> 0;
        };
    }

    private static int lhmr_transmute$strengthenTier(ItemStack gem) {
        return switch (lhmr_transmute$itemId(gem)) {
            case "lhmiracleroad:meteoric_iron_fragment" -> 1;
            case "lhmiracleroad:meteoric_iron_big_fragment" -> 2;
            case "lhmiracleroad:meteoric_iron_block", "lhmiracleroad:meteorite_disk" -> 3;
            default -> 0;
        };
    }

    /**
     * 这枚宝石要求几档重锤（1 铁 / 2 下界合金 / 3 远古，0 = 不限制）。
     *
     * <p>两种模式：</p>
     * <ul>
     *   <li>配置关闭（默认，lhmr 原版规则）：原版质变石按原生等级，
     *       本模组新增的质变石一律视为「高级质变石」→ 远古；强化石不限制。</li>
     *   <li>配置开启：本模组的三档分配，强化石也按等级分级。</li>
     * </ul>
     */
    private static int lhmr_transmute$requiredTier(ItemStack gem) {
        boolean tiers = com.lhmr.transmute.config.TransmuteConfig.gemTiers();
        TransmuteSchool school = TransmuteSchool.byType(TransmuteHelper.typeForItem(gem));
        if (school != null) {
            return tiers ? school.tier() : 3;
        }
        int strengthen = lhmr_transmute$strengthenTier(gem);
        if (strengthen > 0) {
            return tiers ? strengthen : 0;
        }
        return switch (lhmr_transmute$itemId(gem)) {
            case "lhmiracleroad:flame_gem", "lhmiracleroad:ice_gem", "lhmiracleroad:poison_gem",
                 "lhmiracleroad:blood_gem", "lhmiracleroad:sharp_gem", "lhmiracleroad:heavy_gem",
                 "lhmiracleroad:whetstone" -> tiers ? 1 : 2;
            case "lhmiracleroad:lightning_gem", "lhmiracleroad:dark_gem" -> tiers ? 2 : 3;
            case "lhmiracleroad:holy_gem", "lhmiracleroad:soul_gem" -> 3;
            default -> 0;
        };
    }

    @Inject(method = "m_6640_", at = @At("HEAD"), cancellable = true)
    private void lhmr_transmute$enforceHammerTier(CallbackInfo ci) {
        Container input = this.lhmr_transmute$input();
        if (input == null) {
            return;
        }
        ItemStack weapon = input.m_8020_(0);
        ItemStack gem = input.m_8020_(1);
        ItemStack hammer = input.m_8020_(2);
        if (weapon.m_41619_() || gem.m_41619_() || hammer.m_41619_()) {
            return;
        }
        TransmuteSchool school = TransmuteSchool.byType(TransmuteHelper.typeForItem(gem));
        int need = lhmr_transmute$requiredTier(gem);
        if (need <= 0) {
            return;
        }
        if (lhmr_transmute$hammerTier(hammer) < need) {
            try {
                if (F_ERROR != null) {
                    F_ERROR.set(this, WeaponPodiumError.HAMMER_LEVEL_LOW);
                }
                if (F_RESULT != null) {
                    ((Container) F_RESULT.get(this)).m_6211_();
                }
            } catch (Throwable ignored) {
                // 反射失败也不影响拦截本身
            }
            ci.cancel();
        }
    }

    /** 1 档：让「宝石 + 铁锤」不再被判为锤等级不足。 */
    @Redirect(
            method = "m_6640_",
            require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_150930_(Lnet/minecraft/world/item/Item;)Z"))
    private boolean lhmr_transmute$allowIronHammerForTierOne(ItemStack stack, Item item) {
        boolean matches = stack.m_150930_(item);
        if (!matches) {
            return false;
        }
        if (!lhmr_transmute$itemId(stack).equals("lhmiracleroad:hammer_iron")) {
            return true;
        }
        // 配置关闭时保持 lhmr 原版规则：铁重锤一律「锤等级不足」
        if (!com.lhmr.transmute.config.TransmuteConfig.gemTiers()) {
            return true;
        }
        Container input = this.lhmr_transmute$input();
        if (input == null) {
            return true;
        }
        ItemStack gem = input.m_8020_(1);
        if (gem.m_41619_()) {
            return true;
        }
        if (TIER_ONE_GEMS.contains(lhmr_transmute$itemId(gem))) {
            return false;
        }
        TransmuteSchool school = TransmuteSchool.byType(TransmuteHelper.typeForItem(gem));
        return !(school != null && school.tier() == 1);
    }
}
