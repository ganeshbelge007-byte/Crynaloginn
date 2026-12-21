package dev.cyrna.login.command;

import dev.cyrna.login.CyrnaLogin;
import dev.cyrna.login.auth.AuthService;
import dev.cyrna.login.db.AccountStore;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

public final class AdminCommand implements CommandExecutor {
    private final CyrnaLogin plugin; private final AuthService auth; private final AccountStore store;
    public AdminCommand(CyrnaLogin p,AuthService a,AccountStore s){plugin=p;auth=a;store=s;}
    @Override public boolean onCommand(CommandSender sender,Command cmd,String label,String[] args){
        if(args.length==0){sender.sendMessage("/cyln <login|logout|unregister|info|reload|lock|unlock|sessions> <player>");return true;}
        String sub=args[0].toLowerCase();
        if(sub.equals("reload")){if(!sender.hasPermission("cyrnalogin.admin.reload"))return deny(sender);plugin.reloadAll();sender.sendMessage(plugin.mini().deserialize(plugin.message("reload")));return true;}
        if(args.length<2){sender.sendMessage("Usage: /cyln "+sub+" <player>");return true;}
        Player target=Bukkit.getPlayerExact(args[1]);
        if(target==null){sender.sendMessage("Player must be online for this operation.");return true;}
        String perm="cyrnalogin.admin."+sub;
        if(!sender.hasPermission(perm))return deny(sender);
        switch(sub){
            case "login" -> auth.adminLogin(target);
            case "logout" -> auth.adminLogout(target);
            case "unregister" -> auth.remove(target);
            case "lock" -> target.kick(net.kyori.adventure.text.Component.text("Account locked by an administrator."));
            case "unlock" -> auth.adminUnlock(target.getUniqueId());
            case "info" -> sender.sendMessage("Player="+target.getName()+" authenticated="+auth.isAuthenticated(target.getUniqueId())+" attempts="+auth.attempts(target.getUniqueId())+" locked="+auth.locked(target.getUniqueId()));
            case "sessions" -> sender.sendMessage("Authenticated="+auth.isAuthenticated(target.getUniqueId()));
            default -> sender.sendMessage("Unknown subcommand.");
        }
        if(!sub.equals("info")&&!sub.equals("sessions"))sender.sendMessage(plugin.mini().deserialize(plugin.message("admin-done")));
        return true;
    }
    private boolean deny(CommandSender s){s.sendMessage(plugin.mini().deserialize(plugin.message("no-permission")));return true;}
}
