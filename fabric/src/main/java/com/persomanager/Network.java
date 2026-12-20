package com.persomanager;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public final class Network {
    public static final ResourceLocation OPEN = new ResourceLocation(PersoManager.MODID, "open_editor");
    public static final ResourceLocation SYNC = new ResourceLocation(PersoManager.MODID, "sync");
    public static final ResourceLocation SAVE = new ResourceLocation(PersoManager.MODID, "save");
    public static final ResourceLocation TOGGLE = new ResourceLocation(PersoManager.MODID, "toggle_worn");

    public static final ResourceLocation MENU = new ResourceLocation(PersoManager.MODID, "menu");
    public static final ResourceLocation ACTION = new ResourceLocation(PersoManager.MODID, "menu_action");

    private Network() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SAVE, (server, p, h, buf, rs) -> {
            CharacterData d = CharacterData.read(buf);
            server.execute(() -> ServerLogic.applyFromClient(p, d));
        });
        ServerPlayNetworking.registerGlobalReceiver(ACTION, (server, p, h, buf, rs) -> {
            var a = buf.readNbt();
            server.execute(() -> com.persomanager.wardrobe.Wardrobe.action(p, a));
        });
        ServerPlayNetworking.registerGlobalReceiver(TOGGLE, (server, p, h, buf, rs) -> {
            int what = buf.readByte();
            server.execute(() -> com.persomanager.clothing.ClothingItem.toggleWorn(p, what));
        });
    }

    public static void sendTo(ServerPlayer p, Object msg) {
        FriendlyByteBuf b = PacketByteBufs.create();
        if (msg instanceof OpenEditor m) { m.encode(b); ServerPlayNetworking.send(p, OPEN, b); }
        else if (msg instanceof SyncCharacter m) { m.encode(b); ServerPlayNetworking.send(p, SYNC, b); }
    }

    /** Envoie l'apparence de {@code p} à lui-même et à tous ceux qui le voient. */
    public static void syncAround(ServerPlayer p) {
        SyncCharacter m = new SyncCharacter(p.getUUID(), CharacterStore.get(p));
        sendTo(p, m);
        for (ServerPlayer o : PlayerLookup.tracking(p)) if (o != p) sendTo(o, m);
    }

    public static void sendMenu(ServerPlayer p, net.minecraft.nbt.CompoundTag state) {
        FriendlyByteBuf b = PacketByteBufs.create();
        b.writeNbt(state);
        ServerPlayNetworking.send(p, MENU, b);
    }

    // ---- Paquets ----

    public record OpenEditor(CharacterData data, boolean firstTime) {
        public void encode(FriendlyByteBuf b) { data.write(b); b.writeBoolean(firstTime); }
        public static OpenEditor decode(FriendlyByteBuf b) { return new OpenEditor(CharacterData.read(b), b.readBoolean()); }
    }

    public record SyncCharacter(UUID player, CharacterData data) {
        public void encode(FriendlyByteBuf b) { b.writeUUID(player); data.write(b); }
        public static SyncCharacter decode(FriendlyByteBuf b) { return new SyncCharacter(b.readUUID(), CharacterData.read(b)); }
    }

    public record SaveCharacter(CharacterData data) {
        public void encode(FriendlyByteBuf b) { data.write(b); }
    }
}
