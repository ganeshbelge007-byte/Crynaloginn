package dev.cyrna.login.listener;

import dev.cyrna.login.CyrnaLogin;
import dev.cyrna.login.auth.AuthService;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.entity.Player;

public final class AuthListener implements Listener {
    private final CyrnaLogin plugin; private final AuthService auth;
    public AuthListener(CyrnaLogin p,AuthService a){plugin=p;auth=a;}
    @EventHandler public void join(PlayerJoinEvent e){auth.begin(e.getPlayer());}
    @EventHandler public void quit(PlayerQuitEvent e){auth.adminLogout(e.getPlayer());}
    @EventHandler(ignoreCancelled=true) public void move(PlayerMoveEvent e){
        if(!auth.isAuthenticated(e.getPlayer().getUniqueId())&&plugin.getConfig().getBoolean("settings.block-movement",true)&&e.getTo()!=null&&
          (e.getFrom().getX()!=e.getTo().getX()||e.getFrom().getY()!=e.getTo().getY()||e.getFrom().getZ()!=e.getTo().getZ())){
            e.setTo(e.getFrom());
        }
    }
    @EventHandler public void chat(AsyncPlayerChatEvent e){
        if(!auth.isAuthenticated(e.getPlayer().getUniqueId())&&plugin.getConfig().getBoolean("settings.block-chat",true)){e.setCancelled(true);e.getPlayer().sendMessage(plugin.mini().deserialize(plugin.message("need-login")));}
    }
    @EventHandler public void command(PlayerCommandPreprocessEvent e){
        if(auth.isAuthenticated(e.getPlayer().getUniqueId())||!plugin.getConfig().getBoolean("settings.block-commands",true))return;
        String root=e.getMessage().substring(1).split(" ")[0].toLowerCase();
        var allowed=plugin.getConfig().getStringList("settings.allowed-commands");
        if(!allowed.contains(root)){e.setCancelled(true);e.getPlayer().sendMessage(plugin.mini().deserialize(plugin.message("need-login")));}
    }
    @EventHandler public void inventory(InventoryClickEvent e){
        if(e.getWhoClicked() instanceof Player p&&!auth.isAuthenticated(p.getUniqueId())&&plugin.getConfig().getBoolean("settings.block-inventory",true))e.setCancelled(true);
    }
    @EventHandler public void damage(EntityDamageEvent e){
        if(e.getEntity() instanceof Player p&&!auth.isAuthenticated(p.getUniqueId())&&plugin.getConfig().getBoolean("settings.block-damage",true))e.setCancelled(true);
    }
    @EventHandler public void interact(PlayerInteractEvent e){if(!auth.isAuthenticated(e.getPlayer().getUniqueId()))e.setCancelled(true);}
    @EventHandler public void drop(PlayerDropItemEvent e){if(!auth.isAuthenticated(e.getPlayer().getUniqueId()))e.setCancelled(true);}
    @EventHandler public void pickup(PlayerAttemptPickupItemEvent e){if(!auth.isAuthenticated(e.getPlayer().getUniqueId()))e.setCancelled(true);}
}
