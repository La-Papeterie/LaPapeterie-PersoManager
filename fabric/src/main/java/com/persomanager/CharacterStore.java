package com.persomanager;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Serveur : stockage dans les données persistantes du joueur (survit à la mort). Client : cache reçu du serveur. */
public final class CharacterStore {
    private static final String KEY = "persomanager";
    private static final Map<UUID, CharacterData> CLIENT = new ConcurrentHashMap<>();
    /** Aperçu en cours dans l'éditeur (client, joueur local uniquement). */
    public static volatile CharacterData preview;
    public static volatile UUID previewOwner;

    private CharacterStore() {}

    /** Apparence de n'importe quelle entité : joueurs, ou PNJ d'autres mods enregistrés auprès de {@link com.persomanager.api.PersoApi}. */
    public static CharacterData of(net.minecraft.world.entity.LivingEntity e) {
        if (e instanceof Player p) return get(p);
        return com.persomanager.api.PersoApi.lookOf(e);
    }

    public static CharacterData get(Player p) {
        if (p.level() != null && p.level().isClientSide) {
            if (preview != null && p.getUUID().equals(previewOwner)) return preview;
            return CLIENT.get(p.getUUID());
        }
        CompoundTag persisted = ((com.persomanager.PersistentData) p).persomanager$data().getCompound("PlayerPersisted");
        return CharacterData.load(persisted.getCompound(KEY));
    }

    public static void save(Player p, CharacterData d) {
        CompoundTag root = ((com.persomanager.PersistentData) p).persomanager$data();
        CompoundTag persisted = root.getCompound("PlayerPersisted");
        persisted.put(KEY, d.save());
        root.put("PlayerPersisted", persisted);
    }

    /** Apparence reçue du serveur pour ce joueur, même s'il n'est plus à portée (client). */
    public static CharacterData getClient(UUID id) { return CLIENT.get(id); }
    public static void putClient(UUID id, CharacterData d) { CLIENT.put(id, d); }
    public static void clearClient() { CLIENT.clear(); preview = null; previewOwner = null; }
}
