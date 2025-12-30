package br.com.sunshade.clans.listener;

import br.com.sunshade.clans.SunShadeClans; // Import necessário para o construtor funcionar
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ChatInputListener implements Listener {

    public enum InputType {
        INVITE, // Digitar nome para convidar
        DEPOSIT // Digitar valor para depositar
    }

    private final SunShadeClans plugin;
    private final Map<UUID, InputType> waitingForInput = new HashMap<>();
    private final MiniMessage mm = MiniMessage.miniMessage();

    // Construtor compatível com a Main
    public ChatInputListener(SunShadeClans plugin) {
        this.plugin = plugin;
    }

    public void addPlayer(UUID uuid, InputType type) {
        waitingForInput.put(uuid, type);
    }

    // LOWEST: Executa primeiro que todos os outros plugins de chat para poder cancelar
    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();

        if (!waitingForInput.containsKey(playerId)) {
            return;
        }

        // CANCELA IMEDIATAMENTE: Ninguém verá isso no chat global
        event.setCancelled(true);

        InputType type = waitingForInput.remove(playerId);
        String input = event.getMessage(); // Pega o texto puro

        if (input.equalsIgnoreCase("cancelar")) {
            event.getPlayer().sendMessage(mm.deserialize("<red>Ação cancelada."));
            return;
        }

        // Volta para a Thread Principal (Sync) para executar o comando com segurança
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (type == InputType.INVITE) {
                // Simula o comando /clan convidar <nome>
                event.getPlayer().performCommand("clan convidar " + input);
            } else if (type == InputType.DEPOSIT) {
                // Simula o comando /clan depositar <valor>
                event.getPlayer().performCommand("clan depositar " + input);
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        waitingForInput.remove(event.getPlayer().getUniqueId());
    }
}