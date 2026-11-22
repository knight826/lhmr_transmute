package com.lhmr.transmute;

import com.github.L_Ender.cataclysm.client.particle.Options.LightningZapParticleOptions;
import com.github.L_Ender.cataclysm.init.ModParticle;
import com.gametechbc.gtbcs_geomancy_plus.util.GGParticleHelper;
import com.gametechbc.traveloptics.util.TravelopticsParticleHelper;

import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.registries.ParticleRegistry;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.raptorzizi.wind_spellbooks.registries.ModParticleRegistry;

import org.joml.Vector3f;

/**
 * 命中粒子：每个流派单独拼一套（v2.1.2 按实测观感调整）。
 *
 * <p>取的都是原法术本体用的粒子：</p>
 * <ul>
 *   <li>疾风：风刃的白色气泡（原版 poof，数量 80%）+ 投掷法术的羽毛</li>
 *   <li>岩土：石锥飞弹命中的滴水石屑 + 共振巨柱的绿色符文（GGParticleHelper）</li>
 *   <li>源流：水能射击的水花 + 洪流斩的泡泡（traveloptics）</li>
 *   <li>械术：机械先驱同款红色电弧（cataclysm LIGHTNING_ZAP，散开较大）+ 红石尘埃</li>
 *   <li>深渊：末地传送门紫雾 + 紫水晶崩裂（cataclysm）+ 紫色尘埃（70,19,147）</li>
 * </ul>
 *
 * <p>所有分支都包在 try/catch 里：某个附属 mod 没装时退回火焰粒子，不会因为粒子崩游戏。</p>
 */
public final class TransmuteFx {

    private TransmuteFx() {
    }

    public static void impact(Entity target, TransmuteSchool school) {
        Level level = target.m_9236_();
        if (level == null || level.m_5776_()) {
            return;
        }
        double x = target.m_20185_();
        double y = target.m_20186_() + target.m_20206_() * 0.6D;
        double z = target.m_20189_();
        try {
            burst(level, school.id(), x, y, z, target);
        } catch (Throwable t) {
            try {
                spawn(level, ParticleRegistry.FIRE_PARTICLE.get(), x, y, z, 8, 0.2D, 0.2D, 0.2D, 0.02D);
            } catch (Throwable ignored) {
                // 连铁魔法粒子都拿不到时安静放弃
            }
        }
    }

