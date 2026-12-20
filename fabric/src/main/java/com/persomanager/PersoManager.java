package com.persomanager;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

public class PersoManager implements ModInitializer {
    public static final String MODID = "persomanager";

    @Override
    public void onInitialize() {
        Network.register();
        com.persomanager.wardrobe.Furniture.BLOCKS.register();
        com.persomanager.wardrobe.Furniture.ITEMS.register();
        com.persomanager.clothing.Clothes.register();
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> PersoCommand.register(d));
        ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
            ServerPlayer p = h.player;
            ServerLogic.refresh(p);
            ServerLogic.checkRevoked(p);
            com.persomanager.wardrobe.Wardrobe.migrate(p);
            com.persomanager.wardrobe.Wardrobe.dress(p);
            if (!CharacterStore.get(p).created) ServerLogic.openEditor(p);
        });
        ServerPlayerEvents.COPY_FROM.register((old, p, alive) -> ((com.persomanager.PersistentData) p).persomanager$data()
                .put("PlayerPersisted", ((com.persomanager.PersistentData) old).persomanager$data().getCompound("PlayerPersisted")));
        ServerPlayerEvents.AFTER_RESPAWN.register((old, p, alive) -> ServerLogic.refresh(p));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> ServerLogic.refresh(p));
        EntityTrackingEvents.START_TRACKING.register((target, viewer) -> {
            if (target instanceof ServerPlayer t)
                Network.sendTo(viewer, new Network.SyncCharacter(t.getUUID(), CharacterStore.get(t)));
        });
        UseEntityCallback.EVENT.register(com.persomanager.clothing.ClothingEvents::onInteract);
    }
}
