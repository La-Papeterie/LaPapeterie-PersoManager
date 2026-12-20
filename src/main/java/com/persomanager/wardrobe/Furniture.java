package com.persomanager.wardrobe;

import com.persomanager.PersoManager;
import com.persomanager.clothing.ClothingSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/** Enregistrement de l'armoire et des dressings. */
public final class Furniture {
    private Furniture() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, PersoManager.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, PersoManager.MODID);
    public static final List<RegistryObject<Item>> ALL = new ArrayList<>();

    static {
        add("armoire", null);
        add("dressing_hauts", ClothingSlot.TOP);
        add("dressing_bas", ClothingSlot.LEGS);
        add("dressing_chaussures", ClothingSlot.FEET);
        add("dressing_chapeaux", ClothingSlot.HEAD);
    }

    private static void add(String name, ClothingSlot slot) {
        RegistryObject<Block> b = BLOCKS.register(name, () -> new ClothesBlock(slot,
                BlockBehaviour.Properties.of().strength(2.5f, slot == null ? 3f : 3600000f).sound(SoundType.WOOD).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
        ALL.add(ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties())));
    }
}
