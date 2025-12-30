package br.com.sunshade.clans.manager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ClanInviteManager {

    // Armazena: UUID do Jogador Convidado -> TAG do Clã que convidou
    private final Map<UUID, String> pendingInvites = new HashMap<>();

    public void createInvite(UUID playerUuid, String clanTag) {
        pendingInvites.put(playerUuid, clanTag);
    }

    public String getInviteClanTag(UUID playerUuid) {
        return pendingInvites.get(playerUuid);
    }

    public boolean hasInvite(UUID playerUuid) {
        return pendingInvites.containsKey(playerUuid);
    }

    public void removeInvite(UUID playerUuid) {
        pendingInvites.remove(playerUuid);
    }
}