package br.com.sunshade.clans.listener;

import br.com.sunshade.clans.manager.ClanManager;
import br.com.sunshade.clans.model.Clan;
import br.com.sunshade.clans.model.ClanTier;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Chunk;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Random;

public class TaxListener implements Listener {

    private final ClanManager clanManager;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Random random = new Random();

    public TaxListener(ClanManager clanManager) {
        this.clanManager = clanManager;
    }

    @EventHandler
    public void onMinerTax(BlockDropItemEvent event) {
        Player player = event.getPlayer();
        Chunk chunk = event.getBlock().getChunk();

        Clan landOwner = clanManager.getClanByChunk(chunk);

        // Se a terra não tem dono, ou o dono não é IMPÉRIO, ignora
        if (landOwner == null || landOwner.getTier() != ClanTier.IMPERIO) return;

        // Se o jogador é o líder do clã dono, não cobra imposto
        if (landOwner.getLeader().equals(player.getUniqueId())) return;

        List<Item> drops = event.getItems();
        if (drops.isEmpty()) return;

        // 10% de chance de cobrar imposto
        if (random.nextInt(100) < 10) {
            Item dropEntity = drops.get(0);
            ItemStack itemStack = dropEntity.getItemStack();

            // Deposita no baú virtual do clã
            landOwner.addItemToStorage(itemStack.clone());

            // Remove o item do mundo
            dropEntity.remove();

            player.sendActionBar(mm.deserialize("<red>-1 " + itemStack.getType().name() + " (Imposto para " + landOwner.getName() + ")"));
        }
    }
}