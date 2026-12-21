package dev.cyrna.login.db;

import dev.cyrna.login.CyrnaLogin;
import java.io.File;
import java.sql.*;
import java.util.UUID;
import java.util.concurrent.*;

public final class AccountStore implements AutoCloseable {
    private final ExecutorService executor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "CyrnaLogin-Database"); t.setDaemon(true); return t;
    });
    private final String url;

    public AccountStore(CyrnaLogin plugin) throws SQLException {
        File db = new File(plugin.getDataFolder(), "accounts.db");
        this.url = "jdbc:sqlite:" + db.getAbsolutePath();
        try (Connection c = DriverManager.getConnection(url); Statement s = c.createStatement()) {
            s.executeUpdate("PRAGMA journal_mode=WAL");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS accounts (uuid TEXT PRIMARY KEY, name TEXT NOT NULL, password_hash TEXT NOT NULL, last_ip TEXT, created_at INTEGER NOT NULL, locked_until INTEGER NOT NULL DEFAULT 0)");
        }
    }
    private Connection connection() throws SQLException { return DriverManager.getConnection(url); }
    public CompletableFuture<Account> find(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection c=connection(); PreparedStatement p=c.prepareStatement("SELECT * FROM accounts WHERE uuid=?")) {
                p.setString(1, uuid.toString());
                try (ResultSet r=p.executeQuery()) {
                    if (!r.next()) return null;
                    return new Account(uuid, r.getString("name"), r.getString("password_hash"), r.getString("last_ip"), r.getLong("created_at"), r.getLong("locked_until"));
                }
            } catch (SQLException e) { throw new CompletionException(e); }
        }, executor);
    }
    public CompletableFuture<Void> create(UUID id, String name, String hash, String ip) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c=connection(); PreparedStatement p=c.prepareStatement("INSERT INTO accounts(uuid,name,password_hash,last_ip,created_at) VALUES(?,?,?,?,?)")) {
                p.setString(1,id.toString()); p.setString(2,name); p.setString(3,hash); p.setString(4,ip); p.setLong(5,System.currentTimeMillis()); p.executeUpdate();
            } catch (SQLException e) { throw new CompletionException(e); }
        }, executor);
    }
    public CompletableFuture<Void> updatePassword(UUID id, String hash) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c=connection(); PreparedStatement p=c.prepareStatement("UPDATE accounts SET password_hash=? WHERE uuid=?")) {
                p.setString(1,hash); p.setString(2,id.toString()); p.executeUpdate();
            } catch(SQLException e){ throw new CompletionException(e); }
        }, executor);
    }
    public CompletableFuture<Void> updateIp(UUID id, String ip) {
        return CompletableFuture.runAsync(() -> {
            try(Connection c=connection(); PreparedStatement p=c.prepareStatement("UPDATE accounts SET last_ip=? WHERE uuid=?")) {
                p.setString(1,ip); p.setString(2,id.toString()); p.executeUpdate();
            } catch(SQLException e){ throw new CompletionException(e); }
        }, executor);
    }
    public CompletableFuture<Void> remove(UUID id) {
        return CompletableFuture.runAsync(() -> {
            try(Connection c=connection(); PreparedStatement p=c.prepareStatement("DELETE FROM accounts WHERE uuid=?")) {
                p.setString(1,id.toString()); p.executeUpdate();
            } catch(SQLException e){ throw new CompletionException(e); }
        }, executor);
    }
    public CompletableFuture<Void> lock(UUID id, long until) {
        return CompletableFuture.runAsync(() -> {
            try(Connection c=connection(); PreparedStatement p=c.prepareStatement("UPDATE accounts SET locked_until=? WHERE uuid=?")) {
                p.setLong(1,until); p.setString(2,id.toString()); p.executeUpdate();
            } catch(SQLException e){ throw new CompletionException(e); }
        }, executor);
    }
    @Override public void close() { executor.shutdown(); }
    public record Account(UUID uuid, String name, String hash, String ip, long createdAt, long lockedUntil) {}
}