    private static void burst(Level level, String id, double x, double y, double z, Entity target) {
        switch (id) {
            case "fire" -> {
                spawn(level, ParticleRegistry.FIRE_PARTICLE.get(), x, y, z, 12, 0.22D, 0.28D, 0.22D, 0.02D);
                spawn(level, ParticleRegistry.EMBER_PARTICLE.get(), x, y, z, 8, 0.3D, 0.3D, 0.3D, 0.04D);
            }
            case "ice" -> {
                spawn(level, ParticleRegistry.SNOWFLAKE_PARTICLE.get(), x, y, z, 12, 0.25D, 0.3D, 0.25D, 0.02D);
                spawn(level, ParticleRegistry.SNOW_DUST.get(), x, y, z, 8, 0.3D, 0.3D, 0.3D, 0.03D);
            }
            case "lightning" -> {
                spawn(level, ParticleRegistry.ELECTRICITY_PARTICLE.get(), x, y, z, 12, 0.25D, 0.3D, 0.25D, 0.05D);
                spawn(level, ParticleRegistry.FALLING_SPARKLE_PARTICLE.get(), x, y, z, 8, 0.3D, 0.3D, 0.3D, 0.04D);
            }
            case "holy" -> {
                spawn(level, ParticleRegistry.WISP_PARTICLE.get(), x, y, z, 12, 0.25D, 0.35D, 0.25D, 0.02D);
                spawn(level, ParticleRegistry.CLEANSE_PARTICLE.get(), x, y, z, 8, 0.3D, 0.35D, 0.3D, 0.02D);
            }
            case "ender" -> {
                spawn(level, ParticleRegistry.UNSTABLE_ENDER_PARTICLE.get(), x, y, z, 12, 0.25D, 0.3D, 0.25D, 0.05D);
                spawn(level, ParticleRegistry.PORTAL_FRAME_PARTICLE.get(), x, y, z, 8, 0.3D, 0.3D, 0.3D, 0.02D);
            }
            case "blood" -> {
                spawn(level, ParticleRegistry.BLOOD_PARTICLE.get(), x, y, z, 14, 0.25D, 0.25D, 0.25D, 0.04D);
                spawn(level, ParticleRegistry.SIPHON_PARTICLE.get(), x, y, z, 8, 0.3D, 0.3D, 0.3D, 0.03D);
            }
            case "evocation" -> {
                spawn(level, ParticleRegistry.TRIAL_OMEN_PARTICLE.get(), x, y, z, 12, 0.25D, 0.3D, 0.25D, 0.02D);
                spawn(level, ParticleRegistry.RING_SMOKE_PARTICLE.get(), x, y, z, 8, 0.3D, 0.2D, 0.3D, 0.01D);
            }
            case "nature" -> {
                spawn(level, ParticleRegistry.ACID_PARTICLE.get(), x, y, z, 12, 0.25D, 0.25D, 0.25D, 0.03D);
                spawn(level, ParticleRegistry.FIREFLY_PARTICLE.get(), x, y, z, 8, 0.35D, 0.35D, 0.35D, 0.01D);
            }
            case "eldritch" -> {
                spawn(level, ParticleRegistry.SOUL_FIRE_PARTICLE.get(), x, y, z, 12, 0.25D, 0.35D, 0.25D, 0.02D);
                spawn(level, ParticleRegistry.RING_SMOKE_PARTICLE.get(), x, y, z, 8, 0.3D, 0.25D, 0.3D, 0.01D);
            }
            // B 批：取原法术自己用的那一套粒子
            case "wind" -> {
                // 疾风：风刃的白气泡（少而散）+ 回旋的白色灵光 + 羽毛
                spawn(level, ParticleTypes.f_123759_, x, y, z, 5, 0.34D, 0.30D, 0.34D, 0.05D);
                spawn(level, ParticleRegistry.WISP_PARTICLE.get(), x, y, z, 12, 0.40D, 0.36D, 0.40D, 0.09D);
                spawn(level, ModParticleRegistry.FEATHER.get(), x, y, z, 9, 0.38D, 0.32D, 0.38D, 0.07D);
            }
            case "geo" -> {
                // 石锥飞弹命中的石屑（滴水石块）+ 共振巨柱的绿色符文
                spawn(level, new BlockParticleOption(ParticleTypes.f_123794_, Blocks.f_152537_.m_49966_()),
                        x, y, z, 20, 0.32D, 0.2D, 0.32D, 0.12D);
                spawn(level, GGParticleHelper.PILLAR_GREEN_PASSIVE_ENCHANT,
                        x, y + 0.25D, z, 14, 0.3D, 0.55D, 0.3D, 0.01D);
            }
            case "aqua" -> {
                // 水能射击的水花 + 洪流斩的泡泡
                spawn(level, TravelopticsParticleHelper.WATER_SPARKS, x, y, z, 14, 0.3D, 0.3D, 0.3D, 0.05D);
                spawn(level, TravelopticsParticleHelper.WATER_BUBBLE, x, y, z, 10, 0.35D, 0.4D, 0.35D, 0.02D);
            }
            case "technomancy" -> {
                // 机械先驱同款红色电弧（灾变原粒子）×4，散开范围加大 + 红色尘埃拖尾
                spawn(level, new LightningZapParticleOptions(255, 60, 60, 0.0F),
                        x, y, z, 4, 0.45D, 0.5D, 0.45D, 0.05D);
                spawn(level, new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.1F), 1.2F),
                        x, y, z, 18, 0.46D, 0.4D, 0.46D, 0.03D);
            }
            case "abyssal" -> {
                // 紫黑爆裂：末地传送门紫雾 + 紫水晶崩裂 + 主色尘埃（(70,19,147)）
                spawn(level, ParticleTypes.f_123760_, x, y, z, 14, 0.26D, 0.26D, 0.26D, 0.06D);
                spawn(level, ModParticle.AMETHYST_CRASH.get(),
                        x, y, z, 6, 0.2D, 0.2D, 0.2D, 0.03D);
                spawn(level, new DustParticleOptions(new Vector3f(70 / 255.0F, 19 / 255.0F, 147 / 255.0F), 1.6F),
                        x, y, z, 14, 0.24D, 0.22D, 0.24D, 0.02D);
            }
            case "sound" -> {
                // 律灵：粒子库的乐谱符号（随机抽高音谱号/四分音符/八分音符…）+ 移植版的音符
                spawn(level, LhmrParticles.MUSIC.get(), x, y, z, 10, 0.34D, 0.38D, 0.34D, 0.02D);
                spawn(level, musicalNote(), x, y, z, 8, 0.30D, 0.30D, 0.30D, 0.03D);
            }
            case "gluttony" -> {
                // 饕餮：食灵百味瓶的金黄（255,209,102）+ 余烬
                spawn(level, ParticleRegistry.FIREFLY_PARTICLE.get(), x, y, z, 12, 0.30D, 0.28D, 0.30D, 0.07D);
                spawn(level, new DustParticleOptions(new Vector3f(1.0F, 0.82F, 0.40F), 1.5F),
                        x, y, z, 14, 0.28D, 0.26D, 0.28D, 0.03D);
                spawn(level, ParticleRegistry.EMBER_PARTICLE.get(), x, y, z, 6, 0.22D, 0.20D, 0.22D, 0.02D);
            }
            case "glintstone" -> {
                // 星辉：粒子库的星云 + 下落星屑 + 法阵般的青蓝尘埃（不要灵光）
                spawn(level, LhmrParticles.NEBULA.get(), x, y, z, 8, 0.32D, 0.38D, 0.32D, 0.02D);
                spawn(level, ParticleRegistry.FALLING_SPARKLE_PARTICLE.get(), x, y, z, 10, 0.30D, 0.42D, 0.30D, 0.03D);
                spawn(level, new DustParticleOptions(new Vector3f(0.30F, 0.62F, 1.0F), 1.6F),
                        x, y, z, 12, 0.28D, 0.32D, 0.28D, 0.02D);
            }
            default -> spawn(level, ParticleRegistry.FIRE_PARTICLE.get(), x, y, z, 10, 0.2D, 0.2D, 0.2D, 0.02D);
        }
    }

    private static void spawn(Level level, ParticleOptions particle, double x, double y, double z,
                              int count, double dx, double dy, double dz, double speed) {
        if (particle == null) {
            return;
        }
        MagicManager.spawnParticles(level, particle, x, y, z, count, dx, dy, dz, speed, true);
    }

    /** 律灵移植版的音符粒子；模组不在时退回火焰，避免 NPE。 */
    private static net.minecraft.core.particles.ParticleOptions musicalNote() {
        try {
            net.minecraft.core.particles.ParticleType<?> t =
                    net.minecraftforge.registries.ForgeRegistries.PARTICLE_TYPES.getValue(
                            new net.minecraft.resources.ResourceLocation("tunes_n_tomes", "musical_note"));
            if (t instanceof net.minecraft.core.particles.SimpleParticleType simple) {
                return simple;
            }
        } catch (Throwable ignored) {
        }
        return net.minecraft.core.particles.ParticleTypes.f_123756_;
    }
}
