package de.hugoahassistant;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class HugoAHAssistant implements ClientModInitializer {
    private static KeyMapping openKey;

    @Override
    public void onInitializeClient() {
        openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.hugoahassistant.open",
                GLFW.GLFW_KEY_R,
                KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openKey.consumeClick()) {
                client.gui.setScreen(new AhScreen());
            }
            AhScreen.tickAutomation(client);
        });
    }

    static String itemLabel(int hotbarSlot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || hotbarSlot < 0 || hotbarSlot > 8) return "—";
        ItemStack stack = mc.player.getInventory().getItem(hotbarSlot);
        return stack.isEmpty() ? "Leer" : stack.getHoverName().getString() + " x" + stack.getCount();
    }

    static void sendAhCommand(int price) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.getConnection() != null) {
            mc.getConnection().sendCommand("ah sell " + price);
        }
    }
}
