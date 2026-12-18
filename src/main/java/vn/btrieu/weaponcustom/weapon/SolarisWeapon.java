package vn.btrieu.weaponcustom.weapon;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import vn.btrieu.weaponcustom.model.SolarisModel;

import java.util.*;

public final class SolarisWeapon implements Listener {
    private final JavaPlugin plugin;
    private final NamespacedKey weaponKey;
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();
    private final Map<UUID, SolarisModel> models = new HashMap<>();

    public SolarisWeapon(JavaPlugin plugin, NamespacedKey weaponKey) {
        this.plugin = plugin;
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
                ChatColor.YELLOW + "Chuột phải: Solar Rend",
                ChatColor.GOLD + "Shift + Chuột phải: Solar Sigil",
                ChatColor.RED + "F: Zenith Nova",
                "",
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

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !isSolaris(event.getItem())) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!allowedWorld(player)) return;

        showModel(player);
        if (player.isSneaking()) solarSigil(player);
        else solarRend(player);
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent event) {
        if (!isSolaris(event.getMainHandItem())) return;
        event.setCancelled(true);

        Player player = event.getPlayer();
        if (!allowedWorld(player)) return;
        showModel(player);
        zenithNova(player);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (isSolaris(event.getItemDrop().getItemStack())) event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        removeModel(event.getPlayer().getUniqueId());
        cooldowns.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        removeModel(event.getPlayer().getUniqueId());
    }

    private boolean allowedWorld(Player player) {
        if (!plugin.getConfig().getBoolean("solaris.enabled", true)) return false;
        if (plugin.getConfig().getStringList("solaris.disabled-worlds").contains(player.getWorld().getName())) return false;
        return player.hasPermission("bwc.use");
    }

    // Skill 1: a short forward dash with a travelling solar crescent.
    private void solarRend(Player player) {
        if (!ready(player, "rend")) return;

        final World world = player.getWorld();
        final Vector direction = player.getEyeLocation().getDirection().normalize();
        final Vector side = new Vector(-direction.getZ(), 0, direction.getX()).normalize();
        final Location origin = player.getEyeLocation().clone();
        final double damage = plugin.getConfig().getDouble("solaris.damage.rend", 7.0);
        final double maxDistance = plugin.getConfig().getDouble("solaris.range.rend", 8.0);

        player.setVelocity(direction.clone().multiply(0.78).setY(Math.max(0.12, direction.getY() * 0.45)));
        world.playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.2f, 0.65f);
        world.playSound(player.getLocation(), Sound.ITEM_FIRECHARGE_USE, 0.8f, 1.65f);
        player.sendActionBar(ChatColor.GOLD + "☀ SOLAR REND");

        new BukkitRunnable() {
            int step = 0;
            final Set<UUID> hit = new HashSet<>();

            @Override
            public void run() {
                if (!activeInWorld(player, world) || step >= 14) {
                    cancel();
                    return;
                }

                step++;
                double distance = Math.min(maxDistance, step * (maxDistance / 14.0));
                Location point = origin.clone().add(direction.clone().multiply(distance));
                if (!point.getBlock().isPassable()) {
                    cancel();
                    return;
                }

                for (int i = -4; i <= 4; i++) {
                    Location arcPoint = point.clone().add(side.clone().multiply(i * 0.24))
                            .add(0, Math.sqrt(Math.max(0, 1.0 - (i * i / 20.0))) * 0.75, 0);
                    world.spawnParticle(Particle.END_ROD, arcPoint, 1, 0, 0, 0, 0);
                    if (i % 2 == 0) world.spawnParticle(Particle.FLAME, arcPoint, 1, 0.025, 0.025, 0.025, 0.005);
                }
                world.spawnParticle(Particle.SWEEP_ATTACK, point, 1, 0, 0, 0, 0);

                for (Entity entity : world.getNearbyEntities(point, 0.9, 1.0, 0.9)) {
                    if (!(entity instanceof LivingEntity target) || target == player || target.isDead()) continue;
                    if (hit.contains(target.getUniqueId()) || !canDamage(player, target)) continue;
                    hit.add(target.getUniqueId());
                    target.damage(damage, player);
                    target.setFireTicks(Math.max(target.getFireTicks(), 35));
                    target.setVelocity(direction.clone().multiply(0.45).setY(0.18));
                    world.spawnParticle(Particle.FLASH, target.getLocation().add(0, 1, 0), 1);
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // Skill 2: place a charged sigil at the target point, then detonate it.
    private void solarSigil(Player player) {
        if (!ready(player, "sigil")) return;

        final World world = player.getWorld();
        final Location center = getTargetPoint(player, 18, 5.5);
        final double radius = plugin.getConfig().getDouble("solaris.range.sigil", 5.5);
        final double damage = plugin.getConfig().getDouble("solaris.damage.sigil", 10.0);
        final int chargeTicks = Math.max(12, plugin.getConfig().getInt("solaris.sigil-charge-ticks", 26));

        world.playSound(center, Sound.BLOCK_BEACON_POWER_SELECT, 1.2f, 0.7f);
        player.sendTitle(ChatColor.GOLD + "SOLAR SIGIL", ChatColor.YELLOW + "Ấn Nhật Quang đang tích tụ", 3, chargeTicks, 5);
        player.sendActionBar(ChatColor.YELLOW + "✧ SOLAR SIGIL");

        new BukkitRunnable() {
            int age = 0;

            @Override
            public void run() {
                if (!activeInWorld(player, world)) {
                    cancel();
                    return;
                }

                age++;
                double ringRadius = radius * (0.82 + Math.sin(age * 0.22) * 0.035);
                drawRing(world, center, ringRadius, 48, Particle.END_ROD, 0.12);
                drawRing(world, center, ringRadius * 0.62, 32, Particle.FLAME, 0.16);

                if (age % 6 == 0) {
                    for (int i = 0; i < 8; i++) {
                        double angle = Math.PI * 2 * i / 8.0;
                        Location pillar = center.clone().add(Math.cos(angle) * ringRadius * 0.78, 0, Math.sin(angle) * ringRadius * 0.78);
                        world.spawnParticle(Particle.SOUL_FIRE_FLAME, pillar, 5, 0.08, 0.65, 0.08, 0.015);
                    }
                    world.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.45f, 1.25f + age * 0.008f);
                }

                if (age >= chargeTicks) {
                    world.spawnParticle(Particle.EXPLOSION, center, 2, 0.35, 0.2, 0.35, 0);
                    world.spawnParticle(Particle.FLASH, center.clone().add(0, 1, 0), 2);
                    world.spawnParticle(Particle.FLAME, center, 100, radius / 2.2, 0.45, radius / 2.2, 0.07);
                    world.spawnParticle(Particle.END_ROD, center, 65, radius / 2.0, 0.6, radius / 2.0, 0.04);
                    world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 1.25f, 1.25f);

                    for (Entity entity : world.getNearbyEntities(center, radius, 2.5, radius)) {
                        if (!(entity instanceof LivingEntity target) || target == player || !canDamage(player, target)) continue;
                        if (target.getLocation().distanceSquared(center) > radius * radius) continue;
                        target.damage(damage, player);
                        Vector push = target.getLocation().toVector().subtract(center.toVector()).normalize();
                        target.setVelocity(push.multiply(0.7).setY(0.48));
                    }
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // Skill 3: charge a large sun core, then send a sweeping shockwave across the area.
    private void zenithNova(Player player) {
        if (!ready(player, "nova")) return;

        final World world = player.getWorld();
        final Location center = getTargetPoint(player, 24, 7.0);
        final double radius = plugin.getConfig().getDouble("solaris.range.nova", 10.0);
        final double damage = plugin.getConfig().getDouble("solaris.damage.nova", 14.0);
        final int chargeTicks = Math.max(20, plugin.getConfig().getInt("solaris.nova-charge-ticks", 38));

        player.sendTitle(ChatColor.GOLD + "ZENITH NOVA", ChatColor.YELLOW + "Mặt trời sắp bùng nổ", 4, chargeTicks, 8);
        world.playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 1.5f, 0.55f);
        player.sendActionBar(ChatColor.RED + "☀ ZENITH NOVA");

        new BukkitRunnable() {
            int age = 0;
            boolean detonated = false;
            final Set<UUID> hit = new HashSet<>();

            @Override
            public void run() {
                if (!activeInWorld(player, world)) {
                    cancel();
                    return;
                }

                if (!detonated) {
                    age++;
                    double coreRadius = 1.0 + age * 0.12;
                    drawRing(world, center, coreRadius, 44, Particle.END_ROD, 0.25 + age * 0.025);
                    drawRing(world, center, coreRadius * 0.58, 28, Particle.FLAME, 0.4);
                    world.spawnParticle(Particle.SOUL_FIRE_FLAME, center.clone().add(0, 0.5 + age * 0.055, 0), 12, 0.25, 0.2, 0.25, 0.025);
                    if (age % 7 == 0) world.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 0.7f + age * 0.012f);

                    if (age >= chargeTicks) {
                        detonated = true;
                        age = 0;
                        world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 1.7f, 0.75f);
                        world.spawnParticle(Particle.FLASH, center.clone().add(0, 1, 0), 3);
                        world.spawnParticle(Particle.EXPLOSION, center, 3, 0.4, 0.3, 0.4, 0);
                    }
                    return;
                }

                age++;
                double waveRadius = Math.min(radius, radius * age / 15.0);
                drawRing(world, center, waveRadius, 64, Particle.END_ROD, 0.18);
                drawRing(world, center, waveRadius * 0.94, 48, Particle.FLAME, 0.22);
                for (int i = 0; i < 12; i++) {
                    double angle = Math.PI * 2 * i / 12.0;
                    Location spark = center.clone().add(Math.cos(angle) * waveRadius, 0.35, Math.sin(angle) * waveRadius);
                    world.spawnParticle(Particle.SOUL_FIRE_FLAME, spark, 2, 0.06, 0.25, 0.06, 0.015);
                }

                for (Entity entity : world.getNearbyEntities(center, waveRadius + 0.8, 2.5, waveRadius + 0.8)) {
                    if (!(entity instanceof LivingEntity target) || target == player || target.isDead()) continue;
                    if (hit.contains(target.getUniqueId()) || !canDamage(player, target)) continue;
                    double distanceSquared = target.getLocation().distanceSquared(center);
                    double inner = Math.max(0, waveRadius - 0.9);
                    if (distanceSquared > waveRadius * waveRadius || distanceSquared < inner * inner) continue;

                    hit.add(target.getUniqueId());
                    target.damage(damage, player);
                    Vector push = target.getLocation().toVector().subtract(center.toVector()).normalize();
                    target.setVelocity(push.multiply(1.15).setY(0.62));
                    target.setFireTicks(Math.max(target.getFireTicks(), 50));
                }

                if (age >= 15) {
                    world.spawnParticle(Particle.FLAME, center, 70, radius / 2.0, 0.4, radius / 2.0, 0.04);
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private Location getTargetPoint(Player player, int maxDistance, double fallbackDistance) {
        Block block = player.getTargetBlockExact(maxDistance);
        if (block != null) return block.getLocation().add(0.5, 1.0, 0.5);
        return player.getLocation().add(player.getLocation().getDirection().multiply(fallbackDistance));
    }

    private void drawRing(World world, Location center, double radius, int points, Particle particle, double yOffset) {
        if (radius <= 0.05) return;
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2 * i / points;
            Location point = center.clone().add(Math.cos(angle) * radius, yOffset, Math.sin(angle) * radius);
            world.spawnParticle(particle, point, 1, 0, 0, 0, 0);
        }
    }

    private boolean activeInWorld(Player player, World world) {
        return player.isOnline() && player.isValid() && !player.isDead() && player.getWorld().equals(world);
    }

    private boolean canDamage(Player source, LivingEntity target) {
        if (target instanceof Player victim) {
            return source.getWorld().getPVP() && !source.getUniqueId().equals(victim.getUniqueId());
        }
        return !plugin.getConfig().getBoolean("solaris.pvp-only", false);
    }

    private boolean ready(Player player, String key) {
        long now = System.currentTimeMillis();
        String configKey = key;
        long cooldown = plugin.getConfig().getLong("solaris.cooldown-seconds." + configKey, 5) * 1000L;
        Map<String, Long> user = cooldowns.computeIfAbsent(player.getUniqueId(), id -> new HashMap<>());
        long until = user.getOrDefault(key, 0L);
        if (until > now) {
            player.sendActionBar(ChatColor.RED + "Hồi chiêu: " + ((until - now + 999) / 1000) + "s");
            return false;
        }
        user.put(key, now + cooldown);
        return true;
    }

    private void showModel(Player player) {
        if (!plugin.getConfig().getBoolean("solaris.model.enabled", true)) return;
        removeModel(player.getUniqueId());
        models.put(player.getUniqueId(), new SolarisModel(plugin, player));
        Bukkit.getScheduler().runTaskLater(plugin, () -> removeModel(player.getUniqueId()), 60L);
    }

    private void removeModel(UUID id) {
        SolarisModel model = models.remove(id);
        if (model != null) model.remove();
    }

    public void shutdown() {
        for (UUID id : new ArrayList<>(models.keySet())) removeModel(id);
        Bukkit.getScheduler().cancelTasks(plugin);
        cooldowns.clear();
    }
}
