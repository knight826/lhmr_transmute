package com.lhmr.transmute;

import java.util.function.Supplier;

import com.lhmr.transmute.client.TransmuteClientFx;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * 只发一种包：把「某个实体头顶要画一个什么颜色的方框、画多久」告诉客户端。
 *
 * <p>表现与 spell_reaction 的附着提示一致（怪物头顶的彩色线框方块），但用的是我们自己的
 * 颜色与记录，不去写它的 NBT，免得把饕餮/星辉当成它的 16 个派系之一。</p>
 */
public final class TransmuteNetwork {

    private static final String VERSION = "1";

    private static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(LhmrTransmute.MODID, "fx"))
            .networkProtocolVersion(() -> VERSION)
            .clientAcceptedVersions(VERSION::equals)
            .serverAcceptedVersions(VERSION::equals)
            .simpleChannel();

    private TransmuteNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(FxPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FxPacket::encode)
                .decoder(FxPacket::decode)
                .consumerMainThread(FxPacket::handle)
                .add();
    }

    /** 给实体挂一个彩色方框；{@code ticks <= 0} 表示立刻清除。 */
    public static void send(LivingEntity entity, int rgb, int ticks) {
        if (entity == null) {
            return;
        }
        try {
            CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity),
                    new FxPacket(entity.m_19879_(), rgb, ticks));
        } catch (Throwable ignored) {
            // 单人/未连接时忽略
        }
    }

    public record FxPacket(int entityId, int rgb, int ticks) {

        public static void encode(FxPacket packet, FriendlyByteBuf buffer) {
            buffer.writeInt(packet.entityId());
            buffer.writeInt(packet.rgb());
            buffer.writeInt(packet.ticks());
        }

        public static FxPacket decode(FriendlyByteBuf buffer) {
            return new FxPacket(buffer.readInt(), buffer.readInt(), buffer.readInt());
        }

        public static void handle(FxPacket packet, Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context ctx = context.get();
            ctx.enqueueWork(() -> TransmuteClientFx.accept(packet.entityId(), packet.rgb(), packet.ticks()));
            ctx.setPacketHandled(true);
        }
    }
}
