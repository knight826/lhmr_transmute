package com.lhmr.transmute.client;

import com.lhmr.transmute.LhmrParticles;
import com.lhmr.transmute.LhmrTransmute;

import net.minecraftforge.client.event.RegisterParticleProvidersEvent;

/** 客户端：把自建粒子的 provider 挂上去（由 LhmrTransmute 构造期显式注册）。 */
public final class ClientParticles {

    public static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSprite(LhmrParticles.MUSIC.get(),
                new SpriteParticle.Provider(0.42F, 0.96F, 0.86F, 0.52F));
        event.registerSprite(LhmrParticles.NEBULA.get(),
                new SpriteParticle.Provider(0.55F, 0.55F, 0.78F, 1.0F));
        LhmrTransmute.LOGGER.info("[lhmr_transmute] 客户端粒子已注册：music / nebula");
    }

    private ClientParticles() {
    }
}
