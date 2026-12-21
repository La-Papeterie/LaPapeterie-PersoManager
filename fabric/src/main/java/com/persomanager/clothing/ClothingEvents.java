package com.persomanager.clothing;

import com.persomanager.PersoManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Habiller un PNJ humain (citoyen MineColonies, zombie…) : clic droit avec un vêtement pour le lui mettre
 * (l'ancien revient au joueur). Accroupi main vide : on lui retire le dernier vêtement (chaussures, bas, haut, tête).
 */
public final class ClothingEvents {
    private ClothingEvents() {}

    public static InteractionResult onInteract(Player p, net.minecraft.world.level.Level level, net.minecraft.world.InteractionHand hand,
            net.minecraft.world.entity.Entity ent, net.minecraft.world.phys.EntityHitResult hit) {
        if (!(ent instanceof LivingEntity target) || target instanceof Player || p.isSpectator()) return InteractionResult.PASS;
        ItemStack held = p.getItemInHand(hand);
        boolean dress = held.getItem() instanceof ClothingItem hi && !Layers.isUnder(hi.id);
        boolean undress = held.isEmpty() && p.isShiftKeyDown();
        if (!dress && !undress) return InteractionResult.PASS;
        if (!Clothes.hasSlots(target) || !p.hasPermissions(2)) return InteractionResult.PASS; // habiller un PNJ : admins seulement
        if (p.level().isClientSide) return InteractionResult.SUCCESS;

        if (dress) {
            ClothingItem ci = (ClothingItem) held.getItem();
            ItemStack old = Clothes.worn(target, ci.slot);
            Clothes.equip(target, ci.slot, held.split(1));
            if (!old.isEmpty() && !p.getInventory().add(old)) p.drop(old, false);
            target.level().playSound(null, target.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.NEUTRAL, 1f, 1f);
        } else {
            ClothingSlot[] order = {ClothingSlot.FEET, ClothingSlot.LEGS, ClothingSlot.TOP, ClothingSlot.HEAD};
            for (ClothingSlot s : order) {
                ItemStack old = Clothes.worn(target, s);
                if (old.isEmpty()) continue;
                Clothes.equip(target, s, ItemStack.EMPTY);
                if (!p.getInventory().add(old)) p.drop(old, false);
                target.level().playSound(null, target.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.NEUTRAL, 1f, 0.8f);
                return InteractionResult.SUCCESS;
            }
            p.displayClientMessage(Component.literal("Ce personnage ne porte aucun vêtement."), true);
        }
        return InteractionResult.SUCCESS;
    }
}
