package com.elevatorplugin;

import com.elevatorplugin.commands.ElevatorCommand;
import com.elevatorplugin.listeners.ElevatorCraftListener;
import com.elevatorplugin.listeners.ElevatorUseListener;
import com.elevatorplugin.managers.ConfigManager;
import com.elevatorplugin.managers.ElevatorDataManager;
import com.elevatorplugin.managers.ElevatorManager;
import com.elevatorplugin.managers.HologramManager;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class ElevatorPlugin extends JavaPlugin {

    private final CraftyConfig crafty = new CraftyConfig(this, "elevators.yml");

    @Override
    public FileConfiguration getConfig() { return crafty.get(); }

    @Override
    public void reloadConfig() { crafty.reload(); }

    @Override
    public void saveConfig() { crafty.save(); }

    @Override
    public void saveDefaultConfig() { crafty.saveDefaults(); }

    private static ElevatorPlugin instance;
    private ConfigManager configManager;
    private ElevatorManager elevatorManager;
    private ElevatorDataManager dataManager;
    private HologramManager hologramManager;

    @Override
    public void onEnable() {
        instance = this;

        // The plugin used to be called V-Elevator: carry its config and elevators.yml over once.
        java.io.File old = new java.io.File(getDataFolder().getParentFile(), "V-Elevator");
        if (old.isDirectory() && !getDataFolder().exists() && !old.renameTo(getDataFolder())) {
            getLogger().warning("Could not move plugins/V-Elevator; copy its files to " + getDataFolder().getName());
        }
        saveDefaultConfig();

        configManager = new ConfigManager(this);
        dataManager   = new ElevatorDataManager(this);
        elevatorManager = new ElevatorManager(this);

        getServer().getPluginManager().registerEvents(new ElevatorUseListener(this), this);
        getServer().getPluginManager().registerEvents(new ElevatorCraftListener(this), this);

        ElevatorCommand elevatorCommand = new ElevatorCommand(this);
        getCommand("elevator").setExecutor(elevatorCommand);
        getCommand("elevator").setTabCompleter(elevatorCommand);

        elevatorManager.registerRecipe();
        hologramManager = new HologramManager(this);

        getLogger().info("====================================");
        getLogger().info("  Simple Elevators Plugin Enabled!");
        getLogger().info("  Version: " + getDescription().getVersion());
        getLogger().info("====================================");
    }

    @Override
    public void onDisable() {
        if (hologramManager != null) hologramManager.removeAll();
        getLogger().info("Simple Elevators Plugin Disabled.");
    }

    public void reload() {
        reloadConfig();
        configManager.reload();
        dataManager.reload();
        elevatorManager.reload();
    }

    public static ElevatorPlugin getInstance() { return instance; }
    public ConfigManager getConfigManager()    { return configManager; }
    public ElevatorManager getElevatorManager(){ return elevatorManager; }
    public ElevatorDataManager getDataManager() { return dataManager; }
}
