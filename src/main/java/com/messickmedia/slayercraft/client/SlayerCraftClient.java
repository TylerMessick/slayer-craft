package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.block.ForgeBlock;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinBladeItem;
import com.messickmedia.slayercraft.net.Net;
import com.messickmedia.slayercraft.registry.ModBlockEntities;
import com.messickmedia.slayercraft.registry.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import com.messickmedia.slayercraft.entity.SlashProjectile;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@Mod(value = SlayerCraft.MODID, dist = Dist.CLIENT)
public class SlayerCraftClient {
    public static final String CATEGORY = "key.categories.slayercraft";
    public static final KeyMapping UNLEASH = key("unleash", GLFW.GLFW_KEY_R);
    public static final KeyMapping PREV = key("prev_form", GLFW.GLFW_KEY_Z);
    public static final KeyMapping NEXT = key("next_form", GLFW.GLFW_KEY_X);
    public static final KeyMapping CONCENTRATE = key("concentrate", GLFW.GLFW_KEY_V);
    public static final KeyMapping CROW = key("crow", GLFW.GLFW_KEY_G);
    public static final KeyMapping CODEX = key("codex", GLFW.GLFW_KEY_K);

    /** The local player's slayer data, as last synced by the server. */
    public static SlayerData DATA = new SlayerData();

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.slayercraft." + name, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    public SlayerCraftClient(IEventBus modBus, ModContainer container) {
        modBus.addListener(SlayerCraftClient::keys);
        modBus.addListener(SlayerCraftClient::renderers);
        modBus.addListener(SlayerCraftClient::layers);
        modBus.addListener(SlayerCraftClient::colors);
        modBus.addListener(SlayerCraftClient::setup);
        modBus.addListener(SlayerCraftClient::extensions);
        modBus.addListener(SlayerCraftClient::addLayers);
        NeoForge.EVENT_BUS.addListener(SlayerCraftClient::tick);

        Net.ClientSink.handler = tag -> {
            SlayerData d = new SlayerData();
            d.deserializeNBT(null, tag);
            DATA = d;
        };
        ForgeBlock.openScreen = pos -> Minecraft.getInstance().setScreen(new ForgeScreen(pos));
        Net.ClientSink.fx = FxClient::handle;
        SlashProjectile.clientTrail = e -> FxClient.slashTrail(e.style(), e.position(), e.getDeltaMovement(), e.frost());
        NeoForge.EVENT_BUS.addListener(FxClient::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut ev) -> FxClient.clear());
    }

    static void keys(RegisterKeyMappingsEvent e) {
        e.register(UNLEASH);
        e.register(PREV);
        e.register(NEXT);
        e.register(CONCENTRATE);
        e.register(CROW);
        e.register(CODEX);
    }

    static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> ItemProperties.register(ModItems.NICHIRIN.get(), SlayerCraft.id("guard"),
                (stack, level, entity, seed) -> Math.floorMod(NichirinBladeItem.spec(stack).guard(), 4) / 3f));
    }

    /** Tint 0: handle wrap and sageo cord, dyed the breathing style's color. Tint 2: the guard. The blade stays black. */
    static void colors(RegisterColorHandlersEvent.Item e) {
        e.register((stack, tint) -> {
            BladeSpec spec = NichirinBladeItem.spec(stack);
            return switch (tint) {
                case 0 -> 0xFF000000 | spec.styleEnum().color;
                case 2 -> 0xFF000000 | spec.guardColor();
                default -> 0xFFFFFFFF;
            };
        }, ModItems.NICHIRIN.get(), ModItems.NICHIRIN_SAYA.get());
    }

    static void extensions(RegisterClientExtensionsEvent e) {
        e.registerItem(KatanaClient.EXTENSIONS, ModItems.NICHIRIN.get());
    }

    static void addLayers(EntityRenderersEvent.AddLayers e) {
        for (PlayerSkin.Model skin : e.getSkins()) {
            if (e.getSkin(skin) instanceof PlayerRenderer r) r.addLayer(new SheathLayer(r));
        }
    }

    static void layers(RegisterGuiLayersEvent e) {
        e.registerAbove(VanillaGuiLayers.HOTBAR, SlayerCraft.id("breath"), BreathHud::render);
    }

    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(ModBlockEntities.FORGE.get(), ForgeRenderer::new);
        Renderers.register(e);
    }

    static void tick(ClientTickEvent.Post e) {
        FxClient.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        while (CODEX.consumeClick()) if (mc.screen == null) mc.setScreen(new CodexScreen());
        KatanaClient.tick(mc.player);
        while (UNLEASH.consumeClick()) {
            KatanaClient.onUnleash(mc.player);
            send(Net.Action.UNLEASH, 0);
        }
        while (PREV.consumeClick()) send(Net.Action.PREV, 0);
        while (NEXT.consumeClick()) send(Net.Action.NEXT, 0);
        while (CONCENTRATE.consumeClick()) send(Net.Action.CONCENTRATE, 0);
        while (CROW.consumeClick()) send(Net.Action.CROW, 0);
    }

    public static void send(int action, int arg) {
        PacketDistributor.sendToServer(new Net.Action(action, arg));
    }
}
