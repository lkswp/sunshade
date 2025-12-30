package br.com.sunshade.clans.gui;

import br.com.sunshade.clans.model.Clan;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

public class ClanMenuHolder implements InventoryHolder {

    private final Clan clan; // Guardamos o clã aqui para usar no click

    public ClanMenuHolder(Clan clan) {
        this.clan = clan;
    }

    public Clan getClan() {
        return clan;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return null; // Não é necessário retornar nada aqui para essa lógica
    }
}