package br.com.sunshade.clans.listener;

import br.com.sunshade.clans.config.MessageConfig;
import br.com.sunshade.clans.manager.ClanManager;
import br.com.sunshade.clans.model.Clan;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot; // Importante para evitar duplicação de eventos
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

public class NexusListener implements Listener {

    private final ClanManager clanManager;
    private final MessageConfig msg;
    private final Map<Material, Integer> sacrificeValues = new HashMap<>();

    public NexusListener(ClanManager clanManager, MessageConfig msg) {
        this.clanManager = clanManager;
        this.msg = msg;

        // Configuração de Valores
        sacrificeValues.put(Material.DIAMOND, 5);
        sacrificeValues.put(Material.EMERALD, 3);
        sacrificeValues.put(Material.NETHERITE_INGOT, 20);
        sacrificeValues.put(Material.GOLD_INGOT, 1);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        // Filtros Básicos
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return; // Ignora mão secundária (off-hand) para não duplicar
        if (event.getClickedBlock() == null) return;
        if (event.getClickedBlock().getType() != Material.BEACON) return;

        Location clickedLoc = event.getClickedBlock().getLocation();
        Clan clan = clanManager.getClanByNexusLocation(clickedLoc);

        // Se não for Nexus, deixa o jogo seguir normal
        if (clan == null) return;

        // BLOQUEIA O MENU VANILLA DO BEACON (Sempre)
        event.setCancelled(true);

        Player player = event.getPlayer();
        Clan playerClan = clanManager.getClanByPlayer(player);

        // Verifica se é o dono
        if (playerClan == null || !playerClan.equals(clan)) {
            player.sendMessage("§cEste Nexus pertence ao clã " + clan.getName() + ".");
            player.playSound(player.getLocation(), Sound.BLOCK_CHEST_LOCKED, 1, 0.5f);
            return;
        }

        // --- CORREÇÃO DO BUG DO PACK ---
        // Pegamos o item direto da mão do inventário para garantir a precisão
        ItemStack handItem = player.getInventory().getItemInMainHand();

        // 1. Verifica se é item de sacrifício
        if (handItem != null && sacrificeValues.containsKey(handItem.getType())) {

            int valuePerItem = sacrificeValues.get(handItem.getType());
            int amount = handItem.getAmount(); // Pega a quantidade exata (Ex: 64)
            int totalInfluence = valuePerItem * amount; // Ex: 5 * 64 = 320

            // Remove TUDO da mão
            player.getInventory().setItemInMainHand(null);

            // Aplica a Influência Total
            clan.setInfluencePoints(clan.getInfluencePoints() + totalInfluence);

            // Feedback
            player.playSound(player.getLocation(), Sound.BLOCK_END_PORTAL_FRAME_FILL, 1, 1);
            player.sendMessage(msg.get("influence.sacrifice_success",
                    "{item}", handItem.getType().name(),
                    "{amount}", String.valueOf(totalInfluence)
            ));
            return;
        }

        // 2. Se não for item de sacrifício, mostra info
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
        player.sendMessage("");
        player.sendMessage("§6§l✦ ESTATÍSTICAS DO NEXUS ✦");
        player.sendMessage("§f Clã: §e" + clan.getName());
        player.sendMessage("§f Influência: §b" + clan.getInfluencePoints());
        player.sendMessage("§f Saldo: §a$" + String.format("%.2f", clan.getBankBalance()));
        player.sendMessage("");
        player.sendMessage("§7ℹ Para ganhar influência, clique aqui segurando:");
        player.sendMessage("§7  Diamante, Esmeralda, Ouro ou Netherite.");
        player.sendMessage("");
    }
}