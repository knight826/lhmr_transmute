package com.lhmr.transmute.mixin;

import com.inolia_zaicek.spell_reaction.util.SRUtil;
import com.lhmr.transmute.compat.ReactionText;
import com.lhmr.transmute.config.TransmuteConfig;

import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 把 spell_reaction 的反应提示换成「名字：一句话」。
 *
 * <p>它每次判定成功都会在 {@code SRUtil.matchReaction} 里拼一段带数值的长文案播到动作栏。
 * 我们在 HEAD 处先判一次「是否命中」：命中且我们表里有短句 → 播短句、直接返回 true；
 * 否则原样放行（表里没有的情况，例如英文客户端，保留它原来的提示）。</p>
 *
 * <p>{@code matchReaction} 除了播报没有别的副作用，所以提前 return true 是安全的。</p>
 */
@Mixin(targets = "com.inolia_zaicek.spell_reaction.util.SRUtil")
public abstract class SpellReactionTextMixin {

    @Inject(method = "matchReaction", at = @At("HEAD"), cancellable = true, require = 0)
    private static void lhmr$shortText(LivingHurtEvent event, TagKey<DamageType> a, TagKey<DamageType> b,
                                       CallbackInfoReturnable<Boolean> cir) {
        if (!TransmuteConfig.shortText()) {
            return; // 配置关闭：完全放行，用 Spell Reaction 原本的提示
        }
        try {
            LivingEntity target = event.getEntity();
            TagKey<DamageType> attached = SRUtil.getEntitySpellTypeTag(target);
            TagKey<DamageType> incoming = SRUtil.getSpellTagFromSource(event.getSource());
            if (attached == null || incoming == null) {
                return;
            }
            int idA = SRUtil.getElementId(a);
            int idB = SRUtil.getElementId(b);
            int att = SRUtil.getElementId(attached);
            int inc = SRUtil.getElementId(incoming);
            boolean match = (att == idA && inc == idB) || (att == idB && inc == idA);
            if (!match) {
                return;
            }
            if (ReactionText.send(event, att, inc, event.getSource().m_7639_())) {
                cir.setReturnValue(Boolean.TRUE);
            }
        } catch (Throwable ignored) {
            // 任何意外都不拦，交回原实现
        }
    }
}
