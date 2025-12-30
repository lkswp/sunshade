package br.com.sunshade.clans.gui;

import br.com.sunshade.clans.model.Clan;
import br.com.sunshade.clans.model.ClanTier;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class ClanTierMenu {

    private final MiniMessage mm = MiniMessage.miniMessage();

    public void open(Player player, Clan clan) {
        // Cria inventário de 27 slots (3 linhas)
        Inventory inv = Bukkit.createInventory(null, 27, "Patentes do Clã");

        // Preenche com itens (Vidros de fundo)
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        fillerMeta.setDisplayName(" ");
        filler.setItemMeta(fillerMeta);

        for (int i = 0; i < 27; i++) {
            inv.setItem(i, filler);
        }

        // Posições dos itens no menu (Centralizados)
        // Bando(10), Ordem(12), Guilda(14), Imperio(16)
        int[] slots = {10, 12, 14, 16};
        ClanTier[] tiers = ClanTier.values();

        ClanTier currentTier = clan.getTier();

        for (int i = 0; i < tiers.length; i++) {
            if (i >= slots.length) break;

            ClanTier tier = tiers[i];
            int slot = slots[i];

            // Determina o estado (Passado, Atual, Próximo, Futuro)
            boolean isCurrent = (tier == currentTier);
            boolean isUnlocked = (tier.ordinal() < currentTier.ordinal());
            boolean isNext = (tier.ordinal() == currentTier.ordinal() + 1);

            ItemStack icon;

            if (isCurrent) {
                icon = new ItemStack(Material.LIME_STAINED_GLASS); // Verde (Atual)
            } else if (isUnlocked) {
                icon = new ItemStack(Material.GREEN_STAINED_GLASS_PANE); // Verde Escuro (Já passou)
            } else if (isNext) {
                icon = new ItemStack(Material.GOLD_BLOCK); // Ouro (Próximo objetivo)
            } else {
                icon = new ItemStack(Material.RED_STAINED_GLASS_PANE); // Vermelho (Bloqueado)
            }

            ItemMeta meta = icon.getItemMeta();

            // Nome do Rank
            String colorPrefix = isCurrent ? "<green>" : (isNext ? "<gold>" : (isUnlocked ? "<dark_green>" : "<red>"));
            meta.displayName(mm.deserialize(colorPrefix + "<b>" + tier.name() + "</b>"));

            // Lore (Descrição e Requisitos)
            List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
            lore.add(mm.deserialize(""));

            // Mostra benefícios
            int maxChunks = 0;
            switch(tier) {
                case BANDO: maxChunks = 0; break;
                case ORDEM: maxChunks = 5; break;
                case GUILDA: maxChunks = 25; break; // Atualizado para 25
                case IMPERIO: maxChunks = 50; break;
            }
            lore.add(mm.deserialize("<gray>Territórios Máx: <white>" + maxChunks));
            lore.add(mm.deserialize(""));

            if (isCurrent) {
                lore.add(mm.deserialize("<green>✔ SEU NÍVEL ATUAL"));
            } else if (isUnlocked) {
                lore.add(mm.deserialize("<dark_green>✔ JÁ CONQUISTADO"));
            } else {
                // Para mostrar o custo, olhamos os requisitos do tier anterior para subir para este
                // (Supondo que os custos de upgrade estão definidos no enum ClanTier)
                if (i > 0) {
                    // O custo para virar TIER X geralmente é armazenado no objeto do TIER X-1 (como "next cost")
                    // OU no próprio objeto TIER X (como "custo para desbloquear este").
                    // Baseado no seu ClanCommand, usamos: current.getUpgradeCost() para ir para o next.
                    // Então para mostrar o custo deste Tier, pegamos os dados dele mesmo?
                    // Não, no seu código: current.getNextTier().
                    // Então, para mostrar o custo de virar "GUILDA", olhamos o custo armazenado em "ORDEM".

                    ClanTier prevTier = tiers[i-1];
                    lore.add(mm.deserialize("<yellow><b>REQUISITOS:</b>"));
                    lore.add(mm.deserialize("<gray>• Custo: <green>$" + prevTier.getUpgradeCost()));
                    lore.add(mm.deserialize("<gray>• Influência: <aqua>" + prevTier.getUpgradeInfluence()));
                    if (prevTier.getUpgradeItem() != null) {
                        lore.add(mm.deserialize("<gray>• Item: <light_purple>" + prevTier.getUpgradeItem().name()));
                    }
                }

                if (isNext) {
                    lore.add(mm.deserialize(""));
                    lore.add(mm.deserialize("<gold>➤ CLIQUE PARA EVOLUIR"));
                } else {
                    lore.add(mm.deserialize(""));
                    lore.add(mm.deserialize("<red>🔒 BLOQUEADO (Evolua o anterior)"));
                }
            }

            meta.lore(lore);
            icon.setItemMeta(meta);
            inv.setItem(slot, icon);
        }

        // Botão Voltar
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        backMeta.displayName(mm.deserialize("<red>Voltar"));
        back.setItemMeta(backMeta);
        inv.setItem(22, back);

        player.openInventory(inv);
    }
}