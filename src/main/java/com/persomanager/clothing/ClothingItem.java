package com.persomanager.clothing;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/** Vêtement : se range dans son emplacement Curios (inventaire &gt; onglet Curios), ou s'enfile par clic droit. */
public class ClothingItem extends Item implements ICurioItem {
    public final ClothingSlot slot;
    public final String id;

    public ClothingItem(ClothingSlot slot, String id, Properties props) {
        super(props);
        this.slot = slot;
        this.id = id;
    }

    // Un joueur ne met, ne change et ne retire ses vêtements qu'à l'armoire (le serveur les pose directement).
    @Override
    public boolean canEquipFromUse(SlotContext ctx, ItemStack stack) { return false; }

    @Override
    public boolean canEquip(SlotContext ctx, ItemStack stack) { return !(ctx.entity() instanceof net.minecraft.world.entity.player.Player); }

    @Override
    public boolean canUnequip(SlotContext ctx, ItemStack stack) { return !(ctx.entity() instanceof net.minecraft.world.entity.player.Player); }

    @NotNull
    @Override
    public ICurio.SoundInfo getEquipSound(SlotContext ctx, ItemStack stack) {
        return new ICurio.SoundInfo(SoundEvents.ARMOR_EQUIP_LEATHER, 1f, 1f);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Vêtement — " + slot.label).withStyle(ChatFormatting.GRAY));
        String brand = Clothes.BRAND.get(id);
        if (brand != null) tip.add(Component.literal("Marque : " + brand).withStyle(ChatFormatting.GOLD));
        tip.add(Component.translatable("tooltip.persomanager.collect").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Sweats à capuche : Maj + clic droit relève ou baisse la capuche (gardé sur l'objet). */
    public boolean hoodable() { return hasHood(id); }

    public static boolean hasHood(String id) { return id.matches("(sweat|veste_tech|veste_adidos|veste_lezard|veste_volta).*"); }

    /** Casquette rangée (touche) : reste dans son emplacement mais n'est plus dessinée. */
    public static boolean stowed(ItemStack stack) {
        return stack.getItem() instanceof ClothingItem && stack.hasTag() && stack.getTag().getBoolean("Rangee");
    }

    /** Touche du joueur : 0 = relever/baisser la capuche du haut porté, 1 = mettre/enlever le couvre-chef porté. */
    public static void toggleWorn(net.minecraft.server.level.ServerPlayer p, int what) {
        toggle(p, what == 0 ? ClothingSlot.TOP : ClothingSlot.HEAD, what == 0 ? "Capuche" : "Rangee");
    }

    /** Bascule un état (capuche, couvre-chef rangé, visière) du vêtement porté. */
    public static void toggle(net.minecraft.server.level.ServerPlayer p, ClothingSlot slot, String key) {
        ItemStack worn = Clothes.worn(p, slot);
        if (!(worn.getItem() instanceof ClothingItem ci)) { p.displayClientMessage(Component.literal(slot == ClothingSlot.TOP ? "Aucun haut porté" : "Aucun couvre-chef porté"), true); return; }
        if (key.equals("Capuche") && Layers.hoodId(worn).isEmpty()) { p.displayClientMessage(Component.literal("Ce haut n'a pas de capuche"), true); return; }
        if (key.equals("Envers") && !ci.reversible()) { p.displayClientMessage(Component.literal("Ce couvre-chef n'a pas de visière"), true); return; }
        ItemStack s = worn.copy();
        boolean on = !s.getOrCreateTag().getBoolean(key);
        s.getOrCreateTag().putBoolean(key, on);
        Clothes.equip(p, slot, s);
        p.displayClientMessage(Component.literal(switch (key) {
            case "Capuche" -> on ? "Capuche relevée" : "Capuche baissée";
            case "Envers" -> on ? "Casquette tournée" : "Casquette remise droite";
            default -> on ? "Couvre-chef enlevé" : "Couvre-chef remis";
        }), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.1f);
    }

    public static boolean hooded(ItemStack stack) {
        return !Layers.hoodId(stack).isEmpty() && stack.hasTag() && stack.getTag().getBoolean("Capuche");
    }

    /** Casquettes : Maj + clic droit les tourne (visière devant ou derrière) ; l'état est gardé sur l'objet. */
    public boolean reversible() { return id.startsWith("casquette"); }

    public static boolean reversed(ItemStack stack) {
        return stack.getItem() instanceof ClothingItem ci && ci.reversible() && stack.hasTag() && stack.getTag().getBoolean("Envers");
    }

    /** Clic droit : le vêtement (créatif, don d'un admin, trouvé dans un coffre) rejoint la collection du joueur. */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof net.minecraft.server.level.ServerPlayer p) {
            if (com.persomanager.wardrobe.Wardrobe.give(p, id)) {
                if (!p.isCreative()) stack.shrink(1);
                p.displayClientMessage(Component.translatable("msg.persomanager.added", Clothes.name(id)), true);
                p.playNotifySound(SoundEvents.ARMOR_EQUIP_LEATHER, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.2f);
            } else p.displayClientMessage(Component.translatable("msg.persomanager.already"), true);
        }
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
