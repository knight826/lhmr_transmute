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
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 强化台规则扩展（v3.2.6-test5）。
 *
 * <p>1. 三档重锤需求：质变石 1 档铁 / 2 档下界合金 / 3 档远古（2、3 档靠原版标签规则，
 * 1 档由本 mixin 放行铁锤）；强化石按种类校验锤子档位。</p>
 *
 * <p>2. 质变对象放行：lhmr 2.3 的质变分支只认 {@code itemIsWeaponsAll}（近战 + 弓弩），
 * 法杖与盔甲会被判「不可质变」。这里改成「原判定 || 我们的质变石」，于是：</p>
 * <ul>
 *   <li>法杖 + 我们的质变石 → 放行；法杖 + lhmr 原版质变石 → 仍按不可质变拦截（文案由客户端 mixin 替换）；</li>
 *   <li>盔甲 + 我们的质变石 → 放行；盔甲 + 原版质变石 → 拦截；</li>
 *   <li>砥石始终放行（用来清除质变）。</li>
 * </ul>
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

    /** lhmr 原版 10 种质变类型（`GemTool.getGemType` 的返回值）。 */
    private static final java.util.Set<String> NATIVE_GEM_TYPES = java.util.Set.of(
            "flame", "lightning", "dark", "blood", "poison", "ice", "holy", "soul", "heavy", "sharp");

    private static final net.minecraft.tags.TagKey<Item> MAGIC_STAFF_TAG =
            net.minecraft.tags.TagKey.m_203882_(net.minecraft.core.registries.Registries.f_256913_,
                    new ResourceLocation("lhmiracleroad", "magic_staff"));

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

    private Container lhmr_transmute$result() {
        try {
            return F_RESULT == null ? null : (Container) F_RESULT.get(this);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 法杖：lhmr 的标签 ∪ ISS 的标签 ∪ ISS {@code StaffItem} 子类（见 {@link TransmuteHelper#isStaff}）。 */
    private static boolean lhmr_transmute$isMagicStaff(ItemStack stack) {
        try {
            return TransmuteHelper.isStaff(stack);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 盔甲（与 lhmr 的 `itemIsArmors` 同口径：盔甲 + 鞘翅）。 */
    private static boolean lhmr_transmute$isArmor(ItemStack stack) {
        if (stack.m_41619_()) {
            return false;
        }
        Item item = stack.m_41720_();
        return item instanceof ArmorItem || item instanceof ElytraItem;
    }

    /** 这是不是一枚「lhmr 原版」质变石。 */
    private static boolean lhmr_transmute$isNativeGem(ItemStack gem) {
        String type;
        try {
            type = dev.lhkongyu.lhmiracleroad.tool.GemTool.getGemType(gem);
        } catch (Throwable ignored) {
            return false;
        }
        return type != null && NATIVE_GEM_TYPES.contains(type);
    }

    /** 这是我们自己的质变石（`spell_*` 类型，由 GemToolMixin 生成）。 */
    private static boolean lhmr_transmute$isOurs(ItemStack gem) {
        return !gem.m_41619_() && TransmuteSchool.byType(TransmuteHelper.typeForItem(gem)) != null;
    }

    /** 砥石：永远放行，用来清除质变。 */
    private static boolean lhmr_transmute$isWhetstone(ItemStack gem) {
        return !gem.m_41619_() && "lhmiracleroad:whetstone".equals(lhmr_transmute$itemId(gem));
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
            case "lhmiracleroad:meteoric_iron_big_fragment", "lhmiracleroad:meteoric_iron_gravel" -> 2;
            case "lhmiracleroad:meteoric_iron_block", "lhmiracleroad:meteoric_iron_gem",
                 "lhmiracleroad:meteorite_disk", "lhmiracleroad:meteorite_core" -> 3;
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

    /**
     * 质变对象放行（v3.2.6-test5）。
     *
     * <p>lhmr 2.3 把法杖加进了「能放进强化台」的判定（{@code itemIsWeaponsAndEquipmentAll}
     * 里 {@code || itemIsMagicStaff}），但质变这条分支仍走 {@code itemIsWeaponsAll}
     * （只认近战 + 弓弩），于是法杖/盔甲放上质变石就报「不可质变」。</p>
     *
     * <p>这里把质变分支的判定改成「原判定 || （是法杖或盔甲 且 石头是我们的 或 砥石）」。
     * 原版质变石对法杖/盔甲不透传 → 走 lhmr 自己的 {@code NOT_METAMORPHOSIS}。</p>
     */
    @Redirect(
            method = "m_6640_",
            require = 0,
            at = @At(value = "INVOKE",
                    target = "Ldev/lhkongyu/lhmiracleroad/tool/LHMiracleRoadTool;itemIsWeaponsAll(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean lhmr_transmute$allowStaffAndArmorMetamorphosis(ItemStack stack) {
        if (dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool.itemIsWeaponsAll(stack)) {
            return true;
        }
        Container input = this.lhmr_transmute$input();
        if (input == null) {
            return false;
        }
        ItemStack gem = input.m_8020_(1);
        if (!lhmr_transmute$isOurs(gem) && !lhmr_transmute$isWhetstone(gem)) {
            return false;
        }
        return lhmr_transmute$isMagicStaff(stack) || lhmr_transmute$isArmor(stack);
    }

    /**
     * lhmr 2.8（以及源码 2.7.1）把质变分支的对象判定换成
     * {@code canInfuseWeapon}（排除法杖、仅近战/远程）。
     * 旧的 {@code itemIsWeaponsAll} redirect 不再命中，这里补同语义的放行。
     */
    @Redirect(
            method = "m_6640_",
            require = 0,
            at = @At(value = "INVOKE",
                    target = "Ldev/lhkongyu/lhmiracleroad/tool/LHMiracleRoadTool;canInfuseWeapon(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean lhmr_transmute$allowStaffAndArmorMetamorphosisV28(ItemStack stack) {
        if (dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool.canInfuseWeapon(stack)) {
            return true;
        }
        Container input = this.lhmr_transmute$input();
        if (input == null) {
            return false;
        }
        ItemStack gem = input.m_8020_(1);
        if (!lhmr_transmute$isOurs(gem) && !lhmr_transmute$isWhetstone(gem)) {
            return false;
        }
        return lhmr_transmute$isMagicStaff(stack) || lhmr_transmute$isArmor(stack);
    }
}
