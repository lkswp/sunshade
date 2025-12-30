package br.com.sunshade.clans.manager;

import br.com.sunshade.clans.model.Clan;
import br.com.sunshade.clans.storage.SQLManager;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.*;

public class ClanManager {

    private final Map<UUID, Clan> clans = new HashMap<>();
    private final Map<String, Clan> clansByName = new HashMap<>();
    private final Map<String, Clan> clansByTag = new HashMap<>();
    private final Map<String, Clan> chunkMap = new HashMap<>();

    private SQLManager sqlManager;

    public void setSQLManager(SQLManager sqlManager) {
        this.sqlManager = sqlManager;
        loadAll();
    }

    private void loadAll() {
        if (sqlManager == null) return;
        List<Clan> loaded = sqlManager.loadClans();
        for (Clan clan : loaded) {
            registerClanInternally(clan);
        }
        Bukkit.getLogger().info("Carregados " + loaded.size() + " clans.");
    }

    public void saveAll() {
        if (sqlManager == null) return;
        for (Clan clan : clans.values()) {
            sqlManager.saveClan(clan);
        }
    }

    public Clan createClan(Player leader, String tag, String name) {
        if (getClanByPlayer(leader) != null) return null;
        if (clansByName.containsKey(name.toLowerCase())) return null;
        if (clansByTag.containsKey(tag.toLowerCase())) return null;

        Clan newClan = new Clan(tag, name, leader.getUniqueId());

        registerClanInternally(newClan);
        if (sqlManager != null) sqlManager.saveClan(newClan);

        return newClan;
    }

    // --- DELETAR O CLÃ COMPLETO ---
    public void disbandClan(Clan clan) {
        if (clan == null) return;

        // 1. Remove Nexus Visualmente (Opcional, mas legal)
        if (clan.getNexusLocation() != null) {
            clan.getNexusLocation().getBlock().setType(Material.AIR);
            clan.getNexusLocation().clone().subtract(0, 1, 0).getBlock().setType(Material.AIR);
        }

        // 2. Remove do Banco de Dados (Isso apaga os Chunks do DB também)
        if (sqlManager != null) {
            sqlManager.deleteClan(clan.getId());
        }

        // 3. Limpa referências de Território em Memória
        // Usa getClaimedChunksSet para garantir acesso direto
        for (String chunkId : clan.getClaimedChunksSet()) {
            chunkMap.remove(chunkId);
        }

        // 4. Remove dos Mapas de Busca
        clansByName.remove(clan.getName().toLowerCase());
        clansByTag.remove(clan.getTag().toLowerCase());
        clans.remove(clan.getId());
    }

    private void registerClanInternally(Clan clan) {
        clans.put(clan.getId(), clan);
        clansByName.put(clan.getName().toLowerCase(), clan);
        clansByTag.put(clan.getTag().toLowerCase(), clan);
        for (String chunkId : clan.getClaimedChunksSet()) {
            chunkMap.put(chunkId, clan);
        }
    }

    public void updateChunkCache(String chunkId, Clan clan, boolean add) {
        if (add) {
            chunkMap.put(chunkId, clan);
        } else {
            chunkMap.remove(chunkId);
        }
    }

    public Clan getClanByPlayer(UUID uuid) {
        for (Clan clan : clans.values()) {
            if (clan.getMembers().containsKey(uuid)) {
                return clan;
            }
        }
        return null;
    }

    public Clan getClanByPlayer(Player player) {
        return getClanByPlayer(player.getUniqueId());
    }

    public Clan getClanByName(String name) {
        return clansByName.get(name.toLowerCase());
    }

    public Clan getClanByTag(String tag) {
        return clansByTag.get(tag.toLowerCase());
    }

    public Collection<Clan> getAllClans() {
        return clans.values();
    }

    public Clan getClanByChunk(Chunk chunk) {
        String id = chunk.getX() + ";" + chunk.getZ() + ";" + chunk.getWorld().getName();
        return chunkMap.get(id);
    }

    public Clan getClanByNexusLocation(Location loc) {
        if (loc == null) return null;
        for (Clan clan : clans.values()) {
            Location nexus = clan.getNexusLocation();
            if (nexus != null) {
                if (nexus.getWorld().getName().equals(loc.getWorld().getName()) &&
                        nexus.getBlockX() == loc.getBlockX() &&
                        nexus.getBlockY() == loc.getBlockY() &&
                        nexus.getBlockZ() == loc.getBlockZ()) {
                    return clan;
                }
            }
        }
        return null;
    }
}