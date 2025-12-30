package br.com.sunshade.clans.listener;

import br.com.sunshade.clans.manager.ClanManager;
import br.com.sunshade.clans.model.Clan;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Chunk;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import java.time.Duration;
import java.util.Objects;

public class TerritoryListener implements Listener {

    private final ClanManager clanManager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public TerritoryListener(ClanManager clanManager) {
        this.clanManager = clanManager;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        // Otimização: Só processa se mudou de bloco X ou Z (ignora olhar e pulo vertical no mesmo bloco)
        if (event.getFrom().getBlockX() == event.getTo().getBlockX() &&
                event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }

        Chunk fromChunk = event.getFrom().getChunk();
        Chunk toChunk = event.getTo().getChunk();

        // Se não mudou de Chunk, não faz nada
        if (fromChunk.equals(toChunk)) return;

        Clan fromClan = clanManager.getClanByChunk(fromChunk);
        Clan toClan = clanManager.getClanByChunk(toChunk);

        // Se o dono da Chunk não mudou (Ex: andar entre chunks do MESMO clã), ignora
        if (Objects.equals(fromClan, toClan)) return;

        Player player = event.getPlayer();

        if (toClan != null) {
            // --- ENTROU EM TERRITÓRIO DE CLÃ ---
            Clan playerClan = clanManager.getClanByPlayer(player);

            // Define cor: Verde (Aliado) ou Vermelho (Inimigo)
            boolean isAlly = (playerClan != null && playerClan.equals(toClan));

            String titleMain;
            String subTitle;

            if (isAlly) {
                // Estilo Aliado
                titleMain = "<gradient:#55ff55:#00aa00><b>🛡 " + toClan.getName() + "</b></gradient>";
                subTitle = "<gray>Bem-vindo ao lar, guerreiro.";
            } else {
                // Estilo Inimigo
                titleMain = "<gradient:#ff4b2b:#ff416c><b>⚔ " + toClan.getName() + "</b></gradient>";

                // Mostra se é zona de guerra ou protegida
                String pvpStatus = toClan.isFriendlyFire() ? "<red>PERIGO (PvP ON)" : "<green>Protegido";
                subTitle = "<gray>Domínio de <white>" + toClan.getTag() + " <gray>• " + pvpStatus;
            }

            Title title = Title.title(
                    mm.deserialize(titleMain),
                    mm.deserialize(subTitle),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(2000), Duration.ofMillis(500))
            );
            player.showTitle(title);

        } else {
            // --- SAIU PARA NATUREZA ---
            Title title = Title.title(
                    mm.deserialize("<gradient:#b3ffab:#12fff7><b>🍃 Natureza</b></gradient>"),
                    mm.deserialize("<gray>Terras sem dono"),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1500), Duration.ofMillis(500))
            );
            player.showTitle(title);
        }
    }
}