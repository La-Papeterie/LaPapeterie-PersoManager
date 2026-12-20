package com.persomanager.client;

import com.persomanager.CharacterData;
import com.persomanager.Network;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;

public final class ClientNet {
    private ClientNet() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(Network.OPEN, (mc, h, buf, rs) -> {
            var m = Network.OpenEditor.decode(buf);
            mc.execute(() -> ClientHandlers.openEditor(m.data(), m.firstTime()));
        });
        ClientPlayNetworking.registerGlobalReceiver(Network.MENU, (mc, h, buf, rs) -> {
            var state = buf.readNbt();
            mc.execute(() -> ClientHandlers.menu(state));
        });
        ClientPlayNetworking.registerGlobalReceiver(Network.SYNC, (mc, h, buf, rs) -> {
            var m = Network.SyncCharacter.decode(buf);
            mc.execute(() -> ClientHandlers.sync(m.player(), m.data()));
        });
    }

    public static void toggleWorn(int what) {
        FriendlyByteBuf b = PacketByteBufs.create();
        b.writeByte(what);
        ClientPlayNetworking.send(Network.TOGGLE, b);
    }

    public static void menuAction(net.minecraft.nbt.CompoundTag a) {
        FriendlyByteBuf b = PacketByteBufs.create();
        b.writeNbt(a);
        ClientPlayNetworking.send(Network.ACTION, b);
    }

    public static void save(CharacterData d) {
        FriendlyByteBuf b = PacketByteBufs.create();
        new Network.SaveCharacter(d).encode(b);
        ClientPlayNetworking.send(Network.SAVE, b);
    }
}
