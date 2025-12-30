package br.com.sunshade.clans.model;

import org.bukkit.Material;

public enum ClanTier {
    // Usando HEX para garantir que funcione em qualquer versão do Paper
    // Bando: Cinza
    BANDO("<color:#aaaaaa>Bando</color>", 0, 25000.0, 1000, null),

    // Ordem: Verde
    ORDEM("<color:#55ff55>Ordem</color>", 1, 150000.0, 5000, Material.NETHER_STAR),

    // Guilda: Dourado (Gold)
    GUILDA("<color:#ffaa00>Guilda</color>", 2, 1000000.0, 20000, Material.DRAGON_HEAD),

    // Império: Gradiente Vermelho Sangue (HEX)
    IMPERIO("<gradient:#ff5555:#aa0000>Império</gradient>", 3, 0.0, 0, null);

    private final String stylizedName;
    private final int level;

    private final double upgradeCost;
    private final int upgradeInfluence;
    private final Material upgradeItem;

    ClanTier(String stylizedName, int level, double upgradeCost, int upgradeInfluence, Material upgradeItem) {
        this.stylizedName = stylizedName;
        this.level = level;
        this.upgradeCost = upgradeCost;
        this.upgradeInfluence = upgradeInfluence;
        this.upgradeItem = upgradeItem;
    }

    public ClanTier getNextTier() {
        if (this == IMPERIO) return null;
        return ClanTier.values()[this.ordinal() + 1];
    }

    public String getStylizedName() {
        return stylizedName;
    }

    public int getLevel() {
        return level;
    }

    public double getUpgradeCost() {
        return upgradeCost;
    }

    public int getUpgradeInfluence() {
        return upgradeInfluence;
    }

    public Material getUpgradeItem() {
        return upgradeItem;
    }
}