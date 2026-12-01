package com.tenpages.backpack;

import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.List;

/** The craftable backpack item: a brown leather horse armor that opens the player's backpack. */
public final class BackpackItem {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();
    private static final Material MATERIAL = Material.LEATHER_HORSE_ARMOR;

    private final NamespacedKey markerKey;
    private final NamespacedKey recipeKey;

    public BackpackItem(Plugin plugin) {
        this.markerKey = new NamespacedKey(plugin, "backpack_item");
        this.recipeKey = new NamespacedKey(plugin, "backpack");
    }

    public NamespacedKey recipeKey() {
        return recipeKey;
    }

    public ItemStack create() {
        ItemStack item = new ItemStack(MATERIAL);
        LeatherArmorMeta meta = (LeatherArmorMeta) item.getItemMeta();
        meta.setColor(Color.fromRGB(0x8B5A2B));
        meta.displayName(LEGACY.deserialize("&6Backpack").decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                LEGACY.deserialize("&7Right-click to open your backpack").decoration(TextDecoration.ITALIC, false)));
        meta.getPersistentDataContainer().set(markerKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isBackpack(ItemStack item) {
        if (item == null || item.getType() != MATERIAL || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(markerKey, PersistentDataType.BYTE);
    }

    /** One chest in the middle, 8 leather around it. */
    public ShapedRecipe recipe() {
        ShapedRecipe recipe = new ShapedRecipe(recipeKey, create());
        recipe.shape("LLL", "LCL", "LLL");
        recipe.setIngredient('L', Material.LEATHER);
        recipe.setIngredient('C', Material.CHEST);
        return recipe;
    }
}
