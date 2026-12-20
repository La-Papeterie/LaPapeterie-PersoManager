package com.persomanager;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.UUID;
import java.util.function.Supplier;

public final class Network {
    private static final String VERSION = "6";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(PersoManager.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private Network() {}

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(OpenEditor.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenEditor::encode).decoder(OpenEditor::decode).consumerMainThread(OpenEditor::handle).add();
        CHANNEL.messageBuilder(SyncCharacter.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncCharacter::encode).decoder(SyncCharacter::decode).consumerMainThread(SyncCharacter::handle).add();
        CHANNEL.messageBuilder(SaveCharacter.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SaveCharacter::encode).decoder(SaveCharacter::decode).consumerMainThread(SaveCharacter::handle).add();
        CHANNEL.messageBuilder(ToggleWorn.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ToggleWorn::encode).decoder(ToggleWorn::decode).consumerMainThread(ToggleWorn::handle).add();
        CHANNEL.messageBuilder(Menu.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Menu::encode).decoder(Menu::decode).consumerMainThread(Menu::handle).add();
        CHANNEL.messageBuilder(MenuAction.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(MenuAction::encode).decoder(MenuAction::decode).consumerMainThread(MenuAction::handle).add();
    }

    public static void sendTo(ServerPlayer p, Object msg) { CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), msg); }

    /** Envoie l'apparence de {@code p} à lui-même et à tous ceux qui le voient. */
    public static void syncAround(ServerPlayer p) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new SyncCharacter(p.getUUID(), CharacterStore.get(p)));
    }

    public static void sendMenu(ServerPlayer p, net.minecraft.nbt.CompoundTag state) { sendTo(p, new Menu(state)); }

    // ---- Paquets ----

    /** État du menu de l'armoire ou d'un dressing. */
    public record Menu(net.minecraft.nbt.CompoundTag state) {
        void encode(FriendlyByteBuf b) { b.writeNbt(state); }
        static Menu decode(FriendlyByteBuf b) { return new Menu(b.readNbt()); }
        void handle(Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.persomanager.client.ClientHandlers.menu(state));
            ctx.get().setPacketHandled(true);
        }
    }

    public record MenuAction(net.minecraft.nbt.CompoundTag action) {
        void encode(FriendlyByteBuf b) { b.writeNbt(action); }
        static MenuAction decode(FriendlyByteBuf b) { return new MenuAction(b.readNbt()); }
        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) com.persomanager.wardrobe.Wardrobe.action(p, action);
            ctx.get().setPacketHandled(true);
        }
    }

    public record OpenEditor(CharacterData data, boolean firstTime) {
        void encode(FriendlyByteBuf b) { data.write(b); b.writeBoolean(firstTime); }
        static OpenEditor decode(FriendlyByteBuf b) { return new OpenEditor(CharacterData.read(b), b.readBoolean()); }
        void handle(Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.persomanager.client.ClientHandlers.openEditor(data, firstTime));
            ctx.get().setPacketHandled(true);
        }
    }

    public record SyncCharacter(UUID player, CharacterData data) {
        void encode(FriendlyByteBuf b) { b.writeUUID(player); data.write(b); }
        static SyncCharacter decode(FriendlyByteBuf b) { return new SyncCharacter(b.readUUID(), CharacterData.read(b)); }
        void handle(Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.persomanager.client.ClientHandlers.sync(player, data));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Touche capuche (0) ou couvre-chef (1). */
    public record ToggleWorn(int what) {
        void encode(FriendlyByteBuf b) { b.writeByte(what); }
        static ToggleWorn decode(FriendlyByteBuf b) { return new ToggleWorn(b.readByte()); }
        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) com.persomanager.clothing.ClothingItem.toggleWorn(p, what);
            ctx.get().setPacketHandled(true);
        }
    }

    public record SaveCharacter(CharacterData data) {
        void encode(FriendlyByteBuf b) { data.write(b); }
        static SaveCharacter decode(FriendlyByteBuf b) { return new SaveCharacter(CharacterData.read(b)); }
        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ServerLogic.applyFromClient(p, data);
            ctx.get().setPacketHandled(true);
        }
    }

}
