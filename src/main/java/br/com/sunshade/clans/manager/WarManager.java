package br.com.sunshade.clans.manager;

import br.com.sunshade.clans.model.Clan;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class WarManager {

    // Armazena UUID dos Clãs que estão "Sob Ataque" (Vulneráveis)
    private final Set<UUID> clansAtWar = new HashSet<>();

    // Padrão: 3 jogadores. Pode ser alterado por comando Admin.
    private int minPlayersToStartWar = 3;

    public void startWar(Clan defender) {
        clansAtWar.add(defender.getId());
    }

    public void endWar(Clan defender) {
        clansAtWar.remove(defender.getId());
    }

    public boolean isAtWar(Clan clan) {
        if (clan == null) return false;
        return clansAtWar.contains(clan.getId());
    }

    // Verifica se o jogador pode quebrar blocos naquele clã
    public boolean canBreak(Player player, Clan targetClan) {
        // Se for membro, pode quebrar (construção normal)
        if (targetClan.getMembers().containsKey(player.getUniqueId())) {
            return true;
        }
        // Se não for membro, só pode quebrar se o clã alvo estiver em GUERRA
        return isAtWar(targetClan);
    }

    // --- GETTERS & SETTERS (Admin) ---

    public int getMinPlayersToStartWar() {
        return minPlayersToStartWar;
    }

    public void setMinPlayersToStartWar(int minPlayersToStartWar) {
        this.minPlayersToStartWar = minPlayersToStartWar;
    }
}