package dragthings;

import dragthings.client.*;
import dragthings.client.container.*;
import dragthings.client.gui.hud.CrosshairHud;
import dragthings.client.gui.tooltip.ItemTooltipRenderer;
import dragthings.client.preview.PreviewBillboardRenderer;
import dragthings.client.arm.*;
import dragthings.bow.ModEntities;
import dragthings.client.bow.BowAimHandler;
import dragthings.client.shield.ShieldGuard;
import dragthings.client.bow.BowPose;
import dragthings.client.particle.ParticleProfileManager;
import dragthings.mobdrag.*;
import dragthings.registry.ModParticles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public class DragthingsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModParticles.register();
        DragThingsConfig.register();
        ParticleProfileManager.init();
        ItemDragHandler.init();
        EquipArmorHandler.init();
        ItemTooltipRenderer.init();
//        DragDistanceHudRenderer.init();
        ItemCameraShakeHandler.init();
        ItemEnchantRitual.init();
        ItemTrailRenderer.init();
        MobDragHandler.init();
        MobDragTooltipRenderer.init();
        EatDrinkHandler.init();
        ContainerBillboardRenderer.init();
        BundleBillboardRenderer.init();
        EnderChestBillboardRenderer.init();
        PreviewBillboardRenderer.init();
        ParticleManager.registerParticles();
        DragArmRenderer.init();
        BundleEjectKey.init();
        CrosshairHud.init();
        BowAimHandler.init();
        ShieldGuard.init();
        BowPose.init();
        EntityRendererRegistry.register(ModEntities.THROWN_SPAWN_EGG, ThrownItemRenderer::new);
        Dragthings.LOGGER.info("Client initialized");
    }
}