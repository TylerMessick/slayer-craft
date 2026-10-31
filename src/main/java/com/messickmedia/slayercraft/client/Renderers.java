package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.entity.demon.*;
import com.messickmedia.slayercraft.registry.ModEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.monster.Ravager;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Every demon reuses the exact vanilla model of the creature it was made from, so proportions and animations
 * match Minecraft. Only the texture (a recolor on the same UV layout) and a glowing eye layer are new.
 */
public final class Renderers {

    static ResourceLocation tex(String name) {
        return SlayerCraft.id("textures/entity/" + name + ".png");
    }

    static ResourceLocation eyes(String name) {
        return SlayerCraft.id("textures/entity/" + name + "_eyes.png");
    }

    /** Glowing demon eyes, drawn full-bright on top of the model. */
    static class GlowEyes<T extends Entity, M extends EntityModel<T>> extends EyesLayer<T, M> {
        private final RenderType type;

        GlowEyes(RenderLayerParent<T, M> parent, ResourceLocation texture) {
            super(parent);
            this.type = RenderType.eyes(texture);
        }

        @Override
        public RenderType renderType() {
            return type;
        }
    }

    static class Humanoid<T extends Mob, M extends HumanoidModel<T>> extends HumanoidMobRenderer<T, M> {
        private final ResourceLocation texture;

        Humanoid(EntityRendererProvider.Context ctx, M model, float shadow, String name) {
            super(ctx, model, shadow);
            this.texture = tex(name);
            addLayer(new GlowEyes<>(this, eyes(name)));
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }
    }

    static class Simple<T extends Mob, M extends EntityModel<T>> extends MobRenderer<T, M> {
        private final ResourceLocation texture;

        Simple(EntityRendererProvider.Context ctx, M model, float shadow, String name, boolean glowEyes) {
            super(ctx, model, shadow);
            this.texture = tex(name);
            if (glowEyes) addLayer(new GlowEyes<>(this, eyes(name)));
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }
    }

    static class Fuse extends Simple<BloodFuse, CreeperModel<BloodFuse>> {
        Fuse(EntityRendererProvider.Context ctx) {
            super(ctx, new CreeperModel<>(ctx.bakeLayer(ModelLayers.CREEPER)), 0.5f, "blood_fuse", true);
        }

        @Override
        protected void scale(BloodFuse e, PoseStack ps, float pt) {
            float f = e.getSwelling(pt);
            float wobble = 1.0F + Mth.sin(f * 100.0F) * f * 0.01F;
            f = Mth.clamp(f, 0.0F, 1.0F);
            f *= f;
            f *= f;
            float xz = (1.0F + f * 0.4F) * wobble;
            float y = (1.0F + f * 0.1F) / wobble;
            ps.scale(xz, y, xz);
        }

        @Override
        protected float getWhiteOverlayProgress(BloodFuse e, float pt) {
            float f = e.getSwelling(pt);
            return (int) (f * 10.0F) % 2 == 0 ? 0.0F : Mth.clamp(f, 0.5F, 1.0F);
        }
    }

    static class Wraith extends Simple<DreamWraith, PhantomModel<DreamWraith>> {
        Wraith(EntityRendererProvider.Context ctx) {
            super(ctx, new PhantomModel<>(ctx.bakeLayer(ModelLayers.PHANTOM)), 0.75f, "dream_wraith", true);
        }

        @Override
        protected void scale(DreamWraith e, PoseStack ps, float pt) {
            ps.translate(0.0F, 1.3125F, 0.1875F);
        }
    }

    static class Lotus extends Simple<FrostLotus, BlazeModel<FrostLotus>> {
        Lotus(EntityRendererProvider.Context ctx) {
            super(ctx, new BlazeModel<>(ctx.bakeLayer(ModelLayers.BLAZE)), 0.5f, "frost_lotus", true);
        }

        @Override
        protected int getBlockLightLevel(FrostLotus e, BlockPos pos) {
            return 15;
        }
    }

    static class Ender extends Simple<EnderDemon, EndermanModel<EnderDemon>> {
        Ender(EntityRendererProvider.Context ctx) {
            super(ctx, new EndermanModel<>(ctx.bakeLayer(ModelLayers.ENDERMAN)), 0.6f, "ender_demon", true);
        }

        @Override
        public void render(EnderDemon e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            getModel().carrying = false;
            getModel().creepy = e.isCreepy();
            super.render(e, yaw, pt, ps, buf, light);
        }
    }

