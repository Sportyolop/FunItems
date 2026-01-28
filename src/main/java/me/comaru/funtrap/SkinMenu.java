package me.comaru.funtrap;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class SkinMenu implements Listener {

    private final String title = "§8Выбор скина трапки";

    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, title);

        // Заполняем фон серым стеклом
        ItemStack glass = createGuiItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 27; i++) inv.setItem(i, glass);

        // Добавляем скины
        inv.setItem(10, createGuiItem(Material.COBBLESTONE, "§fОбычная", "§7Стандартная трапка 5x5", "§7Звук: Поршень", "default"));
        inv.setItem(11, createGuiItem(Material.CHISELED_POLISHED_BLACKSTONE, "§dДраконка", "§7Уникальная трапка 7x7", "§7Эффект: Частицы и звук дракона", "drakonka"));
        inv.setItem(12, createGuiItem(Material.OBSIDIAN, "§cСмертельная", "§7Трапка 5x5", "§7Звук: Визер", "смертельная"));
        inv.setItem(13, createGuiItem(Material.BLUE_ICE, "§bЛедяная", "§7Трапка 5x5", "§7Звук: Стекло", "ледяная"));
        inv.setItem(14, createGuiItem(Material.GOLD_BLOCK, "§eЦарская", "§7Трапка 5x5", "§7Звук: Колокол", "царская"));

        player.openInventory(inv);
    }

    private ItemStack createGuiItem(Material mat, String name, String... loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (loreLines.length > 0) {
                List<String> lore = new ArrayList<>();
                for (String line : loreLines) lore.add(line);
                meta.setLore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(title)) return;
        event.setCancelled(true);

        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;

        Player player = (Player) event.getWhoClicked();
        String displayName = event.getCurrentItem().getItemMeta().getDisplayName();

        // Логика выбора на основе названия (можно улучшить через PersistentData)
        String skin = "default";
        if (displayName.contains("Драконка")) skin = "drakonka";
        else if (displayName.contains("Смертельная")) skin = "смертельная";
        else if (displayName.contains("Ледяная")) skin = "ледяная";
        else if (displayName.contains("Царская")) skin = "царская";

        // Сохраняем выбор в TrapManager
        TrapManager.selectedSkins.put(player.getUniqueId(), skin);
        player.sendMessage("§a[Funtrap] Вы выбрали скин: " + displayName);
        player.closeInventory();
    }
}