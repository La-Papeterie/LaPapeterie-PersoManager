package com.persomanager.clothing;

import com.persomanager.PersoManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Habiller un PNJ humain (citoyen MineColonies, zombie…) : clic droit avec un vêtement pour le lui mettre
 * (l'ancien revient au joueur). Accroupi main vide : on lui retire le dernier vêtement (chaussures, bas, haut, tête).
 */
@Mod.EventBusSubscriber(modid = PersoManager.MODID)
public final class ClothingEvents {
    private ClothingEvents() {}

    private static boolean hasSlots(LivingEntity e) {
        return CuriosApi.getCuriosInventory(e).resolve().flatMap(h -> h.getStacksHandler(ClothingSlot.TOP.curiosId)).isPresent();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof LivingEntity target) || target instanceof Player) return;
        Player p = e.getEntity();
        ItemStack held = e.getItemStack();
        boolean dress = held.getItem() instanceof ClothingItem hi && !Layers.isUnder(hi.id);
        boolean undress = held.isEmpty() && p.isShiftKeyDown();
        if (!dress && !undress) return;
        if (!hasSlots(target) || !p.hasPermissions(2)) return; // habiller un PNJ : admins seulement
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(p.level().isClientSide));
        if (p.level().isClientSide) return;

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
                return;
            }
            p.displayClientMessage(Component.literal("Ce personnage ne porte aucun vêtement."), true);
        }
    }
}
