package br.com.sunshade.clans.model;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class Clan {

    private final UUID id;
    private String tag;
    private String name;

    private ClanTier tier;
    private double bankBalance;
    private int influencePoints;

    private boolean friendlyFire;
    private Map<UUID, ClanRole> members;

    private Set<String> claimedChunks;
    private Location nexusLocation;
    private List<ItemStack> virtualStorage;

    public Clan(String tag, String name, UUID leaderUuid) {
        this(UUID.randomUUID(), tag, name, leaderUuid);
    }

    public Clan(UUID id, String tag, String name, UUID leaderUuid) {
        this.id = id;
        this.tag = tag;
        this.name = name;
        this.tier = ClanTier.BANDO;

        this.members = new HashMap<>();
        this.members.put(leaderUuid, ClanRole.LEADER);

        this.claimedChunks = new HashSet<>();
        this.virtualStorage = new ArrayList<>();

        this.bankBalance = 0.0;
        this.influencePoints = 0;
        this.nexusLocation = null;
        this.friendlyFire = false;
    }

    public boolean canClaimTerritory() {
        return this.tier != ClanTier.BANDO;
    }

    // --- CONFIGURAÇÃO DE LIMITES DE TERRENO ---
    public int getMaxClaims() {
        switch (tier) {
            case BANDO: return 0;
            case ORDEM: return 5;
            case GUILDA: return 25;  // <-- ALTERADO PARA 25
            case IMPERIO: return 50;
            default: return 0;
        }
    }
    // ------------------------------------------

    public void addMember(UUID uuid, ClanRole role) {
        if (this.members == null) this.members = new HashMap<>();
        this.members.put(uuid, role);
    }

    public void removeMember(UUID uuid) {
        if (this.members != null) {
            this.members.remove(uuid);
        }
    }

    public ClanRole getRole(UUID uuid) {
        if (this.members == null) return ClanRole.MEMBER;
        return members.getOrDefault(uuid, ClanRole.MEMBER);
    }

    public UUID getLeaderId() {
        if (members == null) return null;
        for (Map.Entry<UUID, ClanRole> entry : members.entrySet()) {
            if (entry.getValue() == ClanRole.LEADER) {
                return entry.getKey();
            }
        }
        return null;
    }

    public UUID getLeader() {
        return getLeaderId();
    }

    public void addItemToStorage(ItemStack item) {
        if (this.virtualStorage == null) {
            this.virtualStorage = new ArrayList<>();
        }
        this.virtualStorage.add(item);
    }

    public List<ItemStack> getVirtualStorage() {
        return virtualStorage;
    }

    public void setVirtualStorage(List<ItemStack> virtualStorage) {
        this.virtualStorage = virtualStorage;
    }

    public UUID getId() { return id; }

    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public ClanTier getTier() { return tier; }
    public void setTier(ClanTier tier) { this.tier = tier; }

    public double getBankBalance() { return bankBalance; }
    public void setBankBalance(double bankBalance) { this.bankBalance = bankBalance; }

    public int getInfluencePoints() { return influencePoints; }
    public void setInfluencePoints(int influencePoints) { this.influencePoints = influencePoints; }

    public boolean isFriendlyFire() { return friendlyFire; }
    public void setFriendlyFire(boolean friendlyFire) { this.friendlyFire = friendlyFire; }

    public Map<UUID, ClanRole> getMembers() { return members; }
    public void setMembers(Map<UUID, ClanRole> members) { this.members = members; }

    public Set<String> getClaimedChunksSet() { return claimedChunks; }
    public List<String> getClaimedChunks() { return new ArrayList<>(claimedChunks); }

    public void setClaimedChunks(Set<String> claimedChunks) { this.claimedChunks = claimedChunks; }

    public Location getNexusLocation() { return nexusLocation; }
    public void setNexusLocation(Location nexusLocation) { this.nexusLocation = nexusLocation; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Clan clan = (Clan) o;
        return Objects.equals(id, clan.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}