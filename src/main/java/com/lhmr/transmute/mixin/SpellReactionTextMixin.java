package com.lhmr.transmute.mixin;

import com.inolia_zaicek.spell_reaction.util.SRUtil;
import com.lhmr.transmute.compat.ReactionText;
import com.lhmr.transmute.config.TransmuteConfig;

import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 把 spell_reaction 的反应提示换成「名字：一句话」。
 *
 * <p>做法：原方法照常执行（它自己会把长文案播到动作栏），我们在 RETURN 处再播一条短文本 ——
 * 动作栏是「后写的覆盖先写的」，同一 tick 内末尾这条就是玩家看到的，等于替换成功。</p>
 *
 * <p>为什么不用 HEAD + cancel：1.1.1 起它的播报与判定耦合在同一方法里，
 * 取消会把「判定成功」的返回值一起吞掉，且一旦目标方法体变动就会静默失效；
 * RETURN 版本只依赖「方法存在」，健壮得多。</p>
 */
@Mixin(targets = "com.inolia_zaicek.spell_reaction.util.SRUtil")
public abstract class SpellReactionTextMixin {

    private static final java.util.Set<String> ONCE = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("lhmr_transmute");

    @Inject(method = "matchReaction", at = @At("RETURN"), require = 0)
    private static void lhmr$shortText(LivingHurtEvent event, TagKey<DamageType> a, TagKey<DamageType> b,
                                       CallbackInfoReturnable<Boolean> cir) {
        if (ONCE.add("probe")) {
            LOGGER.info("[lhmr_transmute] 短文本注入生效：matchReaction 返回值={}，配置={}",
                    cir.getReturnValue(), com.lhmr.transmute.config.TransmuteConfig.shortText());
        }
        if (!Boolean.TRUE.equals(cir.getReturnValue())) {
            return; // 原方法判定为「没触发反应」，不用管
        }
        if (!TransmuteConfig.shortText()) {
            return; // 配置关闭：保留 Spell Reaction 原本的提示
        }
        try {
            LivingEntity target = event.getEntity();
            TagKey<DamageType> attached = SRUtil.getEntitySpellTypeTag(target);
            TagKey<DamageType> incoming = SRUtil.getSpellTagFromSource(event.getSource());
            if (attached == null || incoming == null) {
                return;
            }
            int att = SRUtil.getElementId(attached);
            int inc = SRUtil.getElementId(incoming);
            if (event.getSource().m_7639_() instanceof Player) {
                ReactionText.send(event, att, inc, event.getSource().m_7639_());
            }
        } catch (Throwable ignored) {
            // 任何意外都不影响反应本身
        }
    }
}
