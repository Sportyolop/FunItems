package me.comaru.funtrap;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class Main extends JavaPlugin {

    private static Main instance;
    private SkinMenu skinMenu;

    public static Main getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        // 1. ЗАГРУЗКА СХЕМАТИК В ПАМЯТЬ
        // Это заполнит schematicCache, чтобы скины были доступны мгновенно
        TrapManager.loadAllSchematics();

        // Инициализация и регистрация меню
        this.skinMenu = new SkinMenu();
        getServer().getPluginManager().registerEvents(this.skinMenu, this);

        // Регистрация основного листенера событий
        getServer().getPluginManager().registerEvents(new TrapListener(), this);

        // Регистрация команд
        registerCommand("ftgive");
        registerCommand("ftreload");
        registerCommand("ftclear");
        registerCommand("trap-skins");

        getLogger().info("!!! Funtrap v1.0 запущен успешно, схематики загружены !!!");
    }

    private void registerCommand(String name) {
        PluginCommand cmd = getCommand(name);
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (command.getName().equalsIgnoreCase("trap-skins")) {
            if (sender instanceof Player player) {
                skinMenu.open(player);
            } else {
                sender.sendMessage("§cКоманда только для игроков!");
            }
            return true;
        }

        if (!sender.hasPermission("funtrap.admin")) {
            sender.sendMessage("§cНет прав!");
            return true;
        }

        if (command.getName().equalsIgnoreCase("ftreload")) {
            reloadConfig();
            // ПЕРЕЗАГРУЗКА СХЕМАТИК: позволяет обновлять файлы в папке без рестарта
            TrapManager.loadAllSchematics();
            sender.sendMessage("§a[Funtrap] Конфиг и схематики перезагружены!");
            return true;
        }

        if (command.getName().equalsIgnoreCase("ftclear") && sender instanceof Player player) {
            try {
                var container = WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(player.getWorld()));
                if (container != null) {
                    List<String> toRemove = container.getRegions().keySet().stream()
                            .filter(id -> id.startsWith("trap_")).collect(Collectors.toList());
                    toRemove.forEach(container::removeRegion);
                    player.sendMessage("§a[Funtrap] Удалено забаганных регионов: " + toRemove.size());
                }
            } catch (Exception e) {
                player.sendMessage("§cОшибка при работе с WorldGuard!");
            }
            return true;
        }

        if (command.getName().equalsIgnoreCase("ftgive") && sender instanceof Player player) {
            TrapManager.giveTrapItem(player);
            player.sendMessage("§a[Funtrap] Вы получили универсальную трапку!");
            return true;
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        return new ArrayList<>();
    }
}