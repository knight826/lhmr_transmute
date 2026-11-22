package com.lhmr.transmute.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.lhmr.transmute.LhmrTransmute;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** 客户端：给「饕餮 / 星辉」附着的怪物头顶画一个彩色线框（对齐 spell_reaction 的表现）。
 *  位置与尺寸照抄：实体中心 + 身高 + 0.3，半边长 0.15。由 LhmrTransmute 构造期显式注册到游戏总线。 */
public final class TransmuteClientFx {

    private static final Map<Integer, Mark> MARKS = new ConcurrentHashMap<>();

    private TransmuteClientFx() {
    }

    private record Mark(int rgb, long until) {
    }

    /** 由网络包调用：ticks <= 0 表示清除。 */
    public static void accept(int entityId, int rgb, int ticks) {
        if (ticks <= 0) {
            MARKS.remove(entityId);
            return;
        }
        MARKS.put(entityId, new Mark(rgb, System.currentTimeMillis() + ticks * 50L));
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || MARKS.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.m_91087_();
        ClientLevel level = minecraft.f_91073_;
        if (level == null) {
            return;
        }
        long now = System.currentTimeMillis();
        MARKS.entrySet().removeIf(entry -> entry.getValue().until() < now);
        if (MARKS.isEmpty()) {
            return;
        }

        Vec3 camera = event.getCamera().m_90583_();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.m_91269_().m_110104_();
        VertexConsumer consumer = buffers.m_6299_(RenderType.m_110504_());

        for (Map.Entry<Integer, Mark> entry : MARKS.entrySet()) {
            Entity entity = level.m_6815_(entry.getKey());
            if (!(entity instanceof LivingEntity living) || !living.m_6084_()) {
                continue;
            }
            int rgb = entry.getValue().rgb();
            float red = ((rgb >> 16) & 0xFF) / 255.0F;
            float green = ((rgb >> 8) & 0xFF) / 255.0F;
            float blue = (rgb & 0xFF) / 255.0F;

            double x = living.m_20185_() - camera.f_82479_;
            double y = living.m_20186_() + living.m_20206_() + 0.3D - camera.f_82480_;
            double z = living.m_20189_() - camera.f_82481_;
            AABB box = new AABB(x - 0.15D, y - 0.15D, z - 0.15D,
                    x + 0.15D, y + 0.15D, z + 0.15D);
            LevelRenderer.m_109646_(pose, consumer, box, red, green, blue, 1.0F);
        }
        buffers.m_109911_();
    }
}
