package com.lhmr.transmute;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * lhmr 武器法术质变 —— v2.2.2（14 个流派：9 个本体 + 5 个附属）。
 *
 * <p>三件事：</p>
 * <ol>
 *   <li>让各流派的「标志物」被 lhmr 的强化台识别为宝石（Mixin: GemTool.getGemType）；</li>
 *   <li>持武器时挂「+X XX属性伤害」，并把武器本体伤害按原生公式减半（只改面板）；</li>
 *   <li>命中时按该属性追加一段对应学派的法术伤害（吃法术强度/学派强度/抗性/护甲，能附着、能参与反应）。</li>
 * </ol>
 *
 * <p>注意两条总线不能混：</p>
 * <ul>
 *   <li>模组总线：属性注册、EntityAttributeModificationEvent（见 {@link ModEvents}）；</li>
 *   <li>游戏总线：LivingHurtEvent、ItemAttributeModifierEvent、ServerStartedEvent。</li>
 * </ul>
 */
@Mod(LhmrTransmute.MODID)
public final class LhmrTransmute {

    public static final String MODID = "lhmr_transmute";

    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public LhmrTransmute() {
        // 可配置项（Configured 可识别）：config/lhmr_transmute-common.toml
        net.minecraftforge.fml.ModLoadingContext.get()
                .registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON,
                        com.lhmr.transmute.config.TransmuteConfig.SPEC);

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        // 附着提示用的网络包（客户端头顶彩色方框）
        TransmuteNetwork.register();
        // 属性本身要在模组总线上注册
        TransmuteAttributes.ATTRIBUTES.register(modBus);
        LhmrParticles.PARTICLES.register(modBus);
        // 属性表注入事件是 IModBusEvent，放在单独一个只含模组总线事件的类里
        modBus.register(ModEvents.class);
        // 客户端粒子 provider：@Mod.EventBusSubscriber 在本包里没被自动扫描到（实测日志里没有注册行），
        // 改为在构造期显式挂载，行为确定。
        modBus.addListener(com.lhmr.transmute.client.ClientParticles::onRegisterParticleProviders);
        LOGGER.info("[lhmr_transmute] 客户端粒子注册入口已挂载（music / nebula）");
        // 描边颜色 / 弹射物拖尾：调用 lhmr 的 GemVisualRegistry（反射，老版本没有该类时自动跳过）
        modBus.addListener(TransmuteVisuals::onCommonSetup);

        // 以下都是游戏总线上的运行时事件
        MinecraftForge.EVENT_BUS.register(TransmuteHandler.class);
        MinecraftForge.EVENT_BUS.register(TransmuteCombat.class);
        MinecraftForge.EVENT_BUS.register(TransmuteReaction.class);
        MinecraftForge.EVENT_BUS.register(LhmrTransmute.class);
        // 附着线框（客户端渲染）：同样显式注册，别指望注解自动扫描
        MinecraftForge.EVENT_BUS.register(com.lhmr.transmute.client.TransmuteClientFx.class);
    }

    /** 服务器启动后自检：注册表、物品标签、属性、可借用的法术都已就绪。 */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        try {
            TagKey<Item> gemTag = TagKey.m_203882_(Registries.f_256913_,
                    new ResourceLocation("lhweaponstrengthen", "gem"));

            List<String> failures = new ArrayList<>();
            for (TransmuteSchool school : TransmuteSchool.ALL.values()) {
                Item item = sampleItem(school);
                if (item == null) {
                    failures.add(school.id() + ":触发物缺失(" + school.gemItem() + ")");
                    continue;
                }
                ItemStack stack = new ItemStack(item);
                String type = dev.lhkongyu.lhweaponstrengthen.tool.GemTool.getGemType(stack);
                boolean recognized = school.type().equals(type);
                boolean inTag = stack.m_204117_(gemTag);
                boolean attributeReady = TransmuteAttributes.of(school.id()).isPresent();
                // 不在这里校验「可借用法术」：ServerStartedEvent 阶段 ISS 的学派 config 还没加载完，
                // 查出来会是误报；真正解析在命中时做（缺了会各自报一次）。
                if (!recognized || !inTag || !attributeReady) {
                    failures.add(school.id()
                            + ":" + (recognized ? "识别OK" : "识别失败(" + type + ")")
                            + "/" + (inTag ? "标签OK" : "标签缺失")
                            + "/" + (attributeReady ? "属性OK" : "属性缺失"));
                }
            }

            List<String> placeholders = new ArrayList<>();
            for (TransmuteSchool school : TransmuteSchool.ALL.values()) {
                if (!TransmuteHelper.damageTypeExists(school)) {
                    placeholders.add(school.id());
                }
            }
            if (!placeholders.isEmpty()) {
                LOGGER.info("[lhmr_transmute] 占位流派（伤害类型未注册，装上提供者 mod 后自动生效）：{}",
                        String.join(", ", placeholders));
            }

            int total = TransmuteSchool.ALL.size();
            if (failures.isEmpty()) {
                LOGGER.info("[lhmr_transmute] 自检 OK：{} 个流派全部可用（识别/标签/属性）", total);
            } else {
                LOGGER.error("[lhmr_transmute] 自检 FAILED（{}/{} 有问题）：{}",
                        failures.size(), total, String.join(" | ", failures));
            }
        } catch (Throwable t) {
            LOGGER.error("[lhmr_transmute] 自检异常", t);
        }
    }

    /** 取该流派的一个代表性触发物：普通物品直接查注册表，标签取第一个元素。 */
    private static Item sampleItem(TransmuteSchool school) {
        if (!school.gemIsTag()) {
            return ForgeRegistries.ITEMS.getValue(new ResourceLocation(school.gemItem()));
        }
        try {
            TagKey<Item> tag = TagKey.m_203882_(Registries.f_256913_,
                    new ResourceLocation(school.gemItem().substring(1)));
            for (Item item : ForgeRegistries.ITEMS.tags().getTag(tag)) {
                return item;
            }
        } catch (Throwable ignored) {
            // 标签不存在时按缺失处理
        }
        return null;
    }
}
