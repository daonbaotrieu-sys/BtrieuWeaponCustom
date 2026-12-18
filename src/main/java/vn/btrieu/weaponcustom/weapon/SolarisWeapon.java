package vn.btrieu.weaponcustom.weapon;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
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
    private final Map<UUID,Map<String,Long>> cooldowns=new HashMap<>();
    private final Map<String,Long> markedTargets=new HashMap<>();
    private final Map<UUID,SolarisModel> models=new HashMap<>();
    public SolarisWeapon(JavaPlugin plugin,NamespacedKey weaponKey){this.plugin=plugin;this.weaponKey=weaponKey;}
    public ItemStack createWeapon(){
        ItemStack item=new ItemStack(Material.NETHERITE_SWORD); ItemMeta meta=item.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD+"☀ Solaris "+ChatColor.YELLOW+"– Kiếm Nhật Thần");
        meta.setLore(List.of(ChatColor.GRAY+"Di vật Mythic · Hệ Nhật Quang","",ChatColor.YELLOW+"Chuột phải: Solar Pierce",ChatColor.GOLD+"Shift + Chuột phải: Sun Ring",ChatColor.RED+"F: Solar Apocalypse","",ChatColor.DARK_GRAY+"BtrieuWeaponCustom"));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES,ItemFlag.HIDE_ENCHANTS);
        meta.getPersistentDataContainer().set(weaponKey,PersistentDataType.STRING,"solaris"); item.setItemMeta(meta); return item;
    }
    public boolean isSolaris(ItemStack item){
        if(item==null||!item.hasItemMeta())return false;
        return "solaris".equals(item.getItemMeta().getPersistentDataContainer().get(weaponKey,PersistentDataType.STRING));
    }
    @EventHandler public void onInteract(PlayerInteractEvent event){
        if(event.getHand()!=EquipmentSlot.HAND||!isSolaris(event.getItem()))return;
        Action action=event.getAction(); if(action!=Action.RIGHT_CLICK_AIR&&action!=Action.RIGHT_CLICK_BLOCK)return;
        event.setCancelled(true); Player player=event.getPlayer(); if(!allowedWorld(player))return;
        showModel(player); if(player.isSneaking())sunRing(player);else solarPierce(player);
    }
    @EventHandler public void onSwap(PlayerSwapHandItemsEvent event){
        if(!isSolaris(event.getMainHandItem()))return; event.setCancelled(true);
        Player player=event.getPlayer(); if(allowedWorld(player))ultimate(player);
    }
    @EventHandler public void onDrop(PlayerDropItemEvent event){if(isSolaris(event.getItemDrop().getItemStack()))event.setCancelled(true);}
    @EventHandler public void onHit(EntityDamageByEntityEvent event){
        if(!(event.getDamager() instanceof Player player)||!isSolaris(player.getInventory().getItemInMainHand()))return;
        if(!(event.getEntity() instanceof LivingEntity target)||target==player)return;
        long now=System.currentTimeMillis(); String key=markKey(player,target); Long expiry=markedTargets.remove(key);
        if(expiry!=null&&expiry>now){
            event.setDamage(event.getDamage()+plugin.getConfig().getDouble("solaris.damage.mark-bonus",3.0));
            target.getWorld().spawnParticle(Particle.CRIT,target.getLocation().add(0,1,0),12,.3,.4,.3,.12);
            player.sendActionBar(ChatColor.GOLD+"✦ Solar Mark được kích hoạt!");
        }
        markedTargets.put(key,now+plugin.getConfig().getInt("solaris.mark-duration-seconds",6)*1000L);
        target.setGlowing(true);
        Bukkit.getScheduler().runTaskLater(plugin,()->{if(target.isValid())target.setGlowing(false);},30L);
    }
    @EventHandler public void onQuit(PlayerQuitEvent event){removeModel(event.getPlayer().getUniqueId());}
    @EventHandler public void onWorld(PlayerChangedWorldEvent event){removeModel(event.getPlayer().getUniqueId());}
    private boolean allowedWorld(Player player){
        if(!plugin.getConfig().getBoolean("solaris.enabled",true))return false;
        if(plugin.getConfig().getStringList("solaris.disabled-worlds").contains(player.getWorld().getName()))return false;
        return player.hasPermission("bwc.use");
    }
    private void solarPierce(Player player){
        if(!ready(player,"pierce"))return;
        double range=plugin.getConfig().getDouble("solaris.range.solar-pierce",16.0);
        double damage=plugin.getConfig().getDouble("solaris.damage.solar-pierce",8.0);
        Location start=player.getEyeLocation(); Vector direction=start.getDirection().normalize();
        player.getWorld().playSound(player.getLocation(),Sound.ITEM_FIRECHARGE_USE,.9f,1.5f);
        new BukkitRunnable(){
            int step=0; Location point=start.clone();
            @Override public void run(){
                if(step++>=range*4||!point.getBlock().isPassable()){cancel();return;}
                point.add(direction.clone().multiply(.25));
                point.getWorld().spawnParticle(Particle.FLAME,point,3,.06,.06,.06,.01);
                point.getWorld().spawnParticle(Particle.END_ROD,point,1,0,0,0,0);
                for(Entity entity:point.getWorld().getNearbyEntities(point,.55,.55,.55)){
                    if(!(entity instanceof LivingEntity target)||target==player||target.isDead())continue;
                    if(!canDamage(player,target))continue;
                    target.damage(damage,player);target.setFireTicks(Math.max(target.getFireTicks(),30));mark(player,target);
                    target.getWorld().spawnParticle(Particle.FLASH,target.getLocation().add(0,1,0),1);cancel();return;
                }
            }
        }.runTaskTimer(plugin,0L,1L);
        player.sendActionBar(ChatColor.GOLD+"☀ Solar Pierce");
    }
    private void sunRing(Player player){
        if(!ready(player,"ring"))return;
        double radius=plugin.getConfig().getDouble("solaris.range.sun-ring",5.0);
        double damage=plugin.getConfig().getDouble("solaris.damage.sun-ring",5.0);
        Location center=player.getLocation(); player.getWorld().playSound(center,Sound.BLOCK_BEACON_POWER_SELECT,1f,1.6f);
        new BukkitRunnable(){
            int age=0;
            @Override public void run(){
                if(age++>=12){cancel();return;}
                double r=radius*age/12.0;
                for(int i=0;i<48;i++){
                    double a=Math.PI*2*i/48.0;
                    Location p=center.clone().add(Math.cos(a)*r,.15+Math.sin(age*.3)*.12,Math.sin(a)*r);
                    center.getWorld().spawnParticle(Particle.END_ROD,p,1,0,0,0,0);
                    if(age==8&&i%4==0)center.getWorld().spawnParticle(Particle.FLAME,p,2,.08,.08,.08,.01);
                }
                if(age==8)for(Entity entity:center.getWorld().getNearbyEntities(center,radius,2.0,radius)){
                    if(entity instanceof LivingEntity target&&target!=player&&canDamage(player,target)&&target.getLocation().distanceSquared(center)<=radius*radius){
                        target.damage(damage,player);target.setVelocity(target.getVelocity().multiply(.55).setY(Math.max(.12,target.getVelocity().getY())));mark(player,target);
                    }
                }
            }
        }.runTaskTimer(plugin,0L,1L);
        player.sendActionBar(ChatColor.YELLOW+"✧ Sun Ring");
    }
    private void ultimate(Player player){
        if(!ready(player,"ultimate"))return;
        Location center=player.getTargetBlockExact(24)==null?player.getLocation().add(player.getLocation().getDirection().multiply(6)):player.getTargetBlockExact(24).getLocation().add(.5,1,.5);
        double radius=plugin.getConfig().getDouble("solaris.range.ultimate",8.0);
        double damage=plugin.getConfig().getDouble("solaris.damage.ultimate",13.0);
        int chargeTicks=Math.max(10,plugin.getConfig().getInt("solaris.ultimate-charge-ticks",35));
        player.sendTitle(ChatColor.GOLD+"SOLAR APOCALYPSE",ChatColor.YELLOW+"Mặt trời thức tỉnh",5,chargeTicks,10);
        player.getWorld().playSound(center,Sound.BLOCK_BEACON_ACTIVATE,1.5f,.65f);
        new BukkitRunnable(){
            int age=0;
            @Override public void run(){
                age++;double ring=1.0+age*.13;
                for(int i=0;i<36;i++){
                    double a=Math.PI*2*i/36.0;
                    Location p=center.clone().add(Math.cos(a)*ring,2.4+Math.sin(age*.18)*.25,Math.sin(a)*ring);
                    center.getWorld().spawnParticle(Particle.END_ROD,p,1,0,0,0,0);
                }
                center.getWorld().spawnParticle(Particle.FLAME,center.clone().add(0,2.4,0),5,.45,.35,.45,.015);
                if(age>=chargeTicks){
                    center.getWorld().strikeLightningEffect(center);
                    center.getWorld().spawnParticle(Particle.EXPLOSION,center,2,.4,.2,.4,0);
                    center.getWorld().spawnParticle(Particle.FLASH,center.clone().add(0,1,0),2);
                    center.getWorld().spawnParticle(Particle.FLAME,center,90,radius/2,.5,radius/2,.08);
                    center.getWorld().playSound(center,Sound.ENTITY_GENERIC_EXPLODE,1.4f,1.1f);
                    for(Entity entity:center.getWorld().getNearbyEntities(center,radius,radius,radius)){
                        if(entity instanceof LivingEntity target&&target!=player&&canDamage(player,target)&&target.getLocation().distanceSquared(center)<=radius*radius){
                            target.damage(damage,player);mark(player,target);
                        }
                    }
                    cancel();
                }
            }
        }.runTaskTimer(plugin,0L,1L);
        player.sendActionBar(ChatColor.RED+"☀ SOLAR APOCALYPSE");
    }
    private String markKey(Player attacker,LivingEntity target){return attacker.getUniqueId()+":"+target.getUniqueId();}
    private void mark(Player attacker,LivingEntity target){
        markedTargets.put(markKey(attacker,target),System.currentTimeMillis()+plugin.getConfig().getInt("solaris.mark-duration-seconds",6)*1000L);
        target.setGlowing(true);
        Bukkit.getScheduler().runTaskLater(plugin,()->{if(target.isValid())target.setGlowing(false);},30L);
    }
    private boolean canDamage(Player source,LivingEntity target){
        if(target instanceof Player victim)return source.getWorld().getPVP()&&!source.getUniqueId().equals(victim.getUniqueId());
        return !plugin.getConfig().getBoolean("solaris.pvp-only",false);
    }
    private boolean ready(Player player,String key){
        long now=System.currentTimeMillis();
        String configKey=key.equals("pierce")?"solar-pierce":key.equals("ring")?"sun-ring":"ultimate";
        long cooldown=plugin.getConfig().getLong("solaris.cooldown-seconds."+configKey,5)*1000L;
        Map<String,Long> user=cooldowns.computeIfAbsent(player.getUniqueId(),id->new HashMap<>());
        long until=user.getOrDefault(key,0L);
        if(until>now){player.sendActionBar(ChatColor.RED+"Hồi chiêu: "+((until-now+999)/1000)+"s");return false;}
        user.put(key,now+cooldown);return true;
    }
    private void showModel(Player player){
        if(!plugin.getConfig().getBoolean("solaris.model.enabled",true))return;
        removeModel(player.getUniqueId());
        models.put(player.getUniqueId(),new SolarisModel(plugin,player));
        Bukkit.getScheduler().runTaskLater(plugin,()->removeModel(player.getUniqueId()),60L);
    }
    private void removeModel(UUID id){SolarisModel model=models.remove(id);if(model!=null)model.remove();}
    public void shutdown(){
        for(UUID id:new ArrayList<>(models.keySet()))removeModel(id);
        cooldowns.clear();markedTargets.clear();
    }
}