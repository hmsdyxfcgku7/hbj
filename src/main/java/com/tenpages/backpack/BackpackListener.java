package com.tenpages.backpack;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public final class BackpackListener implements Listener {

    private final TenPagesBackpack plugin;
    private final BackpackManager manager;
    private final BackpackItem backpackItem;

    public BackpackListener(TenPagesBackpack plugin, BackpackManager manager, BackpackItem backpackItem) {
        this.plugin = plugin;
        this.manager = manager;
        this.backpackItem = backpackItem;
    }

    // ------------------------------------------------------------------ the item

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().discoverRecipe(backpackItem.recipeKey());
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!backpackItem.isBackpack(event.getItem())) {
            return;
        }
        event.setCancelled(true);

        Player player = event.getPlayer();
        if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof BackpackHolder) {
            return;
        }
        if (!player.hasPermission("tenpages.use")) {
            return;
        }
        manager.open(player, 0);
    }

    /** Stops the leather horse armor from being equipped on a horse by right-clicking it. */
    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        ItemStack held = event.getPlayer().getInventory().getItem(event.getHand());
        if (backpackItem.isBackpack(held)) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------ the GUI

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder(false) instanceof BackpackHolder holder)) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        // Anything done to the bottom row (navigation bar) is blocked.
        if (event.getClickedInventory() == top && event.getRawSlot() >= BackpackManager.SLOTS_PER_PAGE) {
            event.setCancelled(true);
            int slot = event.getRawSlot();
            int total = manager.pageCount();
            if (slot == BackpackManager.PREV_SLOT && holder.page() > 0) {
                switchPage(player, holder, top, holder.page() - 1);
            } else if (slot == BackpackManager.NEXT_SLOT && holder.page() < total - 1) {
                switchPage(player, holder, top, holder.page() + 1);
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder(false) instanceof BackpackHolder)) {
            return;
        }
        for (int raw : event.getRawSlots()) {
            if (raw >= BackpackManager.SLOTS_PER_PAGE && raw < top.getSize()) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        Inventory inv = event.getInventory();
        if (inv.getHolder(false) instanceof BackpackHolder holder) {
            manager.saveFromInventory(holder, inv);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Inventory top = player.getOpenInventory().getTopInventory();
        if (top.getHolder(false) instanceof BackpackHolder holder) {
            manager.saveFromInventory(holder, top);
        }
        UUID id = player.getUniqueId();
        // One tick later, so a close event fired during the disconnect cannot re-create the cache entry.
        Bukkit.getScheduler().runTask(plugin, () -> manager.unload(id));
    }

    private void switchPage(Player player, BackpackHolder holder, Inventory top, int newPage) {
        manager.saveFromInventory(holder, top);
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                manager.open(player, newPage);
            }
        });
    }
}
