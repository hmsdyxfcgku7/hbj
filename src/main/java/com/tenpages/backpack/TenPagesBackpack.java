package com.tenpages.backpack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class TenPagesBackpack extends JavaPlugin implements TabExecutor {

    private BackpackManager manager;
    private BackpackItem backpackItem;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        manager = new BackpackManager(this);
        backpackItem = new BackpackItem(this);

        getServer().addRecipe(backpackItem.recipe());
        getServer().getPluginManager().registerEvents(new BackpackListener(this, manager, backpackItem), this);

        var command = getCommand("backpack");
        if (command != null) {
            command.setExecutor(this);
            command.setTabCompleter(this);
        }

        // Safety net: every 5 minutes, write out any backpack someone has open.
        getServer().getScheduler().runTaskTimer(this, manager::saveAllOpenViews, 6000L, 6000L);
    }

    @Override
    public void onDisable() {
        if (backpackItem != null) {
            getServer().removeRecipe(backpackItem.recipeKey());
        }
        if (manager != null) {
            manager.saveAllOpenViews();
            manager.flushAll();
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can open a backpack.", NamedTextColor.RED));
            return true;
        }
        if (!player.hasPermission("tenpages.use")) {
            player.sendMessage(Component.text("You don't have permission to use the backpack.", NamedTextColor.RED));
            return true;
        }
        if (getConfig().getBoolean("require-item-for-command", false) && !carriesBackpack(player)) {
            player.sendMessage(Component.text(
                    "You need a backpack item first: a chest in the middle of a crafting table with 8 leather around it.",
                    NamedTextColor.RED));
            return true;
        }

        int page = 0;
        if (args.length > 0) {
            try {
                page = Integer.parseInt(args[0]) - 1;
            } catch (NumberFormatException ex) {
                player.sendMessage(Component.text("Usage: /" + label + " [page 1-" + manager.pageCount() + "]",
                        NamedTextColor.RED));
                return true;
            }
        }
        manager.open(player, page);
        return true;
    }

    private boolean carriesBackpack(Player player) {
        for (ItemStack stack : player.getInventory().getContents()) {
            if (backpackItem.isBackpack(stack)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (int i = 1; i <= manager.pageCount(); i++) {
                String s = String.valueOf(i);
                if (s.startsWith(args[0])) {
                    out.add(s);
                }
            }
        }
        return out;
    }
}
