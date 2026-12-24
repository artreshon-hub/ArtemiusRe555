package com.example.tameall;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;

final class ClientKeys {
    static void init() {
        KeyMapping key = new KeyMapping("key.tameall.pets", InputConstants.KEY_H, KeyMapping.Category.MISC);
        RegisterKeyMappingsEvent.BUS.addListener(e -> e.register(key));
        TickEvent.ClientTickEvent.Post.BUS.addListener(e -> {
            while (key.consumeClick()) {
                var player = Minecraft.getInstance().player;
                if (player != null) player.connection.sendCommand("tameall");
            }
        });
    }
}
