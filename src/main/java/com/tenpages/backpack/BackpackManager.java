package com.tenpages.backpack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Stores every player's pages and builds the 54-slot (double chest) GUI.
 * Slots 0-44 of each page hold items; the bottom row (45-53) is the navigation bar.
 */
public final class BackpackManager {

    public static final int SLOTS_PER_PAGE = 45;
    public static final int PREV_SLOT = 45;
    public static final int INFO_SLOT = 49;
    public static final int NEXT_SLOT = 53;

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private final TenPagesBackpack plugin;
    private final File dataDir;
    private final Map<UUID, Pack> cache = new HashMap<>();

    static final class Pack {
        final Map<Integer, ItemStack[]> pages = new TreeMap<>();
        boolean dirty;

        ItemStack[] page(int index) {
            return pages.computeIfAbsent(index, k -> new ItemStack[SLOTS_PER_PAGE]);
        }
    }

    public BackpackManager(TenPagesBackpack plugin) {
        this.plugin = plugin;
        this.dataDir = new File(plugin.getDataFolder(), "data");
        if (!dataDir.exists() && !dataDir.mkdirs()) {
            plugin.getLogger().warning("Could not create " + dataDir);
        }
    }

    public int pageCount() {
        return Math.max(1, Math.min(100, plugin.getConfig().getInt("pages", 10)));
    }

    // ------------------------------------------------------------------ GUI

    public void open(Player player, int page) {
        int total = pageCount();
        int p = Math.max(0, Math.min(total - 1, page));

        Pack pack = pack(player.getUniqueId());
        BackpackHolder holder = new BackpackHolder(player.getUniqueId(), p);
        Inventory inv = Bukkit.createInventory(holder, 54, title(p, total));
        holder.setInventory(inv);

        ItemStack[] items = pack.page(p);
        for (int i = 0; i < SLOTS_PER_PAGE; i++) {
            inv.setItem(i, items[i]);
        }
        buildNavBar(inv, p, total);
        player.openInventory(inv);
    }

    private Component title(int page, int total) {
        String raw = plugin.getConfig().getString("title", "&8Backpack &7(Page {page}/{pages})");
        raw = raw.replace("{page}", String.valueOf(page + 1)).replace("{pages}", String.valueOf(total));
        return LEGACY.deserialize(raw);
    }

    private void buildNavBar(Inventory inv, int page, int total) {
        ItemStack filler = named(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = SLOTS_PER_PAGE; i < 54; i++) {
            inv.setItem(i, filler.clone());
        }
        if (page > 0) {
            inv.setItem(PREV_SLOT, named(Material.ARROW, "&e\u00AB Previous page"));
        }
        if (page < total - 1) {
            inv.setItem(NEXT_SLOT, named(Material.ARROW, "&eNext page \u00BB"));
        }
        inv.setItem(INFO_SLOT, named(Material.PAPER, "&7Page &f" + (page + 1) + "&7/&f" + total));
    }

    private ItemStack named(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(LEGACY.deserialize(name).decoration(TextDecoration.ITALIC, false));
        item.setItemMeta(meta);
        return item;
    }

    // ------------------------------------------------------------------ saving

    /** Copies the item slots of an open backpack page into memory and writes the player's file. */
    public void saveFromInventory(BackpackHolder holder, Inventory inv) {
        Pack pack = pack(holder.owner());
        ItemStack[] items = new ItemStack[SLOTS_PER_PAGE];
        for (int i = 0; i < SLOTS_PER_PAGE; i++) {
            ItemStack it = inv.getItem(i);
            items[i] = (it == null || it.isEmpty()) ? null : it.clone();
        }
        pack.pages.put(holder.page(), items);
        pack.dirty = true;
        flush(holder.owner());
    }

    /** Saves every backpack that is currently open (used by the autosave and on shutdown). */
    public void saveAllOpenViews() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            Inventory top = player.getOpenInventory().getTopInventory();
            if (top.getHolder(false) instanceof BackpackHolder holder) {
                saveFromInventory(holder, top);
            }
        }
    }

    public void unload(UUID id) {
        flush(id);
        cache.remove(id);
    }

    public void flushAll() {
        for (UUID id : new java.util.ArrayList<>(cache.keySet())) {
            flush(id);
        }
    }

    private void flush(UUID id) {
        Pack pack = cache.get(id);
        if (pack == null || !pack.dirty) {
            return;
        }
        YamlConfiguration cfg = new YamlConfiguration();
        for (Map.Entry<Integer, ItemStack[]> entry : pack.pages.entrySet()) {
            ItemStack[] items = entry.getValue();
            if (isEmpty(items)) {
                continue;
            }
            ItemStack[] toWrite = new ItemStack[items.length];
            for (int i = 0; i < items.length; i++) {
                toWrite[i] = items[i] == null ? new ItemStack(Material.AIR) : items[i];
            }
            byte[] bytes = ItemStack.serializeItemsAsBytes(toWrite);
            cfg.set("pages." + entry.getKey(), Base64.getEncoder().encodeToString(bytes));
        }

        Path target = new File(dataDir, id + ".yml").toPath();
        Path temp = new File(dataDir, id + ".yml.tmp").toPath();
        try {
            cfg.save(temp.toFile());
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicFailed) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            pack.dirty = false;
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not save backpack for " + id, ex);
        }
    }

    private static boolean isEmpty(ItemStack[] items) {
        for (ItemStack it : items) {
            if (it != null && !it.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ loading

    private Pack pack(UUID id) {
        return cache.computeIfAbsent(id, this::load);
    }

    private Pack load(UUID id) {
        Pack pack = new Pack();
        File file = new File(dataDir, id + ".yml");
        if (!file.exists()) {
            return pack;
        }
        try {
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
            var section = cfg.getConfigurationSection("pages");
            if (section == null) {
                return pack;
            }
            for (String key : section.getKeys(false)) {
                int index = Integer.parseInt(key);
                byte[] bytes = Base64.getDecoder().decode(section.getString(key, ""));
                ItemStack[] stored = ItemStack.deserializeItemsFromBytes(bytes);
                ItemStack[] items = new ItemStack[SLOTS_PER_PAGE];
                for (int i = 0; i < Math.min(stored.length, SLOTS_PER_PAGE); i++) {
                    ItemStack it = stored[i];
                    items[i] = (it == null || it.isEmpty()) ? null : it;
                }
                pack.pages.put(index, items);
            }
        } catch (Exception ex) {
            // Never overwrite a file we could not read: move it aside so nothing is lost.
            plugin.getLogger().log(Level.SEVERE, "Could not read backpack file " + file.getName()
                    + ", moving it aside as .corrupt", ex);
            File aside = new File(dataDir, id + ".yml.corrupt-" + System.currentTimeMillis());
            if (!file.renameTo(aside)) {
                plugin.getLogger().severe("Could not move " + file.getName() + " aside!");
            }
            return new Pack();
        }
        return pack;
    }
}
