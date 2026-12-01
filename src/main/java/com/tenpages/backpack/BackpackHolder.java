package com.tenpages.backpack;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

/** Marks an inventory as a backpack page and remembers whose it is and which page it shows. */
public final class BackpackHolder implements InventoryHolder {

    private final UUID owner;
    private final int page;
    private Inventory inventory;

    public BackpackHolder(UUID owner, int page) {
        this.owner = owner;
        this.page = page;
    }

    public UUID owner() {
        return owner;
    }

    public int page() {
        return page;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
