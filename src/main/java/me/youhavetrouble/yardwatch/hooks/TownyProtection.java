package me.youhavetrouble.yardwatch.hooks;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.event.executors.TownyActionEventExecutor;
import com.palmergames.bukkit.towny.object.TownyWorld;
import com.palmergames.bukkit.towny.utils.CombatUtil;
import com.palmergames.bukkit.towny.utils.EntityTypeUtil;
import me.youhavetrouble.yardwatch.Protection;
import me.youhavetrouble.yardwatch.YardWatch;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;

public class TownyProtection implements Protection {

    private final YardWatch plugin;

    private final TownyAPI api;

    public TownyProtection(YardWatch plugin) {
        this.plugin = plugin;

        this.api = TownyAPI.getInstance();
    }

    @Override
    public boolean isEnabled() {
        return this.plugin.getServer().getPluginManager().isPluginEnabled("Towny");
    }

    @Override
    public boolean isProtected(Location location) {
        if (!isEnabled()) {
            return false;
        }

        final TownyWorld world = this.api.getTownyWorld(location.getWorld());
        if (world == null || !world.isUsingTowny()) {
            return false;
        }

        // If building isn't enabled in the world, then consider everything to be protected
        return !world.getUnclaimedZoneBuild() || !this.api.isWilderness(location);
    }

    @Override
    public boolean canBreakBlock(Player player, BlockState blockState) {
        if (!isEnabled() || !this.api.isTownyWorld(blockState.getWorld())) {
            return true;
        }

        return TownyActionEventExecutor.canDestroy(player, blockState.getLocation(), blockState.getType());
    }

    @Override
    public boolean canPlaceBlock(Player player, Location location) {
        if (!isEnabled() || !this.api.isTownyWorld(location.getWorld())) {
            return true;
        }

        // This would work best if a material could be passed to the method, it would also help decide whether to do a build or item_use permission test
        return TownyActionEventExecutor.canBuild(player, location.getBlock());
    }

    @Override
    public boolean canInteract(Player player, BlockState blockState) {
        if (!isEnabled() || !this.api.isTownyWorld(blockState.getWorld())) {
            return true;
        }

        // There's separate flags in Towny for 'switch' (flipping a lever, pushing a button, opening containers) and 'item use' (placing a bucket of water,
        // using flint and steel, throwing a pearl). Both could be considered "interacting", but switch would seem the closest.
        return TownyActionEventExecutor.canSwitch(player, blockState.getLocation(), blockState.getType());
    }

    @Override
    public boolean canInteract(Player player, Entity target) {
        if (!isEnabled() || !this.api.isTownyWorld(player.getWorld())) {
            return true;
        }

        // This type of interaction honestly doesn't really have great API in Towny, use a naïve destroy check instead for now.
        return TownyActionEventExecutor.canDestroy(player, target.getLocation(), EntityTypeUtil.parseEntityToMaterial(target.getType(), Material.STONE));
    }

    @Override
    public boolean canDamage(Entity damager, Entity target) {
        if (!isEnabled()) return true;

        return !CombatUtil.preventDamageCall(damager, target, EntityDamageEvent.DamageCause.CUSTOM);
    }
}
