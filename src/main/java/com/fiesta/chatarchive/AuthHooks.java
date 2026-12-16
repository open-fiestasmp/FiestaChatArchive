package com.fiesta.chatarchive;

import fr.xephi.authme.events.LoginEvent;
import fr.xephi.authme.events.RestoreSessionEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

final class AuthHooks implements Listener {
    private final ChatArchivePlugin plugin;

    AuthHooks(ChatArchivePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLogin(LoginEvent event) {
        plugin.notifyAfterAuthentication(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRestore(RestoreSessionEvent event) {
        plugin.notifyAfterAuthentication(event.getPlayer());
    }
}
