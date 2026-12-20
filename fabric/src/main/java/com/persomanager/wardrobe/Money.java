package com.persomanager.wardrobe;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** La Papeterie - Économie, sans dépendance de compilation. Sans ce mod, les dressings sont gratuits. */
final class Money {
    private Money() {}

    private static Class<?> api() {
        try {
            return Class.forName("fr.lapapeterie.economie.bank.EconomyAPI");
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    private static Class<?> account(ServerPlayer p) throws ReflectiveOperationException {
        Class<?> api = api();
        if (api != null)
            api.getMethod("ensureAccount", UUID.class, String.class).invoke(null, p.getUUID(), p.getGameProfile().getName());
        return api;
    }

    /** Solde en centimes, -1 sans le mod d'économie. */
    static long balance(ServerPlayer p) {
        try {
            Class<?> api = account(p);
            return api == null ? -1 : (long) api.getMethod("getBalance", UUID.class).invoke(null, p.getUUID());
        } catch (Exception e) {
            LogUtils.getLogger().warn("Solde illisible : {}", e.toString());
            return 0;
        }
    }

    static boolean pay(ServerPlayer p, long cents, String label) {
        try {
            Class<?> api = account(p);
            return api == null || (boolean) api.getMethod("withdraw", UUID.class, long.class, String.class).invoke(null, p.getUUID(), cents, label);
        } catch (Exception e) {
            LogUtils.getLogger().warn("Paiement impossible : {}", e.toString());
            return false;
        }
    }
}
