package br.com.sunshade.clans.gui;

import br.com.sunshade.clans.model.Clan;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

public class ClanMenu {

    private final MiniMessage mm = MiniMessage.miniMessage();

    public void openMenu(Player player, Clan clan) {
        Inventory inv = Bukkit.createInventory(null, 45, "Painel do Clã: " + clan.getName());

        // Fundo (Vidro Preto)
        ItemStack grayGlass = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta glassMeta = grayGlass.getItemMeta();
        glassMeta.setDisplayName(" ");
        grayGlass.setItemMeta(glassMeta);

        for (int i = 0; i < 45; i++) {
            inv.setItem(i, grayGlass);
        }

        // --- 1. INFO (Centro Topo) ---
        ItemStack info = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta skullMeta = (SkullMeta) info.getItemMeta();
        if (clan.getLeaderId() != null) {
            skullMeta.setOwningPlayer(Bukkit.getOfflinePlayer(clan.getLeaderId()));
        }
        skullMeta.displayName(mm.deserialize("<gradient:#ffd700:#ff8c00><b>" + clan.getName() + "</b> (" + clan.getTag() + ")</gradient>"));
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        lore.add(mm.deserialize("<gray>Nível: <white>" + clan.getTier().name()));
        lore.add(mm.deserialize("<gray>Líder: <white>" + (clan.getLeaderId() != null ? Bukkit.getOfflinePlayer(clan.getLeaderId()).getName() : "N/A")));
        lore.add(mm.deserialize(""));
        lore.add(mm.deserialize("<gray>Banco: <green>$" + String.format("%.2f", clan.getBankBalance())));
        lore.add(mm.deserialize("<gray>Influência: <yellow>" + clan.getInfluencePoints()));
        skullMeta.lore(lore);
        info.setItemMeta(skullMeta);
        inv.setItem(13, info);

        // --- LINHA DO MEIO (Gestão) ---

        // 2. UPGRADE (Beacon - Slot 20)
        ItemStack upgrade = new ItemStack(Material.BEACON);
        ItemMeta upgradeMeta = upgrade.getItemMeta();
        upgradeMeta.displayName(mm.deserialize("<gradient:#b3ffab:#12fff7><b>Evoluir Clã</b></gradient>"));
        upgradeMeta.lore(List.of(mm.deserialize("<gray>Ver patentes e requisitos.")));
        upgrade.setItemMeta(upgradeMeta);
        inv.setItem(20, upgrade);

        // 3. MEMBROS (Livro - Slot 22)
        ItemStack members = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta membersMeta = members.getItemMeta();
        membersMeta.displayName(mm.deserialize("<gold>Membros"));
        membersMeta.lore(List.of(
                mm.deserialize("<gray>Gerenciar jogadores."),
                mm.deserialize("<gray>Total: <white>" + clan.getMembers().size())
        ));
        members.setItemMeta(membersMeta);
        inv.setItem(22, members);

        // 4. PVP (Espada - Slot 24)
        Material pvpMat = clan.isFriendlyFire() ? Material.IRON_SWORD : Material.SHIELD;
        ItemStack pvp = new ItemStack(pvpMat);
        ItemMeta pvpMeta = pvp.getItemMeta();
        String status = clan.isFriendlyFire() ? "<red>ATIVADO (Perigo)" : "<green>PROTEGIDO";
        pvpMeta.displayName(mm.deserialize("<red>Fogo Amigo"));
        pvpMeta.lore(List.of(
                mm.deserialize("<gray>Status: " + status),
                mm.deserialize("<yellow>Clique para alterar.")
        ));
        pvp.setItemMeta(pvpMeta);
        inv.setItem(24, pvp);

        // --- LINHA DE BAIXO (Ações) ---

        // 5. CONVIDAR (Papel - Slot 30) - RESTAURADO
        ItemStack invite = new ItemStack(Material.PAPER);
        ItemMeta inviteMeta = invite.getItemMeta();
        inviteMeta.displayName(mm.deserialize("<aqua>Convidar Jogador"));
        inviteMeta.lore(List.of(mm.deserialize("<gray>Clique para digitar o nome.")));
        invite.setItemMeta(inviteMeta);
        inv.setItem(30, invite);

        // 6. TERRITÓRIO (Mapa - Slot 31)
        ItemStack land = new ItemStack(Material.FILLED_MAP);
        ItemMeta landMeta = land.getItemMeta();
        landMeta.displayName(mm.deserialize("<green>Territórios"));
        landMeta.lore(List.of(
                mm.deserialize("<gray>Terras: <white>" + clan.getClaimedChunks().size() + "/" + clan.getMaxClaims()),
                mm.deserialize("<yellow>Use /clan claim para dominar.")
        ));
        land.setItemMeta(landMeta);
        inv.setItem(31, land);

        // 7. DEPOSITAR (Ouro - Slot 32) - RESTAURADO
        ItemStack deposit = new ItemStack(Material.GOLD_INGOT);
        ItemMeta depositMeta = deposit.getItemMeta();
        depositMeta.displayName(mm.deserialize("<gold>Depositar Ouro"));
        depositMeta.lore(List.of(mm.deserialize("<gray>Clique para doar dinheiro ao clã.")));
        deposit.setItemMeta(depositMeta);
        inv.setItem(32, deposit);

        player.openInventory(inv);
    }
}