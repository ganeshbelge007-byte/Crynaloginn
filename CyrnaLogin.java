package dev.cyrna.login;

import dev.cyrna.login.auth.AuthService;
import dev.cyrna.login.command.AuthCommand;
import dev.cyrna.login.command.AdminCommand;
import dev.cyrna.login.db.AccountStore;
import dev.cyrna.login.listener.AuthListener;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class CyrnaLogin extends JavaPlugin {
    private AccountStore store;
    private AuthService auth;
    private final MiniMessage mini = MiniMessage.miniMessage();

    @Override public void onEnable() {
        saveDefaultConfig();
        saveResource("messages.yml", false);
        saveResource("security.yml", false);
        saveResource("database.yml", false);
        saveResource("languages/en.yml", false);
        saveResource("languages/hi.yml", false);
        try {
            store = new AccountStore(this);
            auth = new AuthService(this, store);
        } catch (Exception ex) {
            getLogger().severe("Could not initialize secure account storage: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        AuthCommand command = new AuthCommand(this, auth, store);
        for (String name : new String[]{"register","login","changepassword","logout","unregister"}) {
            getCommand(name).setExecutor(command);
        }
        getCommand("cyln").setExecutor(new AdminCommand(this, auth, store));
        Bukkit.getPluginManager().registerEvents(new AuthListener(this, auth), this);
        getLogger().info("CyrnaLogin enabled. SQLite account storage is ready.");
    }

    @Override public void onDisable() {
        if (auth != null) auth.shutdown();
        if (store != null) store.close();
    }

    public String message(String key) {
        String prefix = getConfigText("messages.yml", "prefix", "");
        String body = getConfigText("messages.yml", "messages." + key, "<red>Missing message: " + key);
        return prefix + body;
    }
    private String getConfigText(String file, String path, String fallback) {
        var cfg = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(new java.io.File(getDataFolder(), file));
        return cfg.getString(path, fallback);
    }
    public MiniMessage mini() { return mini; }
    public void reloadAll() {
        reloadConfig();
        auth.reloadSettings();
    }
}
