package com.lhmr.transmute.mixin.client;

import java.lang.reflect.Field;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.lhmr.transmute.TransmuteHelper;

import dev.lhkongyu.lhweaponstrengthen.client.screen.weaponPodium.WeaponPodiumMenu;
import dev.lhkongyu.lhweaponstrengthen.client.screen.weaponPodium.WeaponPodiumScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 强化台错误文案（v3.2.6-test5）。
 *
 * <p>lhmr 对所有「不能质变」的情况都复用同一个 lang 键
 * {@code tooltip.lhweaponstrengthen.weapon_podium.not_metamorphosis}。当台上是法杖或盔甲时，
 * 这个文案会误导成「这件装备不能质变」，所以这里把它换成
 * 「此物品不适用这项质变」（{@code lhmr_transmute.podium.not_applicable}，中英各一份）。</p>
 *
 * <p>只重定向渲染时的 {@code Component.translatable(String)} 调用，不改 lhmr 的资源；
 * 语言由本模组自己的 lang 文件提供。</p>
 */
@Mixin(WeaponPodiumScreen.class)
public abstract class WeaponPodiumTextMixin {

    private static final String ORIGINAL = "tooltip.lhweaponstrengthen.weapon_podium.not_metamorphosis";
    private static final String REPLACEMENT = "lhmr_transmute.podium.not_applicable";

    private static final Field F_MENU = lhmr_transmute$findMenu();

    @Redirect(
            method = "m_280003_",
            require = 0,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/Component;m_237115_(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent lhmr_transmute$rewriteNotMetamorphosis(String key) {
        if (ORIGINAL.equals(key) && lhmr_transmute$limitedOnPodium()) {
            return Component.m_237115_(REPLACEMENT);
        }
        return Component.m_237115_(key);
    }

    /** 台上第一个槽是不是「只能接受本模组质变石」的装备（法杖 / 盔甲）。 */
    private boolean lhmr_transmute$limitedOnPodium() {
        try {
            if (F_MENU == null) {
                return false;
            }
            Object menu = F_MENU.get(this);
            if (!(menu instanceof WeaponPodiumMenu podium)) {
                return false;
            }
            ItemStack item = podium.m_38853_(0).m_7993_();
            if (item.m_41619_()) {
                return false;
            }
            if (TransmuteHelper.isStaff(item)) {
                return true;
            }
            Item raw = item.m_41720_();
            return raw instanceof ArmorItem || raw instanceof ElytraItem;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Field lhmr_transmute$findMenu() {
        for (Class<?> c = AbstractContainerScreen.class; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField("f_97732_");
                f.setAccessible(true);
                return f;
            } catch (Throwable ignored) {
                // 继续往上找
            }
        }
        return null;
    }
}
