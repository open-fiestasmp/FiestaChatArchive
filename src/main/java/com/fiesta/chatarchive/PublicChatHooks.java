package com.fiesta.chatarchive;

import net.essentialsx.api.v2.events.chat.GlobalChatEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

final class PublicChatHooks implements Listener {
    private final ChatArchivePlugin plugin;

    PublicChatHooks(ChatArchivePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGlobalChat(GlobalChatEvent event) {
        plugin.recordPublic(event.getPlayer().getName(), event.getMessage());
    }
}
