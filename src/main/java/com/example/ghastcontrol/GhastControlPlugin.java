package com.example.ghastcontrol;

import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.HappyGhast;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

public final class GhastControlPlugin extends JavaPlugin implements Listener {

    private static final Vector ZERO = new Vector(0, 0, 0);

    private double scale;
    private boolean affectBabies;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();

        getServer().getPluginManager().registerEvents(this, this);

        applyToAllLoadedGhasts();

        // Safety net: runs every tick so an un-ridden Happy Ghast can never drift,
        // regardless of what internal AI/physics path tried to move it.
        getServer().getScheduler().runTaskTimer(this, this::tick, 1L, 1L);

        getLogger().info("GhastControl enabled (scale=" + scale + ").");
    }

    private void loadSettings() {
        reloadConfig();
        this.scale = getConfig().getDouble("scale", 0.25);
        this.affectBabies = getConfig().getBoolean("affect-babies", true);
    }

    private void tick() {
        for (World world : getServer().getWorlds()) {
            for (HappyGhast ghast : world.getEntitiesByClass(HappyGhast.class)) {
                if (!eligible(ghast)) continue;

                if (ghast.getPassengers().isEmpty()) {
                    // Not ridden: pin it in place.
                    if (ghast.hasGravity() || ghast.hasAI() || ghast.getVelocity().lengthSquared() > 1.0E-6) {
                        freeze(ghast);
                    }
                } else {
                    // Ridden: make sure it's actually able to fly/respond to steering.
                    if (!ghast.hasAI() || !ghast.hasGravity()) {
                        unfreeze(ghast);
                    }
                }
            }
        }
    }

    private boolean eligible(HappyGhast ghast) {
        return affectBabies || ghast.isAdult();
    }

    @EventHandler
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getEntity().getType() != EntityType.HAPPY_GHAST) return;
        if (event.getEntity() instanceof HappyGhast ghast) {
            applyScale(ghast);
            if (ghast.getPassengers().isEmpty()) {
                freeze(ghast);
            }
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        for (var entity : event.getChunk().getEntities()) {
            if (entity instanceof HappyGhast ghast) {
                applyScale(ghast);
                if (ghast.getPassengers().isEmpty()) {
                    freeze(ghast);
                } else {
                    unfreeze(ghast);
                }
            }
        }
    }

    @EventHandler
    public void onTransform(EntityTransformEvent event) {
        // Covers baby -> adult growth, etc.
        if (event.getTransformedEntity() instanceof HappyGhast ghast) {
            applyScale(ghast);
        }
    }

    @EventHandler
    public void onVehicleEnter(VehicleEnterEvent event) {
        if (event.getVehicle() instanceof HappyGhast ghast) {
            unfreeze(ghast);
        }
    }

    @EventHandler
    public void onVehicleExit(VehicleExitEvent event) {
        if (!(event.getVehicle() instanceof HappyGhast ghast)) return;
        // Run next tick so the exiting passenger is no longer in getPassengers().
        getServer().getScheduler().runTask(this, () -> {
            if (ghast.getPassengers().isEmpty()) {
                freeze(ghast);
            }
        });
    }

    private void applyToAllLoadedGhasts() {
        for (World world : getServer().getWorlds()) {
            for (HappyGhast ghast : world.getEntitiesByClass(HappyGhast.class)) {
                applyScale(ghast);
                if (ghast.getPassengers().isEmpty()) {
                    freeze(ghast);
                } else {
                    unfreeze(ghast);
                }
            }
        }
    }

    private void applyScale(HappyGhast ghast) {
        if (!eligible(ghast)) return;
        AttributeInstance attribute = ghast.getAttribute(Attribute.SCALE);
        if (attribute != null) {
            attribute.setBaseValue(scale);
        }
    }

    private void freeze(HappyGhast ghast) {
        ghast.setAI(false);
        ghast.setGravity(false);
        ghast.setVelocity(ZERO);
        ghast.setFallDistance(0f);
    }

    private void unfreeze(HappyGhast ghast) {
        ghast.setAI(true);
        ghast.setGravity(true);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("ghastcontrol")) return false;

        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            loadSettings();
            applyToAllLoadedGhasts();
            sender.sendMessage("§a[GhastControl] Config reloaded and re-applied to all loaded Happy Ghasts (scale=" + scale + ").");
            return true;
        }

        sender.sendMessage("§eUsage: /ghastcontrol reload");
        return true;
    }
}
