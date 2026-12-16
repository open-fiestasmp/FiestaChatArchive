package com.fiesta.chatarchive;

import fr.xephi.authme.api.v3.AuthMeApi;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class ChatArchivePlugin extends JavaPlugin implements Listener {
    private static final Set<String> AUDITED_COMMANDS = Set.of(
            "op", "deop", "ban", "pardon", "ban-ip", "pardon-ip", "kick",
            "gamemode", "give", "clear", "whitelist", "stop", "restart", "lp", "luckperms"
    );

    private final Set<UUID> notified = new HashSet<>();
    private PublicArchive archive;
    private boolean authEnabled;
    private boolean essentialsChatEnabled;

    @Override public void onEnable() {
        saveDefaultConfig();
        Path path = getDataFolder().toPath().resolve("public-chat.jsonl");
        try {
            archive = new PublicArchive(path, getLogger());
        } catch (IOException ex) {
            getLogger().severe("Public chat archive could not be opened: " + ex.getClass().getSimpleName());
        }
        authEnabled = Bukkit.getPluginManager().isPluginEnabled("AuthMe");
        essentialsChatEnabled = Bukkit.getPluginManager().isPluginEnabled("EssentialsChat");
        Bukkit.getPluginManager().registerEvents(this, this);
        if (authEnabled) Bukkit.getPluginManager().registerEvents(new AuthHooks(this), this);
        if (essentialsChatEnabled) Bukkit.getPluginManager().registerEvents(new PublicChatHooks(this), this);
        getLogger().info("Chat privacy notices enabled. Private messages are not archived.");
    }

    @Override public void onDisable() {
        if (archive != null) archive.close();
        notified.clear();
    }

    void recordPublic(String sender, String message) {
        if (archive != null) archive.record(sender, message);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPaperChat(AsyncChatEvent event) {
        if (!essentialsChatEnabled) {
            recordPublic(event.getPlayer().getName(),
                    PlainTextComponentSerializer.plainText().serialize(event.message()));
        }
    }

    void notifyAfterAuthentication(Player player) {
        Bukkit.getScheduler().runTask(this, () -> {
            if (!player.isOnline() || notified.contains(player.getUniqueId())) return;
            if (authEnabled && !AuthMeApi.getInstance().isAuthenticated(player)) return;
            notified.add(player.getUniqueId());
            player.sendMessage(ChatColor.GOLD + "[FiestaSMP] " + ChatColor.WHITE + "Chat notice");
            player.sendMessage(ChatColor.GRAY + "Public chat is visible to everyone and may be reviewed by staff.");
            player.sendMessage(ChatColor.GRAY + "Memorable public messages may appear in the server MOTD with your name.");
            player.sendMessage(ChatColor.GRAY + "Whispers and party chat are for participants. Avoid sharing sensitive info.");
            player.sendMessage(ChatColor.GRAY + "Private chat is not end-to-end encrypted.");
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        notifyAfterAuthentication(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        notified.remove(event.getPlayer().getUniqueId());
    }

    static String auditRoot(String command) {
        String label = command.strip().replaceFirst("^/", "").split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        int colon = label.indexOf(':');
        if (colon >= 0) label = label.substring(colon + 1);
        return AUDITED_COMMANDS.contains(label) ? label : null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String root = auditRoot(event.getMessage());
        if (root != null) getLogger().info("Command requested by " + event.getPlayer().getName() + " /" + root);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsoleCommand(ServerCommandEvent event) {
        String root = auditRoot(event.getCommand());
        if (root != null) getLogger().info("Command requested by " + event.getSender().getName() + " /" + root);
    }
}
