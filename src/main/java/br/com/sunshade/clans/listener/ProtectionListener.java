package br.com.sunshade.clans.listener;

import br.com.sunshade.clans.SunShadeClans;
import br.com.sunshade.clans.config.MessageConfig;
import br.com.sunshade.clans.manager.ClanManager;
import br.com.sunshade.clans.manager.WarManager;
import br.com.sunshade.clans.model.Clan;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;

public class ProtectionListener implements Listener {

    private final SunShadeClans plugin;
    private final ClanManager clanManager;
    private final WarManager warManager;
    private final MessageConfig msg;

    public ProtectionListener(SunShadeClans plugin, ClanManager clanManager, WarManager warManager, MessageConfig msg) {
        this.plugin = plugin;
        this.clanManager = clanManager;
        this.warManager = warManager;
        this.msg = msg;
    }

    // --- PROTEÇÃO DE QUEBRA E NEXUS ---
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Chunk chunk = event.getBlock().getChunk();
        Clan landOwner = clanManager.getClanByChunk(chunk);

        if (landOwner == null) return;

        Location blockLoc = event.getBlock().getLocation();
        if (landOwner.getNexusLocation() != null &&
                landOwner.getNexusLocation().getBlockX() == blockLoc.getBlockX() &&
                landOwner.getNexusLocation().getBlockY() == blockLoc.getBlockY() &&
                landOwner.getNexusLocation().getBlockZ() == blockLoc.getBlockZ()) {

            handleNexusBreak(event, player, landOwner);
            return;
        }

        if (!warManager.canBreak(player, landOwner)) {
            event.setCancelled(true);
            player.sendMessage(msg.get("war.protected"));
        }
    }

    // --- PROTEÇÃO DE COLOCAR ---
    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Clan landOwner = clanManager.getClanByChunk(event.getBlock().getChunk());

        if (landOwner == null) return;

        if (!warManager.canBreak(player, landOwner)) {
            event.setCancelled(true);
            player.sendMessage(msg.get("war.protected"));
        }
    }

    // --- LÓGICA DE DESTRUIÇÃO DO NEXUS (COM SAQUE) ---
    private void handleNexusBreak(BlockBreakEvent event, Player attacker, Clan victimClan) {
        if (!warManager.isAtWar(victimClan)) {
            event.setCancelled(true);
            attacker.sendMessage(msg.get("war.nexus_protected"));
            return;
        }

        // Bloqueia destruição pelo próprio dono
        if (victimClan.getMembers().containsKey(attacker.getUniqueId())) {
            event.setCancelled(true);
            attacker.sendMessage(msg.get("general.prefix").append(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<red>Você não pode destruir seu próprio Nexus!")));
            return;
        }

        // --- SISTEMA DE SAQUE (LOOT) ---
        Clan attackerClan = clanManager.getClanByPlayer(attacker);

        if (attackerClan != null) {
            double stolenMoney = victimClan.getBankBalance();
            int stolenInfluence = victimClan.getInfluencePoints();

            // Transfere o dinheiro e a influência
            attackerClan.setBankBalance(attackerClan.getBankBalance() + stolenMoney);
            attackerClan.setInfluencePoints(attackerClan.getInfluencePoints() + stolenInfluence);

            // Zera o clã vítima (só por garantia, já que vai ser deletado)
            victimClan.setBankBalance(0);
            victimClan.setInfluencePoints(0);

            // Anuncia o Saque no Chat
            Bukkit.broadcast(msg.get("war.nexus_looted",
                    "{attacker}", attackerClan.getName(),
                    "{money}", String.format("%.2f", stolenMoney),
                    "{influence}", String.valueOf(stolenInfluence)
            ));

            attacker.playSound(attacker.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 0.5f);
        }

        // --- DESTRUIÇÃO ---
        Location loc = event.getBlock().getLocation();

        // Broadcast Global da Queda
        Bukkit.broadcast(msg.get("war.nexus_destroyed", "{clan}", victimClan.getName()));

        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), Sound.ENTITY_WITHER_DEATH, 1, 0.5f);
            p.showTitle(Title.title(
                    net.kyori.adventure.text.Component.text("IMPÉRIO DESTRUÍDO").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED),
                    net.kyori.adventure.text.Component.text("O Clã " + victimClan.getName() + " caiu.")
            ));
        }

        // Agenda a Destruição Total (15 segundos)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            // Spawna TNTs
            loc.getWorld().spawnEntity(loc.clone().add(0, 1, 0), EntityType.TNT);
            loc.getWorld().spawnEntity(loc.clone().add(1, 1, 0), EntityType.TNT);
            loc.getWorld().spawnEntity(loc.clone().add(0, 1, 1), EntityType.TNT);

            // Desfaz o Clã (e apaga terrenos via SQLManager)
            clanManager.disbandClan(victimClan);

            // Remove da Guerra
            warManager.endWar(victimClan);

        }, 20L * 15L); // 15 Segundos
    }
}