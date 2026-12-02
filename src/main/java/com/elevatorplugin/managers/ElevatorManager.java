package com.elevatorplugin.managers;

import com.elevatorplugin.ElevatorPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.TileState;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class ElevatorManager {

    private final ElevatorPlugin plugin;
    private NamespacedKey recipeKey;

    public ElevatorManager(ElevatorPlugin plugin) {
        this.plugin = plugin;
        this.recipeKey = new NamespacedKey(plugin, "elevator_block");
    }

    public void reload() {
        // Remove old recipe and re-register
        plugin.getServer().removeRecipe(recipeKey);
        registerRecipe();
    }

    public void registerRecipe() {
        ConfigManager cfg = plugin.getConfigManager();

        if (!cfg.isCraftingEnabled()) {
            plugin.getLogger().info("Crafting recipe is disabled in config.");
            return;
        }

        // Result is a placeholder; ElevatorCraftListener swaps in the centre block's material.
        ShapedRecipe recipe = new ShapedRecipe(recipeKey, createElevatorItem(cfg.getCraftResultAmount()));
        recipe.shape("EEE", "EBE", "EEE");
        recipe.setIngredient('E', Material.ENDER_PEARL);
        recipe.setIngredient('B', new RecipeChoice.MaterialChoice(getElevatorMaterials()));

        plugin.getServer().addRecipe(recipe);

        if (cfg.isDebug()) {
            plugin.getLogger().info("[Debug] Elevator recipe registered.");
        }
    }

    /** Solid placeable blocks that can be elevators. Skips falling blocks and blocks holding data (chests, signs, spawners...). */
    public static List<Material> getElevatorMaterials() {
        List<Material> list = new ArrayList<>();
        for (Material m : Material.values()) {
            if (m.isLegacy() || !m.isBlock() || !m.isItem() || !m.isSolid() || m.hasGravity()) continue;
            if (m.createBlockData().createBlockState() instanceof TileState) continue;
            list.add(m);
        }
        return list;
    }

    public ItemStack createElevatorItem(int amount) {
        return createElevatorItem(plugin.getConfigManager().getElevatorMaterial(), amount);
    }

    private static Component legacy(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text).decoration(TextDecoration.ITALIC, false);
    }

    public ItemStack createElevatorItem(Material material, int amount) {
        ConfigManager cfg = plugin.getConfigManager();

        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.displayName(legacy(cfg.getElevatorDisplayName()));

            List<Component> lore = new ArrayList<>();
            for (String line : cfg.getElevatorLore()) {
                lore.add(legacy(cfg.color(line)));
            }
            meta.lore(lore);

            // Custom model data tag to identify elevator items
            meta.setCustomModelData(777999);
            item.setItemMeta(meta);
        }

        return item;
    }

    public boolean isElevatorItem(ItemStack item) {
        if (item == null) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        return meta.hasCustomModelData() && meta.getCustomModelData() == 777999;
    }

    public NamespacedKey getRecipeKey() {
        return recipeKey;
    }
}
