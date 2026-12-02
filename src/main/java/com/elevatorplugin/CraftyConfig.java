package com.elevatorplugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Settings shared by every Crafty plugin live in plugins/CraftyConfig/&lt;plugin&gt;/, one file per feature.
 * The plugin's .yml files are merged into one config, so getConfig() paths stay as they were, and each
 * top-level key is saved back to the file it came from. Defaults ship in the jar under craftyconfig/.
 * Same class in every Crafty plugin (they are separate jars); keep the copies identical apart from the package.
 */
public final class CraftyConfig {
    private final JavaPlugin plugin;
    private final List<String> files;
    private final Map<String, String> owner = new LinkedHashMap<>();
    private YamlConfiguration merged;

    public CraftyConfig(JavaPlugin plugin, String... files) {
        this.plugin = plugin;
        this.files = List.of(files);
    }

    /** plugins/CraftyConfig/&lt;plugin&gt;/ */
    public File dir() {
        return new File(new File(plugin.getDataFolder().getParentFile(), "CraftyConfig"), plugin.getName());
    }

    public File file(String name) {
        return new File(dir(), name);
    }

    /** Writes missing files from the jar, then moves an old plugins/&lt;plugin&gt;/config.yml into them once. */
    public void saveDefaults() {
        dir().mkdirs();
        for (String f : files) {
            File target = file(f);
            if (target.exists()) continue;
            // Non-yml settings files (JSON) used to sit in the plugin's own folder: move the server's copy over.
            // .yml names are skipped because data files there (areas.yml, stats.yml) share names with feature files.
            File old = new File(plugin.getDataFolder(), f);
            if (!f.endsWith(".yml") && old.isFile() && old.renameTo(target)) {
                plugin.getLogger().info("Moved " + f + " to " + target.getPath());
                continue;
            }
            try (InputStream in = plugin.getResource("craftyconfig/" + f)) {
                if (in != null) Files.copy(in, target.toPath());
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not write " + target, e);
            }
        }
        migrateOldConfig();
    }

    private void migrateOldConfig() {
        File old = new File(plugin.getDataFolder(), "config.yml");
        if (!old.isFile()) return;
        // Rename first so a failed migration can never run twice and overwrite edits made in the new files.
        File done = new File(plugin.getDataFolder(), "config.yml.moved-to-CraftyConfig");
        if (!old.renameTo(done)) {
            plugin.getLogger().warning("Could not rename " + old + "; copy its values into " + dir() + " by hand");
            return;
        }
        Map<String, YamlConfiguration> loaded = loadFiles();
        YamlConfiguration oldYaml = YamlConfiguration.loadConfiguration(done);
        for (String path : oldYaml.getKeys(true)) {
            if (oldYaml.isConfigurationSection(path)) continue;
            loaded.get(ownerOf(path.split("\\.", 2)[0])).set(path, oldYaml.get(path)); // set() keeps the file's comments
        }
        saveFiles(loaded);
        plugin.getLogger().info("Moved config.yml values into " + dir() + " (old file kept as " + done.getName() + ")");
    }

    public YamlConfiguration get() {
        if (merged == null) reload();
        return merged;
    }

    public void reload() {
        YamlConfiguration all = new YamlConfiguration();
        YamlConfiguration defaults = new YamlConfiguration();
        loadFiles().forEach((f, yaml) -> copy(yaml, all));
        for (String f : ymlFiles()) {
            InputStream in = plugin.getResource("craftyconfig/" + f);
            if (in == null) continue;
            try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                copy(YamlConfiguration.loadConfiguration(r), defaults);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Could not read default " + f, e);
            }
        }
        all.setDefaults(defaults);
        merged = all;
    }

    /** Writes each top-level key of the merged config back into the file that owns it. */
    public void save() {
        if (merged == null) return;
        Map<String, YamlConfiguration> loaded = loadFiles();
        for (String top : merged.getKeys(false)) {
            YamlConfiguration target = loaded.get(ownerOf(top));
            ConfigurationSection section = merged.getConfigurationSection(top);
            if (section == null) {
                target.set(top, merged.get(top));
            } else {
                copy(section, target.isConfigurationSection(top) ? target.getConfigurationSection(top) : target.createSection(top));
            }
        }
        saveFiles(loaded);
    }

    /** Loads every .yml file and records which file owns each top-level key. */
    private Map<String, YamlConfiguration> loadFiles() {
        Map<String, YamlConfiguration> loaded = new LinkedHashMap<>();
        owner.clear();
        for (String f : ymlFiles()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file(f));
            loaded.put(f, yaml);
            for (String key : yaml.getKeys(false)) owner.put(key, f);
        }
        return loaded;
    }

    private void saveFiles(Map<String, YamlConfiguration> loaded) {
        loaded.forEach((f, yaml) -> {
            try {
                yaml.save(file(f));
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not save " + file(f), e);
            }
        });
    }

    /** Keys no file declares go to the first file. */
    private String ownerOf(String topKey) {
        return owner.getOrDefault(topKey, ymlFiles().get(0));
    }

    private List<String> ymlFiles() {
        return files.stream().filter(f -> f.endsWith(".yml")).toList();
    }

    /** Copies values leaf by leaf, so the target keeps its comments for keys it already has. */
    private static void copy(ConfigurationSection from, ConfigurationSection to) {
        for (String path : from.getKeys(true)) {
            if (from.isConfigurationSection(path)) {
                if (!to.isConfigurationSection(path)) to.createSection(path);
            } else {
                to.set(path, from.get(path));
            }
        }
    }
}
