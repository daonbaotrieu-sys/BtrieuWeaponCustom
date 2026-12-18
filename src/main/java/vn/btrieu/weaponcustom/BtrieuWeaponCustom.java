package vn.btrieu.weaponcustom;

import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import vn.btrieu.weaponcustom.weapon.SolarisWeapon;

public final class BtrieuWeaponCustom extends JavaPlugin {
    private NamespacedKey weaponKey;
    private SolarisWeapon solaris;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        weaponKey = new NamespacedKey(this, "weapon_id");
        solaris = new SolarisWeapon(this, weaponKey);
        getServer().getPluginManager().registerEvents(solaris, this);
        getLogger().info("BtrieuWeaponCustom 1.2.0 enabled. Loaded weapon: SOLARIS (3 skills)");
    }

    @Override
    public void onDisable() {
        if (solaris != null) solaris.shutdown();
    }

    public NamespacedKey getWeaponKey() {
        return weaponKey;
    }

    public SolarisWeapon getSolaris() {
        return solaris;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sender.sendMessage(ChatColor.GOLD + "BtrieuWeaponCustom " + ChatColor.GRAY + "| /bwc give <player> solaris | /bwc reload");
            sender.sendMessage(ChatColor.YELLOW + "Solaris: Right-click = Solar Rend; Shift + Right-click = Solar Sigil; F = Zenith Nova.");
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("bwc.admin")) {
                sender.sendMessage(ChatColor.RED + "Bạn không có quyền.");
                return true;
            }
            reloadConfig();
            sender.sendMessage(ChatColor.GREEN + "Đã tải lại config.");
            return true;
        }

        if (args[0].equalsIgnoreCase("give")) {
            if (!sender.hasPermission("bwc.admin")) {
                sender.sendMessage(ChatColor.RED + "Bạn không có quyền.");
                return true;
            }
            if (args.length < 3 || !args[2].equalsIgnoreCase("solaris")) {
                sender.sendMessage(ChatColor.RED + "Dùng: /bwc give <player> solaris");
                return true;
            }

            Player target = getServer().getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Không tìm thấy người chơi đang trực tuyến.");
                return true;
            }

            ItemStack item = solaris.createWeapon();
            target.getInventory().addItem(item).values()
                    .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));
            sender.sendMessage(ChatColor.GREEN + "Đã cấp Solaris cho " + target.getName() + ".");
            target.sendMessage(ChatColor.GOLD + "☀ Bạn nhận được Kiếm Nhật Thần Solaris!");
            return true;
        }

        sender.sendMessage(ChatColor.RED + "Lệnh không hợp lệ. Dùng /bwc help.");
        return true;
    }
}
