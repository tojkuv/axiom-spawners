package com.axiomteam.axiomspawners;

import com.axiomteam.axiomspawners.client.AxiomSpawnerScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screen.ingame.HandledScreens;

public class AxiomSpawnersClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HandledScreens.register(AxiomSpawners.AXIOM_SPAWNER_SCREEN_HANDLER, AxiomSpawnerScreen::new);
    }
}