package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.client.fx.FxHandler;
import com.messickmedia.slayercraft.client.fx.Trails;
import com.messickmedia.slayercraft.client.fx.WaterFx;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.client.renderer.patched.entity.PatchedLivingEntityRenderer;

@Mod(value = SlayerCraft.ID, dist = Dist.CLIENT)
public final class ClientInit implements Net.Client {

    public ClientInit(IEventBus bus) {
        Net.client = this;
        bus.addListener((net.neoforged.neoforge.client.event.RegisterShadersEvent e) -> {
            try {
                com.messickmedia.slayercraft.client.fx.Rush.shaders(e);
                com.messickmedia.slayercraft.client.fx.Sense.shaders(e);
            } catch (java.io.IOException x) {
                SlayerCraft.LOG.error("The sense shader is missing", x);
            }
        });
        bus.addListener((RegisterKeyMappingsEvent e) -> Input.register(e));
        bus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener(Parts.LOADER));
        bus.addListener((RegisterGuiLayersEvent e) -> e.registerAbove(VanillaGuiLayers.HOTBAR, SlayerCraft.id("hud"), Hud::render));
        bus.addListener((RegisterColorHandlersEvent.Item e) -> e.register((stack, tint) -> tint == 0 ? 0xFF000000 | NichirinKatana.spec(stack).wrap() : -1,
                Reg.KATANA.get(), Reg.SAYA.get()));
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(Reg.GOURD.get(), SlayerCraft.id("size"),
                (stack, level, who, seed) -> com.messickmedia.slayercraft.item.GourdItem.size(stack) / 2f)));
        bus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> e.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(com.mojang.blaze3d.vertex.PoseStack ps, net.minecraft.client.player.LocalPlayer p, net.minecraft.world.entity.HumanoidArm arm, net.minecraft.world.item.ItemStack s, float pt, float equip, float swing) {
                boolean on = Drills.kind == com.messickmedia.slayercraft.data.Drill.GOURD;
                float t = p.tickCount + pt, w = on ? net.minecraft.util.Mth.sin(t * 1.7f) * .006f : 0;
                // at the mouth it hangs below the view, belly away from him
                if (on) {
                    ps.translate(w, -.40f, -.58f + w);
                    ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(62));
                } else {
                    ps.translate((arm == net.minecraft.world.entity.HumanoidArm.RIGHT ? 1 : -1) * .50f, -.42f - equip * .6f, -.86f);
                    ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(24));
                    ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-12));
                }
                return true;
            }
        }, Reg.GOURD.get()));
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(() -> Reg.COMPASSES.values().forEach(c -> net.minecraft.client.renderer.item.ItemProperties.register(c.get(), net.minecraft.resources.ResourceLocation.withDefaultNamespace("angle"),
                new net.minecraft.client.renderer.item.CompassItemPropertyFunction((level, stack, who) -> com.messickmedia.slayercraft.item.DojoCompass.target(stack))))));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Reg.DEMON.get(), BodyRenderers.Demon::new);
            e.registerEntityRenderer(Reg.LOWER_SIX.get(), BodyRenderers.Demon::new);
            e.registerEntityRenderer(Reg.TEACHER.get(), BodyRenderers.Teacher::new);
            e.registerEntityRenderer(Reg.BOULDER.get(), BoulderRenderer::new);
            e.registerBlockEntityRenderer(Reg.FORGE_ENTITY.get(), ForgeRenderer::new);
        });
        bus.addListener((EntityRenderersEvent.AddLayers e) -> {
            for (PlayerSkin.Model m : e.getSkins()) if (e.getSkin(m) instanceof PlayerRenderer r) r.addLayer(new CarryLayer.Vanilla<>(r));
        });
        EpicFightClientEventHooks.Registry.ADD_PATCHED_ENTITY.registerEvent(e -> {
            e.addPatchedEntityRenderer(Reg.DEMON.get(), t -> new BodyRenderers.PatchedDemon(e.getContext(), t).initLayerLast(e.getContext(), t));
            e.addPatchedEntityRenderer(Reg.LOWER_SIX.get(), t -> new BodyRenderers.PatchedDemon(e.getContext(), t).initLayerLast(e.getContext(), t));
            e.addPatchedEntityRenderer(Reg.TEACHER.get(), t -> new BodyRenderers.PatchedTeacher(e.getContext(), t).initLayerLast(e.getContext(), t));
        }, "slayercraft_bodies");
        EpicFightClientEventHooks.Registry.MODIFY_PATCHED_ENTITY.registerEvent(e -> {
            if (e.get(EntityType.PLAYER) instanceof PatchedLivingEntityRenderer<?, ?, ?, ?, ?> r) CarryLayer.addTo(r);
        }, "slayercraft_carry");

        var game = NeoForge.EVENT_BUS;
        Input.init(game);
        WaterFx.init(game);
        FirstPerson.init(game);
        Crow.init(game);
        Band.init(game);
        com.messickmedia.slayercraft.client.fx.Rush.init(game);              // before the sense: first the picture bends, then it loses its color
        com.messickmedia.slayercraft.client.fx.Sense.init(game);
        // a slayer's rank goes in front of his name
        game.addListener((net.neoforged.neoforge.client.event.RenderNameTagEvent e) -> {
            if (!(e.getEntity() instanceof net.minecraft.world.entity.player.Player p) || !(ClientState.WORN.get(p.getId()) instanceof Net.Worn w) || w.rank() < 0) return;
            var r = com.messickmedia.slayercraft.data.Rank.byId(w.rank());
            e.setContent(r.title().withColor(r.color()).append(net.minecraft.network.chat.Component.literal("  ").append(e.getContent().copy().withColor(0xFFFFFF))));
        });
        game.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            ClientState.reset();
            Trails.clear();
            WaterFx.clear();
            com.messickmedia.slayercraft.client.fx.Rush.clear();
            com.messickmedia.slayercraft.client.fx.Sense.clear();
        });
    }

    private static LivingEntity living(int id) {
        return Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(id) instanceof LivingEntity l ? l : null;
    }

    @Override
    public void sync(CompoundTag tag) {
        SlayerData d = new SlayerData();
        d.deserializeNBT(null, tag);
        ClientState.data = d;
    }

    @Override
    public void form(int entity, Form f, float yaw, int step) {
        LivingEntity e = living(entity);
        if (e == null) return;
        Trails.start(e, f, step);
        if (e == Minecraft.getInstance().player) {
            ClientState.formStart(f, step);
            FormMotion.start(f, step);
        }
    }

    @Override
    public void fx(Net.Fx fx) { FxHandler.handle(fx, living(fx.entity())); }

    @Override
    public void worn(Net.Worn w) { if (ClientState.WORN.size() > 256 && Minecraft.getInstance().level != null) ClientState.WORN.keySet().removeIf((int id) -> Minecraft.getInstance().level.getEntity(id) == null);
        ClientState.WORN.put(w.entity(), w);
    }

    @Override
    public void window(int ticks, int chain) { ClientState.clash(ticks, chain); }

    @Override
    public void talk(int entity, String line) { Minecraft.getInstance().setScreen(new TeacherScreen(living(entity), line)); }

    @Override
    public void mist(Net.Mist m) { com.messickmedia.slayercraft.client.fx.MistFx.bank(m); }

    @Override
    public void band(CompoundTag tag) { Band.hear(tag); }

    @Override
    public void drill(Net.Drilling d) { Drills.hear(d.entity(), com.messickmedia.slayercraft.data.Drill.byId(d.kind()), d.count(), d.most()); }

    @Override
    public java.util.UUID foe() { return Band.foe; }

    @Override
    public void refused(int why, Form f) { ClientState.refuse(why, f); }

}
