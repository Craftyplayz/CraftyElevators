package com.elevatorplugin.managers;

import com.elevatorplugin.ElevatorPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/** Floating "how to use" text above elevators, shown only to players within RADIUS blocks. */
public class HologramManager {

    private static final double RADIUS = 5;
    private static final Component TEXT = Component.text("Elevator", NamedTextColor.AQUA)
            .append(Component.newline())
            .append(Component.text("Jump to ascend and sneak to descend", NamedTextColor.GRAY));

    private final ElevatorPlugin plugin;
    private final Map<String, TextDisplay> displays = new HashMap<>();

    public HologramManager(ElevatorPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 10L);
    }

    // shortcut: checks every elevator against every player twice a second; fine for hundreds of elevators, index by chunk if it gets laggy
    private void tick() {
        Map<String, Set<Player>> viewers = new HashMap<>();
        for (String key : plugin.getDataManager().getElevators()) {
            if (plugin.getDataManager().isTextHidden(key)) continue;
            Location loc = toTextLocation(key);
            if (loc == null) continue;
            Location blockCentre = loc.clone().subtract(0, 2.1, 0);
            for (Player p : loc.getWorld().getPlayers()) {
                if (p.getLocation().distanceSquared(blockCentre) <= RADIUS * RADIUS)
                    viewers.computeIfAbsent(key, k -> new HashSet<>()).add(p);
            }
        }

        // Remove text for elevators nobody is near (or that were broken)
        Iterator<Map.Entry<String, TextDisplay>> it = displays.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, TextDisplay> e = it.next();
            if (!viewers.containsKey(e.getKey()) || !e.getValue().isValid()) {
                e.getValue().remove();
                it.remove();
            }
        }

        for (Map.Entry<String, Set<Player>> e : viewers.entrySet()) {
            TextDisplay display = displays.computeIfAbsent(e.getKey(), k -> spawn(toTextLocation(k)));
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (e.getValue().contains(p)) p.showEntity(plugin, display);
                else p.hideEntity(plugin, display);
            }
        }
    }

    private TextDisplay spawn(Location loc) {
        return loc.getWorld().spawn(loc, TextDisplay.class, d -> {
            d.text(TEXT);
            d.setBillboard(Display.Billboard.CENTER);
            d.setPersistent(false); // never saved to the world file
            d.setVisibleByDefault(false);
            Transformation t = d.getTransformation();
            d.setTransformation(new Transformation(t.getTranslation(), t.getLeftRotation(),
                    new Vector3f(0.6f, 0.6f, 0.6f), t.getRightRotation()));
        });
    }

    /** "world:x:y:z" → point above a player standing on the block. Null if the world or chunk isn't loaded. */
    private Location toTextLocation(String key) {
        String[] parts = key.split(":");
        if (parts.length != 4) return null;
        World world = Bukkit.getWorld(parts[0]);
        if (world == null) return null;
        int x = Integer.parseInt(parts[1]), y = Integer.parseInt(parts[2]), z = Integer.parseInt(parts[3]);
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
        return new Location(world, x + 0.5, y + 2.6, z + 0.5);
    }

    public void removeAll() {
        displays.values().forEach(TextDisplay::remove);
        displays.clear();
    }
}
