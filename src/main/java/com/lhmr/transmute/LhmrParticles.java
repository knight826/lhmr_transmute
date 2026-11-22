package com.lhmr.transmute;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 本模组自建的粒子类型。
 *
 * <p>贴图全部拷进本模组（不依赖任何附属 mod 是否加载）：
 * 律灵「音符」与星辉「星云」两组取自 Iron's Elden Ring 作者开源的粒子素材库。</p>
 */
public final class LhmrParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, LhmrTransmute.MODID);

    /** 律灵：随机抽取乐谱符号（高音谱号、四分音符、八分音符连杠、二分音符…）。 */
    public static final RegistryObject<SimpleParticleType> MUSIC =
            PARTICLES.register("music", () -> new SimpleParticleType(false) { });

    /** 星辉：随机抽取星云贴图（螺旋星云、绽放星云、星尘云、云雾）。 */
    public static final RegistryObject<SimpleParticleType> NEBULA =
            PARTICLES.register("nebula", () -> new SimpleParticleType(false) { });

    private LhmrParticles() {
    }
}
