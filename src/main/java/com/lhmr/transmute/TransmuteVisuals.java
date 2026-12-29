package com.lhmr.transmute;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.joml.Vector3f;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 质变的「外观」：武器描边颜色 + 弹射物拖尾粒子。
 *
 * <p>这两个效果由 lhmr 自己渲染，键是物品 NBT {@code lh_gem.type} 里的字符串。
 * 我们从 2.3 之前一直写的是 {@code spell_<id>}，而 lhmr 原来只给十个原生宝石写死了 switch，
 * 所以我们的质变一直「没有描边、没有拖尾」。新版作者加了 {@code GemVisualRegistry}，
 * 允许外部注册「字符串 → ARGB + 拖尾粒子」，这里就把 17 个学派全部注册进去，
 * 键直接用我们已有的 {@code spell_<id>}，物品 NBT 不用改、旧存档里的质变物也立刻有描边。</p>
 *
 * <p>因为注册入口是 2.3 之后才有的类，这里用反射调用：老版本 lhmr（没有该类）静默跳过，
 * 不影响其它功能；装了新版本就自动生效。</p>
 */
public final class TransmuteVisuals {

    private static final String REGISTRY = "dev.lhkongyu.lhweaponstrengthen.registry.GemVisualRegistry";

    /** 每个学派的描边颜色（ARGB，透明通道给满）。取值照着各学派的标志色。 */
    private static final Map<String, Integer> COLORS = new LinkedHashMap<>();

    static {
        COLORS.put("fire", 0xFFFF5D1D);
        COLORS.put("ice", 0xFF7FD5FF);
        COLORS.put("lightning", 0xFF38B7FD); // 青蓝：取自 ISS electricity_3.png 的平均色 #38B7FD
        COLORS.put("blood", 0xFFFF3030);
        COLORS.put("holy", 0xFFFFFF80);
        COLORS.put("ender", 0xFFB000FF);
        COLORS.put("evocation", 0xFF7B68EE);
        COLORS.put("nature", 0xFF00FF00);
        COLORS.put("eldritch", 0xFF6E3FD9);
        COLORS.put("wind", 0xFFE8F4FF);
        COLORS.put("geo", 0xFFC89B4A);
        COLORS.put("aqua", 0xFF3F7BFF);
        COLORS.put("technomancy", 0xFFFF4D2E);
        COLORS.put("abyssal", 0xFF9C27B0);
        COLORS.put("sound", 0xFF9FE8FF);
        COLORS.put("gluttony", 0xFFFFD166);
        COLORS.put("glintstone", 0xFF66D9FF);
    }

    private TransmuteVisuals() {
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        // 注册表是并发 map，且不依赖世界，直接在主线程做即可
        bootstrap();
    }

    private static void bootstrap() {
        Method register;
        try {
            Class<?> registry = Class.forName(REGISTRY);
            register = registry.getMethod("register", String.class, int.class, ParticleOptions.class);
        } catch (Throwable missing) {
            LhmrTransmute.LOGGER.info("[lhmr_transmute] 当前 lhmr 没有 GemVisualRegistry，跳过描边/拖尾注册（需要 2.3 之后的新版）");
            return;
        }

        int done = 0;
        for (TransmuteSchool school : TransmuteSchool.ALL.values()) {
            Integer argb = COLORS.get(school.id());
            if (argb == null) {
                continue;
            }
            try {
                register.invoke(null, school.type(), argb.intValue(), trail(school.id(), argb));
                done++;
            } catch (Throwable failed) {
                LhmrTransmute.LOGGER.warn("[lhmr_transmute] 注册 {} 的描边失败：{}", school.id(), failed.toString());
            }
        }
        LhmrTransmute.LOGGER.info("[lhmr_transmute] 描边/拖尾已注册 {} 个学派", done);
    }

    /** 拖尾粒子：默认用同色的尘埃，律灵/星辉用我们自己的贴图粒子（更接近原生效果）。 */
    private static ParticleOptions trail(String id, int argb) {
        try {
            if ("sound".equals(id)) {
                return LhmrParticles.MUSIC.get();
            }
            if ("glintstone".equals(id)) {
                return LhmrParticles.NEBULA.get();
            }
        } catch (Throwable ignored) {
            // 粒子注册表还没就绪时退回尘埃
        }
        float r = ((argb >> 16) & 0xFF) / 255.0F;
        float g = ((argb >> 8) & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;
        try {
            return new net.minecraft.core.particles.DustParticleOptions(new Vector3f(r, g, b), 1.1F);
        } catch (Throwable ignored) {
            return ParticleTypes.f_123760_;
        }
    }
}
