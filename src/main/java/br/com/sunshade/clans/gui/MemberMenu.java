package br.com.sunshade.clans.gui;

import br.com.sunshade.clans.model.Clan;
import br.com.sunshade.clans.model.ClanRole;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MemberMenu implements InventoryHolder {

    private final Clan clan;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public MemberMenu(Clan clan) {
        this.clan = clan;
        // Tamanho 54 para caber bastante membro + linha de botões
        this.inventory = Bukkit.createInventory(this, 54, "Membros: " + clan.getName());
        loadItems();
    }

    private void loadItems() {
        // Cabeças dos membros
        int slot = 0;
        for (Map.Entry<UUID, ClanRole> entry : clan.getMembers().entrySet()) {
            if (slot >= 45) break; // Limite da página (slots 0 a 44)

            UUID uuid = entry.getKey();
            ClanRole role = entry.getValue();
            OfflinePlayer p = Bukkit.getOfflinePlayer(uuid);

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(p);

            String roleColor = role == ClanRole.LEADER ? "<red>" : (role == ClanRole.OFFICER ? "<green>" : "<gray>");
            meta.displayName(mm.deserialize(roleColor + (p.getName() != null ? p.getName() : "Desconhecido")));

            List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
            lore.add(mm.deserialize("<dark_gray>Cargo: <white>" + role.name()));
            lore.add(mm.deserialize(""));
            lore.add(mm.deserialize("<yellow>Botão Esquerdo: <green>Promover"));
            lore.add(mm.deserialize("<yellow>Botão Direito: <red>Rebaixar/Expulsar"));

            meta.lore(lore);
            head.setItemMeta(meta);
            inventory.setItem(slot++, head);
        }

        // Fundo da barra inferior
        ItemStack glass = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta gMeta = glass.getItemMeta();
        gMeta.setDisplayName(" ");
        glass.setItemMeta(gMeta);
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, glass);
        }

        // --- BOTÃO VOLTAR (Slot 49 - Centro Inferior) ---
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        backMeta.displayName(mm.deserialize("<red>Voltar para o Painel"));
        back.setItemMeta(backMeta);
        inventory.setItem(49, back);
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public Clan getClan() {
        return clan;
    }
}