package dev.cyrna.login.auth;

import dev.cyrna.login.CyrnaLogin;
import dev.cyrna.login.db.AccountStore;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.mindrot.jbcrypt.BCrypt;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class AuthService {
    private final CyrnaLogin plugin;
    private final AccountStore store;
    private final Set<UUID> authenticated = ConcurrentHashMap.newKeySet();
    private final Map<UUID,Integer> failures = new ConcurrentHashMap<>();
    private final Map<UUID,Long> lockedUntil = new ConcurrentHashMap<>();
    private final Map<UUID,Long> sessionExpiry = new ConcurrentHashMap<>();
    private final Map<UUID,Long> joinedAt = new ConcurrentHashMap<>();
    private volatile int maxAttempts, lockSeconds, timeoutSeconds, sessionMinutes, minLength, maxLength, cost;

    public AuthService(CyrnaLogin plugin, AccountStore store) {
        this.plugin=plugin; this.store=store; reloadSettings();
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            long now=System.currentTimeMillis();
            for(Player p:Bukkit.getOnlinePlayers()) {
                if (!authenticated.contains(p.getUniqueId()) && now - joinedAt.getOrDefault(p.getUniqueId(), now) > timeoutSeconds*1000L) {
                    p.kick(plugin.mini().deserialize(plugin.message("timeout")));
                }
                Long expiry=sessionExpiry.get(p.getUniqueId());
                if (expiry!=null && expiry<now) logout(p);
            }
        },20L,20L);
    }
    public void reloadSettings() {
        maxAttempts=plugin.getConfig().getInt("settings.max-login-attempts",5);
        lockSeconds=plugin.getConfig().getInt("settings.lockout-seconds",300);
        timeoutSeconds=plugin.getConfig().getInt("settings.login-timeout-seconds",60);
        sessionMinutes=plugin.getConfig().getInt("settings.session-duration-minutes",30);
        minLength=plugin.getConfig().getInt("settings.min-password-length",8);
        maxLength=plugin.getConfig().getInt("settings.max-password-length",72);
        var sec=org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(new java.io.File(plugin.getDataFolder(),"security.yml"));
        cost=Math.max(10,Math.min(15,sec.getInt("security.bcrypt-cost",12)));
    }
    public boolean isAuthenticated(UUID id){return authenticated.contains(id);}
    public void begin(Player p) {
        store.find(p.getUniqueId()).whenComplete((account,error)->Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline()) return;
            if(error!=null){plugin.getLogger().severe("Account lookup failed: "+error.getMessage()); p.kick(net.kyori.adventure.text.Component.text("Authentication storage error.")); return;}
            if(account==null) p.sendMessage(plugin.mini().deserialize(plugin.message("need-register")));
            else {
                long until=Math.max(lockedUntil.getOrDefault(p.getUniqueId(),0L),account.lockedUntil());
                if(until>System.currentTimeMillis()) p.kick(net.kyori.adventure.text.Component.text("Account temporarily locked."));
                else p.sendMessage(plugin.mini().deserialize(plugin.message("need-login")));
            }
        }));
    }
    public void register(Player p,String password,String confirm) {
        if(password==null||!password.equals(confirm)){tell(p,"password-mismatch");return;}
        if(password.length()<minLength||password.length()>maxLength){p.sendMessage(plugin.mini().deserialize(plugin.message("weak-password").replace("{min}",String.valueOf(minLength))));return;}
        store.find(p.getUniqueId()).thenCompose(a -> {
            if(a!=null) return CompletableFuture.failedFuture(new IllegalStateException("exists"));
            return CompletableFuture.supplyAsync(()->BCrypt.hashpw(password,BCrypt.gensalt(cost))).thenCompose(hash->store.create(p.getUniqueId(),p.getName(),hash,ip(p)).thenApply(v->hash));
        }).whenComplete((hash,error)->Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline())return;
            if(error!=null){tell(p,error.getCause() instanceof IllegalStateException?"already-registered":"wrong-password");return;}
            authenticated.add(p.getUniqueId()); sessionExpiry.put(p.getUniqueId(),System.currentTimeMillis()+sessionMinutes*60000L); tell(p,"registered");
        }));
    }
    public void login(Player p,String password) {
        long now=System.currentTimeMillis(), until=lockedUntil.getOrDefault(p.getUniqueId(),0L);
        if(until>now){p.sendMessage(plugin.mini().deserialize(plugin.message("attempts-locked").replace("{seconds}",String.valueOf((until-now)/1000)));return;}
        store.find(p.getUniqueId()).thenApply(a->a!=null&&BCrypt.checkpw(password,a.hash())).whenComplete((ok,error)->Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline())return;
            if(error!=null){tell(p,"wrong-password");return;}
            if(!Boolean.TRUE.equals(ok)){
                int n=failures.merge(p.getUniqueId(),1,Integer::sum);
                if(n>=maxAttempts){long lock=System.currentTimeMillis()+lockSeconds*1000L;lockedUntil.put(p.getUniqueId(),lock);store.lock(p.getUniqueId(),lock);alert(p);}
                tell(p,"wrong-password");return;
            }
            failures.remove(p.getUniqueId()); lockedUntil.remove(p.getUniqueId()); authenticated.add(p.getUniqueId());
            sessionExpiry.put(p.getUniqueId(),System.currentTimeMillis()+sessionMinutes*60000L);
            store.updateIp(p.getUniqueId(),ip(p)); tell(p,"logged-in");
        }));
    }
    public void logout(Player p){authenticated.remove(p.getUniqueId());sessionExpiry.remove(p.getUniqueId());tell(p,"logged-out");}
    public void remove(Player p){store.remove(p.getUniqueId()).whenComplete((v,e)->Bukkit.getScheduler().runTask(plugin,()->{if(e==null){authenticated.remove(p.getUniqueId());tell(p,"unregistered");}else tell(p,"wrong-password");}));}
    public void change(Player p,String old,String next) {
        if(next.length()<minLength||next.length()>maxLength){tell(p,"weak-password");return;}
        store.find(p.getUniqueId()).thenCompose(a->{
            if(a==null||!BCrypt.checkpw(old,a.hash())) return CompletableFuture.failedFuture(new SecurityException());
            return CompletableFuture.supplyAsync(()->BCrypt.hashpw(next,BCrypt.gensalt(cost))).thenCompose(h->store.updatePassword(p.getUniqueId(),h));
        }).whenComplete((v,e)->Bukkit.getScheduler().runTask(plugin,()->tell(p,e==null?"changed-password":"wrong-password")));
    }
    public void adminLogin(Player p){authenticated.add(p.getUniqueId());sessionExpiry.put(p.getUniqueId(),System.currentTimeMillis()+sessionMinutes*60000L);}
    public void adminLogout(Player p){authenticated.remove(p.getUniqueId());sessionExpiry.remove(p.getUniqueId());}
    public void adminUnlock(UUID id){lockedUntil.remove(id);store.lock(id,0);}
    public int attempts(UUID id){return failures.getOrDefault(id,0);}
    public boolean locked(UUID id){return lockedUntil.getOrDefault(id,0L)>System.currentTimeMillis();}
    public void shutdown(){authenticated.clear();sessionExpiry.clear();joinedAt.clear();}
    private String ip(Player p){return p.getAddress()==null?"unknown":p.getAddress().getAddress().getHostAddress();}
    private void tell(Player p,String key){p.sendMessage(plugin.mini().deserialize(plugin.message(key)));}
    private void alert(Player p){plugin.getLogger().warning("Brute-force lockout for "+p.getName()+" from "+ip(p));for(Player a:Bukkit.getOnlinePlayers())if(a.hasPermission("cyrnalogin.admin")&&plugin.getConfig().getBoolean("security.alert-admins",true))a.sendMessage(plugin.mini().deserialize(plugin.message("admin-alert").replace("{player}",p.getName()).replace("{ip}",ip(p))));}
}
