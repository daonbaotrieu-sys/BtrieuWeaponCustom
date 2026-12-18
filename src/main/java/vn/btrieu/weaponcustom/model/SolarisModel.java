package vn.btrieu.weaponcustom.model;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class SolarisModel {
    private final JavaPlugin plugin;
    private final List<ItemDisplay> parts = new ArrayList<>();
    private BukkitTask task;
    private final UUID owner;
    private int tick;
    public SolarisModel(JavaPlugin plugin, Player player) { this.plugin=plugin; this.owner=player.getUniqueId(); spawn(player); }
    private void spawn(Player player) {
        Location base=handLocation(player);
        parts.add(makePart(base,Material.GOLDEN_SWORD,0.72f));
        parts.add(makePart(base,Material.GOLD_INGOT,0.32f));
        parts.add(makePart(base,Material.ORANGE_STAINED_GLASS,0.22f));
        int period=Math.max(1,plugin.getConfig().getInt("solaris.model.update-period-ticks",2));
        task=plugin.getServer().getScheduler().runTaskTimer(plugin,()->{
            Player holder=plugin.getServer().getPlayer(owner);
            if(holder==null||!holder.isOnline()||!holder.isValid()){remove();return;}
            update(holder);
        },1L,period);
    }
    private ItemDisplay makePart(Location location,Material material,float scale) {
        ItemDisplay display=location.getWorld().spawn(location,ItemDisplay.class,entity->{
            entity.setItemStack(new ItemStack(material));
            entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setPersistent(false);
            entity.setViewRange((float)plugin.getConfig().getDouble("solaris.model.view-range",48.0));
            entity.setShadowRadius(0.0f); entity.setShadowStrength(0.0f);
        });
        display.setTransformation(new org.bukkit.util.Transformation(
            new org.joml.Vector3f(-0.5f,-0.5f,-0.5f),new org.joml.Quaternionf(),
            new org.joml.Vector3f(scale,scale,scale),new org.joml.Quaternionf()));
        return display;
    }
    private void update(Player player) {
        tick++; Location hand=handLocation(player); Vector forward=hand.getDirection().normalize();
        Vector right=new Vector(-forward.getZ(),0,forward.getX()).normalize(); Vector up=new Vector(0,1,0);
        double wobble=Math.sin(tick*0.12)*0.025;
        Location blade=hand.clone().add(forward.clone().multiply(0.52)).add(up.clone().multiply(wobble));
        Location guard=blade.clone().add(right.clone().multiply(0.12)).add(up.clone().multiply(-0.12));
        Location gem=blade.clone().add(forward.clone().multiply(0.12)).add(up.clone().multiply(0.08));
        if(parts.size()>=3){parts.get(0).teleport(blade);parts.get(1).teleport(guard);parts.get(2).teleport(gem);}
    }
    private Location handLocation(Player player) {
        Location eye=player.getEyeLocation(); Vector forward=eye.getDirection().normalize();
        Vector right=new Vector(-forward.getZ(),0,forward.getX()).normalize();
        return eye.clone().add(forward.multiply(0.42)).add(right.multiply(0.28)).add(0,-0.34,0);
    }
    public void remove() {
        if(task!=null){task.cancel();task=null;}
        for(ItemDisplay part:parts)if(part!=null&&part.isValid())part.remove();
        parts.clear();
    }
}