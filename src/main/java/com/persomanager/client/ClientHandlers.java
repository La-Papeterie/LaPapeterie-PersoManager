package com.persomanager.client;

import com.persomanager.CharacterData;
import com.persomanager.CharacterStore;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

public final class ClientHandlers {
    private ClientHandlers() {}

    public static void openEditor(CharacterData data, boolean firstTime) {
        Minecraft.getInstance().setScreen(new CharacterScreen(data, firstTime));
    }

    public static void menu(net.minecraft.nbt.CompoundTag state) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DressingScreen d) d.update(state);
        else if (state.getBoolean("open")) mc.setScreen(new DressingScreen(state));
    }

    public static void sync(UUID id, CharacterData data) {
        CharacterStore.putClient(id, data);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Player p = mc.level.getPlayerByUUID(id);
        if (p != null) {
            p.refreshDimensions();
            p.refreshDisplayName();
        }
    }
}
