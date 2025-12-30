package br.com.sunshade.clans.storage;

import br.com.sunshade.clans.SunShadeClans; // IMPORTANTE: Resolve o erro de 'SunShadeClans'
import br.com.sunshade.clans.model.Clan;
import br.com.sunshade.clans.model.ClanRole;
import br.com.sunshade.clans.model.ClanTier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.logging.Level;

public class SQLManager {

    private final SunShadeClans plugin; // Variável que permite usar getLogger() e getDataFolder()
    private Connection connection;

    public SQLManager(SunShadeClans plugin) {
        this.plugin = plugin;
        init();
    }

    private void init() {
        try {
            // Cria o arquivo database.db na pasta do plugin
            File file = new File(plugin.getDataFolder(), "database.db");
            if (!file.exists()) {
                file.getParentFile().mkdirs();
                file.createNewFile();
            }

            // Conecta ao SQLite
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());

            createTables();
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Erro ao conectar no Banco de Dados!", e);
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void createTables() {
        try (Statement st = connection.createStatement()) {
            // Tabela de CLÃS
            st.execute("CREATE TABLE IF NOT EXISTS clans (" +
                    "uuid VARCHAR(36) PRIMARY KEY, " +
                    "tag VARCHAR(10), " +
                    "name VARCHAR(32), " +
                    "leader_id VARCHAR(36), " +
                    "tier VARCHAR(20), " +
                    "balance DOUBLE, " +
                    "influence INT, " +
                    "friendly_fire BOOLEAN, " +
                    "members TEXT, " +
                    "nexus_loc TEXT" +
                    ");");

            // Tabela OTIMIZADA para CHUNKS (Um chunk por linha)
            st.execute("CREATE TABLE IF NOT EXISTS clan_chunks (" +
                    "chunk_id VARCHAR(64) PRIMARY KEY, " +
                    "clan_id VARCHAR(36)" +
                    ");");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // --- SALVAR CLÃ (INSERT/UPDATE) ---
    public void saveClan(Clan clan) {
        String sql = "REPLACE INTO clans (uuid, tag, name, leader_id, tier, balance, influence, friendly_fire, members, nexus_loc) VALUES(?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, clan.getId().toString());
            ps.setString(2, clan.getTag());
            ps.setString(3, clan.getName());
            ps.setString(4, clan.getLeaderId().toString());
            ps.setString(5, clan.getTier().name());
            ps.setDouble(6, clan.getBankBalance());
            ps.setInt(7, clan.getInfluencePoints());
            ps.setBoolean(8, clan.isFriendlyFire());
            ps.setString(9, serializeMembers(clan.getMembers()));
            ps.setString(10, serializeLocation(clan.getNexusLocation()));
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // --- CARREGAR CLÃS (LOAD) ---
    public List<Clan> loadClans() {
        List<Clan> clans = new ArrayList<>();
        String sql = "SELECT * FROM clans";

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                try {
                    UUID id = UUID.fromString(rs.getString("uuid"));
                    String tag = rs.getString("tag");
                    String name = rs.getString("name");
                    UUID leaderId = UUID.fromString(rs.getString("leader_id"));

                    Clan clan = new Clan(id, tag, name, leaderId);
                    clan.setTier(ClanTier.valueOf(rs.getString("tier")));
                    clan.setBankBalance(rs.getDouble("balance"));
                    clan.setInfluencePoints(rs.getInt("influence"));
                    clan.setFriendlyFire(rs.getBoolean("friendly_fire"));
                    clan.setMembers(deserializeMembers(rs.getString("members")));
                    clan.setNexusLocation(deserializeLocation(rs.getString("nexus_loc")));

                    // Carrega os chunks deste clã da tabela separada
                    loadClanChunks(clan);

                    clans.add(clan);
                } catch (Exception ex) {
                    plugin.getLogger().warning("Erro ao carregar clan: " + ex.getMessage());
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return clans;
    }

    // --- DELETAR CLÃ (DELETE) ---
    public void deleteClan(UUID clanId) {
        // Deleta o clã
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM clans WHERE uuid = ?")) {
            ps.setString(1, clanId.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Deleta TODOS os chunks desse clã (Limpeza da Guerra)
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM clan_chunks WHERE clan_id = ?")) {
            ps.setString(1, clanId.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // --- GERENCIAMENTO DE CHUNKS (OTIMIZADO) ---

    // Adiciona UM chunk (chamado na hora da compra)
    public void addChunk(String chunkId, UUID clanId) {
        String sql = "REPLACE INTO clan_chunks (chunk_id, clan_id) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, chunkId);
            ps.setString(2, clanId.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Remove UM chunk (chamado na hora do unclaim)
    public void removeChunk(String chunkId) {
        String sql = "DELETE FROM clan_chunks WHERE chunk_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, chunkId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Carrega os chunks de um clã específico
    private void loadClanChunks(Clan clan) {
        String sql = "SELECT chunk_id FROM clan_chunks WHERE clan_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, clan.getId().toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    clan.getClaimedChunksSet().add(rs.getString("chunk_id"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // --- SERIALIZADORES ---

    private String serializeMembers(Map<UUID, ClanRole> members) {
        if (members == null || members.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<UUID, ClanRole> entry : members.entrySet()) {
            sb.append(entry.getKey()).append(":").append(entry.getValue().name()).append(",");
        }
        return sb.toString();
    }

    private Map<UUID, ClanRole> deserializeMembers(String data) {
        Map<UUID, ClanRole> map = new HashMap<>();
        if (data == null || data.isEmpty()) return map;
        for (String part : data.split(",")) {
            try {
                String[] pair = part.split(":");
                if (pair.length == 2) map.put(UUID.fromString(pair[0]), ClanRole.valueOf(pair[1]));
            } catch (Exception ignored) {}
        }
        return map;
    }

    private String serializeLocation(Location loc) {
        if (loc == null) return "null";
        return loc.getWorld().getName() + ";" + loc.getX() + ";" + loc.getY() + ";" + loc.getZ();
    }

    private Location deserializeLocation(String data) {
        if (data == null || data.equals("null") || data.isEmpty()) return null;
        try {
            String[] parts = data.split(";");
            if (parts.length == 4) {
                World w = Bukkit.getWorld(parts[0]);
                if (w != null) return new Location(w, Double.parseDouble(parts[1]), Double.parseDouble(parts[2]), Double.parseDouble(parts[3]));
            }
        } catch (Exception ignored) {}
        return null;
    }
}