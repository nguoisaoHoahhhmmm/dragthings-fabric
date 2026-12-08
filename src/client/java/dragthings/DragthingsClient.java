package dragthings;

import dragthings.client.*;
import dragthings.client.container.*;
import dragthings.client.gui.hud.CrosshairHud;
import dragthings.client.gui.tooltip.ItemTooltipRenderer;
import dragthings.client.preview.PreviewBillboardRenderer;
import dragthings.client.arm.*;
import dragthings.client.particle.ParticleProfileManager;
import dragthings.mobdrag.*;
import dragthings.registry.ModParticles;
import net.fabricmc.api.ClientModInitializer;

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
        Dragthings.LOGGER.info("Client initialized");
    }
}