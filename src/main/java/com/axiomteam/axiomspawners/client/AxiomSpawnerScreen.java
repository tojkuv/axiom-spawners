package com.axiomteam.axiomspawners.client;

import com.axiomteam.axiomspawners.AxiomSpawnerScreenHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import com.axiomteam.axiomspawners.AxiomSpawners;

public class AxiomSpawnerScreen extends HandledScreen<AxiomSpawnerScreenHandler> {
    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/gui/container/generic_54.png");
    private boolean localOn = true;
    private ButtonWidget toggleButton;

    public AxiomSpawnerScreen(AxiomSpawnerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 176;
        this.backgroundHeight = 166;
        this.titleY = 8;  // Title position
        this.playerInventoryTitleY = 72;  // Player inventory title position
        if (handler instanceof AxiomSpawnerScreenHandler spawnerHandler) {
            this.localOn = spawnerHandler.manualOnState == 1;
        } else {
            this.localOn = true;
        }
    }

    @Override
    protected void init() {
        super.init();
        int x = (this.width - this.backgroundWidth) / 2;
        int y = (this.height - this.backgroundHeight) / 2;
        // Toggle button above top inventory row
        toggleButton = ButtonWidget.builder(Text.of(localOn ? "ON" : "OFF"), (btn) -> {
            localOn = !localOn;
            if (handler instanceof AxiomSpawnerScreenHandler spawnerHandler) {
                // Send packet to server to update the block entity
                ClientPlayNetworking.send(new AxiomSpawners.ToggleSpawnerPayload(spawnerHandler.blockPos, localOn));
            }
            toggleButton.setMessage(Text.of(localOn ? "ON" : "OFF"));
        }).position(x + 176 - 50, y + 46).size(40, 20).build();

        this.addDrawableChild(toggleButton);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (this.width - this.backgroundWidth) / 2;
        int y = (this.height - this.backgroundHeight) / 2;

        // Draw the main background
        context.fill(x, y, x + this.backgroundWidth, y + this.backgroundHeight, 0xFFC6C6C6); // Light gray background

        // Draw slot textures
        Identifier slotTexture = Identifier.ofVanilla("container/slot");

        // Get max slots from synced property
        int maxSlots = handler instanceof AxiomSpawnerScreenHandler spawnerHandler ?
            spawnerHandler.getMaxSlotsProperty() : 1;

        // Draw all mob card slots in center area
        // Slot 0 - always available (base slot, never grayed out)
        context.drawGuiTexture(slotTexture, x + 70, y + 30, 18, 18);

        // Slot 1 - requires tier 1 upgrade
        context.drawGuiTexture(slotTexture, x + 88, y + 30, 18, 18);
        if (maxSlots < 2) {
            context.fill(x + 88, y + 30, x + 106, y + 48, 0x80000000); // Gray overlay
        }

        // Slot 2 - requires tier 2 upgrade
        context.drawGuiTexture(slotTexture, x + 70, y + 48, 18, 18);
        if (maxSlots < 3) {
            context.fill(x + 70, y + 48, x + 88, y + 66, 0x80000000); // Gray overlay
        }

        // Slot 3 - requires tier 2 upgrade
        context.drawGuiTexture(slotTexture, x + 88, y + 48, 18, 18);
        if (maxSlots < 4) {
            context.fill(x + 88, y + 48, x + 106, y + 66, 0x80000000); // Gray overlay
        }

        // Slot 2 - available with tier 2 upgrade
        context.drawGuiTexture(slotTexture, x + 70, y + 48, 18, 18);
        if (maxSlots < 3) {
            context.fill(x + 70, y + 48, x + 88, y + 66, 0x80000000); // Gray overlay
        }

        // Slot 3 - available with tier 2 upgrade
        context.drawGuiTexture(slotTexture, x + 88, y + 48, 18, 18);
        if (maxSlots < 4) {
            context.fill(x + 88, y + 48, x + 106, y + 66, 0x80000000); // Gray overlay
        }
        if (maxSlots >= 2) {
            context.drawGuiTexture(slotTexture, x + 88, y + 30, 18, 18); // Slot 1 (right of center)
        }
        if (maxSlots >= 3) {
            context.drawGuiTexture(slotTexture, x + 70, y + 48, 18, 18); // Slot 2 (below center)
        }
        if (maxSlots >= 4) {
            context.drawGuiTexture(slotTexture, x + 88, y + 48, 18, 18); // Slot 3 (below right)
        }

        // Speed upgrade and slot upgrade slots (fixed positions on left)
        context.drawGuiTexture(slotTexture, x + 8, y + 30, 18, 18); // Speed upgrade
        context.drawGuiTexture(slotTexture, x + 8, y + 48, 18, 18); // Slot upgrade

        // Player inventory slots
        // Hotbar (bottom row)
        for (int i = 0; i < 9; ++i) {
            context.drawGuiTexture(slotTexture, x + 8 + i * 18, y + 142, 18, 18);
        }
        // Inventory (3 rows above hotbar)
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                context.drawGuiTexture(slotTexture, x + 8 + j * 18, y + 84 + i * 18, 18, 18);
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Update button state if it changed due to property sync
        if (handler instanceof AxiomSpawnerScreenHandler spawnerHandler) {
            boolean currentState = spawnerHandler.manualOnState == 1;
            if (currentState != localOn) {
                localOn = currentState;
                toggleButton.setMessage(Text.of(localOn ? "ON" : "OFF"));
            }
        }

        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(context, mouseX, mouseY);
    }


}