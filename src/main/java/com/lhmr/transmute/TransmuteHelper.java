package com.lhmr.transmute;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.minecraftforge.registries.ForgeRegistries;

/** 只读工具：判断武器带的是哪个流派质变、某个物品是哪个流派的触发物。 */
public final class TransmuteHelper {

    private static final Map<String, Boolean> DAMAGE_TYPE_CACHE = new ConcurrentHashMap<>();

    /** LHWS（原 lhmr 武器强化模块）的法杖表标签。 */
    private static final TagKey<Item> LHMR_MAGIC_STAFF =
            TagKey.m_203882_(Registries.f_256913_, new ResourceLocation("lhweaponstrengthen", "magic_staff"));

    /** ISS 的法杖标签，附属 mod 一般会把自家法杖并进来。 */
    private static final TagKey<Item> ISS_STAFF =
            TagKey.m_203882_(Registries.f_256913_, new ResourceLocation("irons_spellbooks", "staff"));

    private TransmuteHelper() {
    }

    /**
     * 是否法杖。
     *
     * <p>LHWS 只认 {@code config/lhweaponstrengthen/strengthen/weapon_types.json} 里的
     * {@code magic_staff} 列表（默认 6 把 ISS 法杖），别的 mod 的法杖进不了强化台。
     * 这里放宽成四选一：lhmr 的 {@code #magic_staff} 标签、ISS 的 {@code #staff} 标签、
     * ISS 的 {@code StaffItem}（traveloptics / 艾尔登法环等继承它），
     * 以及 ISS 的 {@code CastingItem}（farmers_spell 的鸢味长叉 / 樱木长勺直接继承它，不是 StaffItem）。</p>
     */
    public static boolean isStaff(ItemStack stack) {
        if (stack == null || stack.m_41619_()) {
            return false;
        }
        try {
            if (dev.lhkongyu.lhweaponstrengthen.tool.LHWeaponStrengthenTool.itemIsMagicStaff(stack)) {
                return true;
            }
        } catch (Throwable ignored) {
            // 配置尚未加载时退回下面的标签/类型判断
        }
        if (stack.m_204117_(LHMR_MAGIC_STAFF) || stack.m_204117_(ISS_STAFF)) {
            return true;
        }
        try {
            var item = stack.m_41720_();
            return item instanceof io.redspace.ironsspellbooks.item.weapons.StaffItem
                    || item instanceof io.redspace.ironsspellbooks.item.CastingItem;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 读取 lh_gem.type，没有则返回空串（与 lhmr 自己的读法一致）。 */
    public static String getGemType(ItemStack stack) {
        if (stack == null || stack.m_41619_()) {
            return "";
        }
        CompoundTag tag = stack.m_41737_("lh_gem");
        return tag == null ? "" : tag.m_128461_("type");
    }

    /** 武器上的质变 → 流派定义；不是我们的质变则返回 null。 */
    public static TransmuteSchool schoolOf(ItemStack stack) {
        return TransmuteSchool.byType(getGemType(stack));
    }

    /**
     * 触发物 → 质变类型（{@code spell_fire} 之类）。
     *
     * <p>只认「物品 id / 物品标签与该流派登记的标志物相同」，因此不会误伤 lhmr 原有的 11 种宝石。
     * 标志物写成 {@code #namespace:path} 时按物品标签匹配（辉石就是一组标签）。</p>
     */
    public static String typeForItem(ItemStack stack) {
        if (stack == null || stack.m_41619_()) {
            return null;
        }
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.m_41720_());
        if (key == null) {
            return null;
        }
        String id = key.toString();
        for (TransmuteSchool school : TransmuteSchool.ALL.values()) {
            if (school.gemIsTag()) {
                try {
                    ResourceLocation tagId = new ResourceLocation(school.gemItem().substring(1));
                    if (stack.m_204117_(TagKey.m_203882_(Registries.f_256913_, tagId))) {
                        return school.type();
                    }
                } catch (Throwable ignored) {
                    // 标签名写错时忽略，不影响其它流派
                }
            } else if (school.gemItem().equals(id)) {
                return school.type();
            }
        }
        return null;
    }

    /** 自检用：某个物品是否在给定的物品标签里。 */
    public static boolean inTag(Item item, String tagId) {
        try {
            return new ItemStack(item).m_204117_(TagKey.m_203882_(Registries.f_256913_, new ResourceLocation(tagId)));
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 该流派的伤害类型是否已经注册（占位流派 = 提供者 mod 没装时为 false）。
     *
     * <p>用来避免「武器被扣了 50% 攻击力、却没有附加伤害」这种纯负收益，结果按流派缓存一次。</p>
     */
    public static boolean damageTypeExists(TransmuteSchool school) {
        Boolean cached = DAMAGE_TYPE_CACHE.get(school.id());
        if (cached != null) {
            return cached;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return true; // 还没进世界：按存在处理，别让 tooltip 闪
        }
        boolean exists;
        try {
            ResourceKey<DamageType> key = ResourceKey.m_135785_(Registries.f_268580_,
                    new ResourceLocation(school.damageType()));
            exists = server.m_206579_().m_175515_(Registries.f_268580_).m_142003_(key);
        } catch (Throwable t) {
            exists = false;
        }
        DAMAGE_TYPE_CACHE.put(school.id(), exists);
        return exists;
    }
}
