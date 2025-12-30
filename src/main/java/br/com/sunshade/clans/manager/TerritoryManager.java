package br.com.sunshade.clans.manager;

import br.com.sunshade.clans.config.MessageConfig;
import br.com.sunshade.clans.model.Clan;
import br.com.sunshade.clans.model.ClanRole;
import br.com.sunshade.clans.storage.SQLManager; // Import Novo
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TerritoryManager {

    private final ClanManager clanManager;
    private final MessageConfig msg;

    // Precisamos do SQLManager aqui para salvar direto
    private SQLManager sqlManager;

    private final Map<UUID, PendingAction> pendingActions = new HashMap<>();
    private final double CLAIM_COST = 1000.0;
    private final int CLAIM_INFLUENCE = 50;
    private final String ALLOWED_WORLD = "world";

    public TerritoryManager(ClanManager clanManager, MessageConfig msg) {
        this.clanManager = clanManager;
        this.msg = msg;
    }

    // Setter para injetar o SQLManager depois (ou mude o construtor se preferir)
    public void setSQLManager(SQLManager sqlManager) {
        this.sqlManager = sqlManager;
    }

    private enum ActionType { CLAIM, UNCLAIM }
    private static class PendingAction {
        ActionType type;
        Chunk chunk;
        String chunkId;
        Clan clan;
        public PendingAction(ActionType type, Chunk chunk, String chunkId, Clan clan) {
            this.type = type;
            this.chunk = chunk;
            this.chunkId = chunkId;
            this.clan = clan;
        }
    }

    public void handleChunkAction(Player player, Clan clan) {
        if (!player.getWorld().getName().equals(ALLOWED_WORLD)) {
            player.sendMessage(msg.get("territory.wrong_world"));
            player.playSound(player.getLocation(), Sound.BLOCK_GLASS_BREAK, 1, 0.5f);
            return;
        }

        Chunk chunk = player.getLocation().getChunk();
        String chunkId = chunk.getX() + ";" + chunk.getZ() + ";" + chunk.getWorld().getName();
        Clan owner = clanManager.getClanByChunk(chunk);

        if (owner == null) {
            requestClaim(player, clan, chunk, chunkId);
        } else if (owner.equals(clan)) {
            requestUnclaim(player, clan, chunk, chunkId);
        } else {
            player.sendMessage(msg.get("territory.enemy_land", "{clan}", owner.getName()));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
        }
    }

    private void requestClaim(Player player, Clan clan, Chunk chunk, String chunkId) {
        if (clan.getRole(player.getUniqueId()) != ClanRole.LEADER) {
            player.sendMessage(msg.get("pvp.leader_only"));
            return;
        }
        if (!clan.canClaimTerritory()) {
            player.sendMessage(msg.get("territory.rank_needed"));
            return;
        }
        if (clan.getClaimedChunks().size() >= clan.getMaxClaims()) {
            player.sendMessage(msg.get("territory.limit_reached"));
            return;
        }
        if (clan.getBankBalance() < CLAIM_COST) {
            player.sendMessage(msg.get("territory.no_money", "{cost}", String.valueOf(CLAIM_COST)));
            return;
        }
        if (clan.getInfluencePoints() < CLAIM_INFLUENCE) {
            player.sendMessage(msg.get("territory.no_influence", "{cost}", String.valueOf(CLAIM_INFLUENCE)));
            return;
        }

        pendingActions.put(player.getUniqueId(), new PendingAction(ActionType.CLAIM, chunk, chunkId, clan));
        visualizeChunk(player, chunk, Particle.HAPPY_VILLAGER);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1, 1);

        int centerX = (chunk.getX() * 16) + 8;
        int centerZ = (chunk.getZ() * 16) + 8;
        player.sendMessage(msg.get("territory.confirm_claim", "{money}", String.valueOf(CLAIM_COST), "{influence}", String.valueOf(CLAIM_INFLUENCE), "{x}", String.valueOf(centerX), "{z}", String.valueOf(centerZ)));
    }

    private void requestUnclaim(Player player, Clan clan, Chunk chunk, String chunkId) {
        if (clan.getRole(player.getUniqueId()) != ClanRole.LEADER) {
            player.sendMessage(msg.get("pvp.leader_only"));
            return;
        }
        pendingActions.put(player.getUniqueId(), new PendingAction(ActionType.UNCLAIM, chunk, chunkId, clan));
        visualizeChunk(player, chunk, Particle.FLAME);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1, 1);

        double refund = CLAIM_COST / 2;
        int centerX = (chunk.getX() * 16) + 8;
        int centerZ = (chunk.getZ() * 16) + 8;
        player.sendMessage(msg.get("territory.confirm_unclaim", "{refund}", String.valueOf(refund), "{x}", String.valueOf(centerX), "{z}", String.valueOf(centerZ)));
    }

    public void confirmAction(Player player) {
        if (!pendingActions.containsKey(player.getUniqueId())) {
            player.sendMessage(msg.get("territory.no_pending"));
            return;
        }

        PendingAction action = pendingActions.remove(player.getUniqueId());
        Clan clan = action.clan;

        if (action.type == ActionType.CLAIM) {
            if (clan.getBankBalance() < CLAIM_COST || clan.getInfluencePoints() < CLAIM_INFLUENCE) {
                player.sendMessage(msg.get("territory.no_money", "{cost}", String.valueOf(CLAIM_COST)));
                return;
            }

            boolean isFirstClaim = clan.getClaimedChunks().isEmpty();

            clan.setBankBalance(clan.getBankBalance() - CLAIM_COST);
            clan.setInfluencePoints(clan.getInfluencePoints() - CLAIM_INFLUENCE);

            // 1. Atualiza memória
            clan.getClaimedChunksSet().add(action.chunkId);
            clanManager.updateChunkCache(action.chunkId, clan, true);

            // 2. SALVA NO BANCO IMEDIATAMENTE (Otimização)
            if (sqlManager != null) {
                sqlManager.addChunk(action.chunkId, clan.getId());
                sqlManager.saveClan(clan); // Salva saldo e nexus
            }

            if (isFirstClaim) {
                int x = (action.chunk.getX() * 16) + 8;
                int z = (action.chunk.getZ() * 16) + 8;
                int y = (int) player.getLocation().getY();
                Location nexusLoc = new Location(player.getWorld(), x, y, z);

                nexusLoc.getBlock().setType(Material.BEACON);
                nexusLoc.clone().subtract(0, 1, 0).getBlock().setType(Material.OBSIDIAN);

                clan.setNexusLocation(nexusLoc);
                // Salva Nexus no banco
                if (sqlManager != null) sqlManager.saveClan(clan);

                player.sendMessage(msg.get("general.prefix").append(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<gradient:gold:yellow><b>NEXUS ESTABELECIDO!</b></gradient> <gray>Proteja este Beacon com sua vida.")));
                player.getWorld().strikeLightningEffect(nexusLoc);
            }

            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1, 1);
            player.sendMessage(msg.get("territory.claimed"));

        } else if (action.type == ActionType.UNCLAIM) {
            // 1. Atualiza memória
            clan.getClaimedChunksSet().remove(action.chunkId);
            clanManager.updateChunkCache(action.chunkId, clan, false);

            // 2. REMOVE DO BANCO IMEDIATAMENTE
            if (sqlManager != null) {
                sqlManager.removeChunk(action.chunkId);
            }

            double refund = CLAIM_COST / 2;
            clan.setBankBalance(clan.getBankBalance() + refund);
            // Salva saldo
            if (sqlManager != null) sqlManager.saveClan(clan);

            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_BREAK, 1, 2);
            player.sendMessage(msg.get("territory.unclaimed", "{refund}", String.valueOf(refund)));
        }
    }

    private void visualizeChunk(Player player, Chunk chunk, Particle particle) {
        int minX = chunk.getX() * 16;
        int minZ = chunk.getZ() * 16;
        int y = (int) player.getLocation().getY() + 1;
        for (int i = 0; i <= 16; i += 2) {
            player.spawnParticle(particle, minX + i, y, minZ, 1, 0, 0, 0, 0);
            player.spawnParticle(particle, minX + i, y, minZ + 16, 1, 0, 0, 0, 0);
            player.spawnParticle(particle, minX, y, minZ + i, 1, 0, 0, 0, 0);
            player.spawnParticle(particle, minX + 16, y, minZ + i, 1, 0, 0, 0, 0);
        }
    }
}