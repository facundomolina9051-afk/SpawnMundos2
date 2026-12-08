package com.ejemplo.spawnmundos;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public class SpawnMundos extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getLogger().info("SpawnMundos v1.1 activado correctamente.");
    }

    private String buscarGrupoDeMundo(String nombreMundo) {
        ConfigurationSection grupos = getConfig().getConfigurationSection("grupos");
        if (grupos != null) {
            for (String nombreGrupo : grupos.getKeys(false)) {
                List<String> mundos = grupos.getStringList("grupos." + nombreGrupo + ".mundos");
                if (mundos.isEmpty()) {
                    mundos = getConfig().getStringList("grupos." + nombreGrupo);
                }
                if (mundos.contains(nombreMundo)) {
                    return nombreGrupo;
                }
            }
        }
        return null;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Este comando solo puede ejecutarse dentro del juego.");
            return true;
        }

        String cmd = command.getName().toLowerCase();

        // /setspawn
        if (cmd.equals("setspawn")) {
            if (!player.hasPermission("spawnmundos.admin")) {
                player.sendMessage(ChatColor.RED + "No tienes permiso para usar este comando.");
                return true;
            }

            Location loc = player.getLocation();
            String mundoActual = loc.getWorld().getName();
            String grupo = buscarGrupoDeMundo(mundoActual);
            String clave = (grupo != null) ? grupo : mundoActual;

            String ruta = "spawns." + clave;
            getConfig().set(ruta + ".world", mundoActual);
            getConfig().set(ruta + ".x", loc.getX());
            getConfig().set(ruta + ".y", loc.getY());
            getConfig().set(ruta + ".z", loc.getZ());
            getConfig().set(ruta + ".yaw", loc.getYaw());
            getConfig().set(ruta + ".pitch", loc.getPitch());

            if (grupo != null && !getConfig().contains("grupos." + grupo + ".mundo-destino")) {
                getConfig().set("grupos." + grupo + ".mundo-destino", mundoActual);
            }

            saveConfig();
            player.sendMessage(ChatColor.GREEN + "Spawn guardado para '" + ChatColor.YELLOW + clave
                    + ChatColor.GREEN + "' en el mundo " + ChatColor.YELLOW + mundoActual + ChatColor.GREEN + ".");
            return true;
        }

        // /spawnmundo <grupo> <mundoDestino>
        if (cmd.equals("spawnmundo")) {
            if (!player.hasPermission("spawnmundos.admin")) {
                player.sendMessage(ChatColor.RED + "No tienes permiso para usar este comando.");
                return true;
            }

            if (args.length != 2) {
                player.sendMessage(ChatColor.RED + "Uso: /spawnmundo <grupo> <mundoDestino>");
                return true;
            }

            String grupo = args[0];
            String mundoDestino = args[1];

            if (!getConfig().contains("grupos." + grupo)) {
                player.sendMessage(ChatColor.RED + "El grupo '" + grupo + "' no existe.");
                return true;
            }

            getConfig().set("grupos." + grupo + ".mundo-destino", mundoDestino);

            if (getConfig().contains("spawns." + grupo)) {
                getConfig().set("spawns." + grupo + ".world", mundoDestino);
            }

            saveConfig();
            player.sendMessage(ChatColor.GREEN + "Ahora el /spawn del grupo '" + ChatColor.YELLOW + grupo
                    + ChatColor.GREEN + "' apuntará al mundo '" + ChatColor.YELLOW + mundoDestino + ChatColor.GREEN + "'.");
            player.sendMessage(ChatColor.GRAY + "Ve a " + mundoDestino + " y usa /setspawn para fijar las coordenadas exactas.");
            return true;
        }

        // /spawn
        if (cmd.equals("spawn")) {
            String mundoActual = player.getWorld().getName();
            String grupo = buscarGrupoDeMundo(mundoActual);
            String clave = (grupo != null) ? grupo : mundoActual;
            String ruta = "spawns." + clave;

            if (!getConfig().contains(ruta + ".x")) {
                player.sendMessage(ChatColor.RED + "No hay un spawn configurado para '" + clave + "'.");
                return true;
            }

            String worldName = getConfig().getString(ruta + ".world");
            if (grupo != null && getConfig().contains("grupos." + grupo + ".mundo-destino")) {
                String destinoGrupo = getConfig().getString("grupos." + grupo + ".mundo-destino");
                if (destinoGrupo != null && !destinoGrupo.isEmpty()) {
                    worldName = destinoGrupo;
                }
            }

            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                player.sendMessage(ChatColor.RED + "El mundo destino (" + worldName + ") no está cargado.");
                return true;
            }

            double x = getConfig().getDouble(ruta + ".x");
            double y = getConfig().getDouble(ruta + ".y");
            double z = getConfig().getDouble(ruta + ".z");
            float yaw = (float) getConfig().getDouble(ruta + ".yaw");
            float pitch = (float) getConfig().getDouble(ruta + ".pitch");

            player.teleport(new Location(world, x, y, z, yaw, pitch));
            player.sendMessage(ChatColor.GREEN + "Teletransportado al spawn.");
            return true;
        }

        // /juntarmundos <grupo> <mundo1> <mundo2> ...
        if (cmd.equals("juntarmundos")) {
            if (!player.hasPermission("spawnmundos.admin")) {
                player.sendMessage(ChatColor.RED + "No tienes permiso para usar este comando.");
                return true;
            }

            if (args.length < 3) {
                player.sendMessage(ChatColor.RED + "Uso: /juntarmundos <grupo> <mundo1> <mundo2> [mundo3...]");
                return true;
            }

            String nombreGrupo = args[0];
            List<String> listaMundos = new ArrayList<>();
            for (int i = 1; i < args.length; i++) {
                listaMundos.add(args[i]);
            }

            String destinoActual = getConfig().getString("grupos." + nombreGrupo + ".mundo-destino", listaMundos.get(0));
            getConfig().set("grupos." + nombreGrupo + ".mundo-destino", destinoActual);
            getConfig().set("grupos." + nombreGrupo + ".mundos", listaMundos);
            saveConfig();

            player.sendMessage(ChatColor.GREEN + "Grupo '" + nombreGrupo + "' actualizado con mundos: "
                    + ChatColor.YELLOW + String.join(", ", listaMundos));
            player.sendMessage(ChatColor.GREEN + "Mundo destino actual: " + ChatColor.YELLOW + destinoActual);
            return true;
        }

        return false;
    }
}
