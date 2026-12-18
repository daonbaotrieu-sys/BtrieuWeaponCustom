package vn.btrieu.weaponcustom.weapon;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class SolarisWeapon implements Listener {
    private final NamespacedKey weaponKey;

    public SolarisWeapon(JavaPlugin plugin, NamespacedKey weaponKey) {
        this.weaponKey = weaponKey;
    }

    public ItemStack createWeapon() {
        ItemStack item = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(ChatColor.GOLD + "☀ Solaris " + ChatColor.YELLOW + "– Kiếm Nhật Thần");
        meta.setLore(List.of(
                ChatColor.GRAY + "Di vật Mythic · Hệ Nhật Quang",
                "",
                ChatColor.YELLOW + "Vũ khí cận chiến",
                ChatColor.DARK_GRAY + "BtrieuWeaponCustom"
        ));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        meta.getPersistentDataContainer().set(weaponKey, PersistentDataType.STRING, "solaris");
        item.setItemMeta(meta);
        return item;
    }

    public boolean isSolaris(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return "solaris".equals(
                item.getItemMeta().getPersistentDataContainer().get(weaponKey, PersistentDataType.STRING)
        );
    }

    // Solaris không còn kỹ năng; chỉ giữ cơ chế chống làm rơi kiếm.
    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (isSolaris(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    public void shutdown() {
        // Không còn hiệu ứng hoặc tác vụ kỹ năng cần dọn dẹp.
    }
}
