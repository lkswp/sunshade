package br.com.sunshade.clans.model;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

public enum ClanRole {
    MEMBER("Membro", 1, NamedTextColor.GRAY),
    OFFICER("Oficial", 2, NamedTextColor.BLUE),
    LEADER("Líder", 3, NamedTextColor.RED);

    private final String displayName;
    private final int weight;
    private final TextColor color;

    ClanRole(String displayName, int weight, TextColor color) {
        this.displayName = displayName;
        this.weight = weight;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getWeight() {
        return weight;
    }

    public TextColor getColor() {
        return color;
    }

    // Verifica se este cargo é superior ao outro
    public boolean canManage(ClanRole other) {
        return this.weight > other.weight;
    }
}