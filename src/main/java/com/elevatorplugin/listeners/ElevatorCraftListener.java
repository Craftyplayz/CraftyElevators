package com.elevatorplugin.listeners;

import com.elevatorplugin.ElevatorPlugin;
import org.bukkit.Keyed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

public class ElevatorCraftListener implements Listener {

    private final ElevatorPlugin plugin;

    public ElevatorCraftListener(ElevatorPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean isElevatorRecipe(Recipe recipe) {
        return recipe instanceof Keyed keyed && keyed.getKey().equals(plugin.getElevatorManager().getRecipeKey());
    }

    // Result takes the material of the centre block; hidden if the player lacks elevator.craft
    @EventHandler
    public void onPrepare(PrepareItemCraftEvent event) {
        if (!isElevatorRecipe(event.getRecipe())) return;
        CraftingInventory inv = event.getInventory();
        ItemStack centre = inv.getMatrix()[4];

        if (centre == null
                || plugin.getElevatorManager().isElevatorItem(centre)
                || !event.getView().getPlayer().hasPermission("elevator.craft")) {
            inv.setResult(null);
            return;
        }
        inv.setResult(plugin.getElevatorManager().createElevatorItem(
                centre.getType(), plugin.getConfigManager().getCraftResultAmount()));
    }

    // Backup check in case the result was set some other way
    @EventHandler
    public void onCraft(CraftItemEvent event) {
        if (!isElevatorRecipe(event.getRecipe())) return;
        if (!event.getWhoClicked().hasPermission("elevator.craft")) {
            event.setCancelled(true);
            event.getWhoClicked().sendMessage(plugin.getConfigManager().getPrefix() +
                    "§cYou don't have permission to craft elevators!");
        }
    }
}
