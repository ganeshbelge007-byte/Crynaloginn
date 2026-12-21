package dev.cyrna.login.command;

import dev.cyrna.login.CyrnaLogin;
import dev.cyrna.login.auth.AuthService;
import dev.cyrna.login.db.AccountStore;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

public final class AuthCommand implements CommandExecutor {
    private final CyrnaLogin plugin; private final AuthService auth; private final AccountStore store;
    public AuthCommand(CyrnaLogin p,AuthService a,AccountStore s){plugin=p;auth=a;store=s;}
    @Override public boolean onCommand(CommandSender sender,Command cmd,String label,String[] args){
        if(!(sender instanceof Player p)){sender.sendMessage("Players only.");return true;}
        if(cmd.getName().equalsIgnoreCase("register")){
            if(args.length!=2){usage(p,"/register <password> <confirmPassword>");return true;} auth.register(p,args[0],args[1]);return true;
        }
        if(cmd.getName().equalsIgnoreCase("login")){
            if(args.length!=1){usage(p,"/login <password>");return true;} auth.login(p,args[0]);return true;
        }
        if(cmd.getName().equalsIgnoreCase("changepassword")){
            if(args.length!=2){usage(p,"/changepassword <old> <new>");return true;} auth.change(p,args[0],args[1]);return true;
        }
        if(cmd.getName().equalsIgnoreCase("logout")){auth.logout(p);return true;}
        if(cmd.getName().equalsIgnoreCase("unregister")){auth.remove(p);return true;}
        return true;
    }
    private void usage(Player p,String u){p.sendMessage(plugin.mini().deserialize(plugin.message("usage").replace("{usage}",u)));}
}
