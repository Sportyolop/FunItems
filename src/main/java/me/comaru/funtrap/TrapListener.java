package me.comaru.funtrap;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class TrapListener implements Listener {

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;

        if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            // Читаем название скина из метаданных предмета
            String skin = item.getItemMeta().getPersistentDataContainer().get(TrapKeys.TRAP_ID, PersistentDataType.STRING);

            if (skin != null) {
                event.setCancelled(true);
                // Запускаем создание ловушки через менеджер
                TrapManager.createTrap(event.getPlayer(), skin);

                if (item.getAmount() > 1) {
                    item.setAmount(item.getAmount() - 1);
                } else {
                    event.getPlayer().getInventory().setItemInMainHand(null);
                }
            }
        }
    }
}