package com.persomanager;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod(PersoManager.MODID)
public class PersoManager {
    public static final String MODID = "persomanager";

    public PersoManager() {
        Network.register();
        com.persomanager.clothing.Clothes.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        var bus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
        com.persomanager.wardrobe.Furniture.BLOCKS.register(bus);
        com.persomanager.wardrobe.Furniture.ITEMS.register(bus);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) { PersoCommand.register(e.getDispatcher()); }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ServerLogic.refresh(p);
        ServerLogic.checkRevoked(p);
        com.persomanager.wardrobe.Wardrobe.migrate(p);
        com.persomanager.wardrobe.Wardrobe.dress(p);
        if (!CharacterStore.get(p).created) ServerLogic.openEditor(p);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) ServerLogic.refresh(p);
    }

    @SubscribeEvent
    public void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) ServerLogic.refresh(p);
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer target && e.getEntity() instanceof ServerPlayer viewer)
            Network.sendTo(viewer, new Network.SyncCharacter(target.getUUID(), CharacterStore.get(target)));
    }

    /**
     * Hauteur des yeux proportionnelle à la taille du personnage (client et serveur).
     * La hitbox, elle, est calculée par {@link com.persomanager.mixin.PlayerMixin} : un personnage de moins de
     * 1,5 bloc passe debout sous 1,5 bloc, et le jeu ne force plus jamais la position « crawl ».
     */
    @SubscribeEvent
    public void onSize(EntityEvent.Size e) {
        if (!(e.getEntity() instanceof Player p)) return;
        // La hitbox est déjà à l'échelle (PlayerMixin.getDimensions) : seuls les yeux restent à ajuster.
        CharacterData d = PlayerSize.data(p);
        if (d == null || (d.height == 1f && d.width == 1f)) return;
        e.setNewEyeHeight(e.getNewEyeHeight() * PlayerSize.eyeScale(d, e.getPose(), e.getNewSize()));
    }

    /** Nom RP (prénom nom) affiché au-dessus de la tête et dans le chat. */
    @SubscribeEvent
    public void onNameFormat(PlayerEvent.NameFormat e) {
        CharacterData d = CharacterStore.get(e.getEntity());
        if (d != null && !d.rpName().isEmpty()) e.setDisplayname(Component.literal(d.rpName()));
    }

    @SubscribeEvent
    public void onTabName(PlayerEvent.TabListNameFormat e) {
        CharacterData d = CharacterStore.get(e.getEntity());
        if (d != null && !d.rpName().isEmpty())
            e.setDisplayName(Component.literal(d.rpName() + " (" + e.getEntity().getGameProfile().getName() + ")"));
    }
}
