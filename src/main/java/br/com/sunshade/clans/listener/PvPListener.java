package br.com.sunshade.clans.listener;

import br.com.sunshade.clans.config.MessageConfig;
import br.com.sunshade.clans.manager.ClanManager;
import br.com.sunshade.clans.model.Clan;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

public class PvPListener implements Listener {

    private final ClanManager clanManager;
    private final MessageConfig msg;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public PvPListener(ClanManager clanManager, MessageConfig msg) {
        this.clanManager = clanManager;
        this.msg = msg;
    }

    // --- FOGO AMIGO (Mantenha igual) ---
    @EventHandler
    public void onPvP(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim) || !(event.getDamager() instanceof Player attacker)) {
            return;
        }

        Clan victimClan = clanManager.getClanByPlayer(victim);
        Clan attackerClan = clanManager.getClanByPlayer(attacker);

        if (victimClan != null && attackerClan != null && victimClan.equals(attackerClan)) {
            if (!victimClan.isFriendlyFire()) {
                event.setCancelled(true);
                attacker.sendMessage(msg.get("pvp.friendly_fire_block", "{clan}", victimClan.getName()));
            }
        }
    }

    // --- NOVA MECÂNICA: GANHO DE INFLUÊNCIA POR MORTE ---
    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        // Precisa ter um assassino e ambos precisam ter clã
        if (killer == null) return;

        Clan victimClan = clanManager.getClanByPlayer(victim);
        Clan killerClan = clanManager.getClanByPlayer(killer);

        // Se um deles não tem clã, ou são do mesmo clã, ignora
        if (victimClan == null || killerClan == null || victimClan.equals(killerClan)) return;

        // VALORES CONFIGURÁVEIS
        int influenceChange = 10;

        // 1. Penaliza a Vítima
        int newVictimInfluence = Math.max(0, victimClan.getInfluencePoints() - influenceChange);
        victimClan.setInfluencePoints(newVictimInfluence);

        // Avisa a vítima (ou o clã todo se preferir broadcast)
        victim.sendMessage(msg.get("influence.death_loss"));

        // 2. Recompensa o Assassino
        killerClan.setInfluencePoints(killerClan.getInfluencePoints() + influenceChange);
        killer.sendMessage(msg.get("influence.kill_gain", "{victim}", victimClan.getName()));
    }
}