    static class Crow extends MobRenderer<Parrot, ParrotModel> {
        private static final ResourceLocation TEXTURE = tex("kasugai_crow");

        Crow(EntityRendererProvider.Context ctx) {
            super(ctx, new ParrotModel(ctx.bakeLayer(ModelLayers.PARROT)), 0.3f);
        }

        @Override
        public ResourceLocation getTextureLocation(Parrot e) {
            return TEXTURE;
        }

        @Override
        protected float getBob(Parrot e, float pt) {
            float flap = Mth.lerp(pt, e.oFlap, e.flap);
            float speed = Mth.lerp(pt, e.oFlapSpeed, e.flapSpeed);
            return (Mth.sin(flap) + 1.0F) * speed;
        }
    }

    public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.SLASH.get(), SlashRenderer::new);
        e.registerEntityRenderer(ModEntities.CROW.get(), Crow::new);

        e.registerEntityRenderer(ModEntities.STRAY_DEMON.get(), ctx ->
                new Humanoid<StrayDemon, ZombieModel<StrayDemon>>(ctx, new ZombieModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.5f, "stray_demon"));
        e.registerEntityRenderer(ModEntities.GRAVE_HUSK.get(), ctx ->
                new Humanoid<GraveHusk, ZombieModel<GraveHusk>>(ctx, new ZombieModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.6f, "grave_husk"));
        e.registerEntityRenderer(ModEntities.SILK_WIDOW.get(), ctx ->
                new Simple<SilkWidow, SpiderModel<SilkWidow>>(ctx, new SpiderModel<>(ctx.bakeLayer(ModelLayers.SPIDER)), 0.9f, "silk_widow", true));
        e.registerEntityRenderer(ModEntities.TIDE_WRETCH.get(), ctx ->
                new Humanoid<TideWretch, DrownedModel<TideWretch>>(ctx, new DrownedModel<>(ctx.bakeLayer(ModelLayers.DROWNED)), 0.6f, "tide_wretch"));
        e.registerEntityRenderer(ModEntities.HOLLOW_ARCHER.get(), ctx ->
                new Humanoid<HollowArcher, SkeletonModel<HollowArcher>>(ctx, new SkeletonModel<>(ctx.bakeLayer(ModelLayers.STRAY)), 0.6f, "hollow_archer"));
        e.registerEntityRenderer(ModEntities.BLOOD_FUSE.get(), Fuse::new);
        e.registerEntityRenderer(ModEntities.DREAM_WRAITH.get(), Wraith::new);
        e.registerEntityRenderer(ModEntities.GILDED_REAVER.get(), ctx ->
                new Humanoid<GildedReaver, PiglinModel<GildedReaver>>(ctx, new PiglinModel<>(ctx.bakeLayer(ModelLayers.PIGLIN_BRUTE)), 0.6f, "gilded_reaver"));
        e.registerEntityRenderer(ModEntities.VESSEL_WITCH.get(), ctx ->
                new Simple<VesselWitch, WitchModel<VesselWitch>>(ctx, new WitchModel<>(ctx.bakeLayer(ModelLayers.WITCH)), 0.6f, "vessel_witch", true));
        e.registerEntityRenderer(ModEntities.CHOIR_RAVAGER.get(), ctx ->
                new Simple<Ravager, RavagerModel>(ctx, new RavagerModel(ctx.bakeLayer(ModelLayers.RAVAGER)), 1.2f, "choir_ravager", true));
        e.registerEntityRenderer(ModEntities.IRON_PUGILIST.get(), ctx ->
                new Simple<IronPugilist, IronGolemModel<IronPugilist>>(ctx, new IronGolemModel<>(ctx.bakeLayer(ModelLayers.IRON_GOLEM)), 0.8f, "iron_pugilist", true));
        e.registerEntityRenderer(ModEntities.FROST_LOTUS.get(), Lotus::new);
        e.registerEntityRenderer(ModEntities.CRESCENT_REVENANT.get(), ctx ->
                new Humanoid<CrescentRevenant, SkeletonModel<CrescentRevenant>>(ctx, new SkeletonModel<>(ctx.bakeLayer(ModelLayers.WITHER_SKELETON)), 0.7f, "crescent_revenant"));
        e.registerEntityRenderer(ModEntities.ENDER_DEMON.get(), Ender::new);
    }

    private Renderers() {}
}
