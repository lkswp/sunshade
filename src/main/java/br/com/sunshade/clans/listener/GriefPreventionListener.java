package br.com.sunshade.clans.listener;

import br.com.sunshade.clans.SunShadeClans;
import br.com.sunshade.clans.config.MessageConfig;
import br.com.sunshade.clans.manager.ClanManager;
import br.com.sunshade.clans.model.Clan;
import br.com.sunshade.clans.model.ClanRole;
import me.ryanhamshire.GriefPrevention.Claim;
import me.ryanhamshire.GriefPrevention.GriefPrevention;
import me.ryanhamshire.GriefPrevention.events.ClaimCreatedEvent;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class GriefPreventionListener implements Listener {

    private final SunShadeClans plugin;
    private final ClanManager clanManager;
    private final MessageConfig msg;

    public GriefPreventionListener(SunShadeClans plugin, ClanManager clanManager, MessageConfig msg) {
        this.plugin = plugin;
        this.clanManager = clanManager;
        this.msg = msg;
    }

    // --- CRIAÇÃO DE CLAIM ---
    // Este evento ocorre logo APÓS o jogador clicar com a pá de ouro e o GP confirmar a criação.
    // Nós verificamos se o local é válido. Se não for, deletamos o claim imediatamente.
    @EventHandler
    public void onClaimCreated(ClaimCreatedEvent event) {
        Claim claim = event.getClaim();

        Player player = null;
        // Tenta identificar o jogador de forma segura
        if (event.getCreator() instanceof Player) {
            player = (Player) event.getCreator();
        } else if (claim.getOwnerName() != null) {
            player = Bukkit.getPlayer(claim.getOwnerName());
        }

        if (player == null) return;

        Location min = claim.getLesserBoundaryCorner();
        Location max = claim.getGreaterBoundaryCorner();

        // Se invadir território proibido
        if (isInvadingClanTerritory(player, min, max)) {

            // Necessário para usar dentro do lambda
            Player finalPlayer = player;

            // AGENDAMENTO: Deletamos o claim 1 tick depois.
            // Isso é crucial! Se deletar na mesma linha, o GP pode bugar ou o claim persistir no banco de dados.
            Bukkit.getScheduler().runTask(plugin, () -> {
                try {
                    // Deleta o claim (true = deletar subclaims também)
                    GriefPrevention.instance.dataStore.deleteClaim(claim, true);

                    finalPlayer.sendMessage(msg.get("general.prefix").append(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<red>Proteção removida! Você violou as regras de território do clã.")));
                    finalPlayer.playSound(finalPlayer.getLocation(), Sound.ENTITY_ITEM_BREAK, 1, 1);
                } catch (Exception e) {
                    plugin.getLogger().warning("Erro ao remover claim invasor: " + e.getMessage());
                }
            });
        }
    }

    // Verifica se a área cobre algum chunk de clã
    private boolean isInvadingClanTerritory(Player player, Location min, Location max) {
        World world = min.getWorld();
        int minChunkX = min.getBlockX() >> 4;
        int minChunkZ = min.getBlockZ() >> 4;
        int maxChunkX = max.getBlockX() >> 4;
        int maxChunkZ = max.getBlockZ() >> 4;

        // Varre todas as chunks que a proteção toca
        for (int x = minChunkX; x <= maxChunkX; x++) {
            for (int z = minChunkZ; z <= maxChunkZ; z++) {
                Chunk chunk = world.getChunkAt(x, z);
                Clan chunkOwner = clanManager.getClanByChunk(chunk);

                // Se a chunk é Natureza (sem dono), tudo bem, continua o loop
                if (chunkOwner == null) continue;

                if (player != null) {
                    Clan playerClan = clanManager.getClanByPlayer(player);

                    // 1. Invasão de Clã Diferente (Inimigo)
                    // Se o jogador não tem clã OU o clã dele não é o dono da terra
                    if (playerClan == null || !playerClan.equals(chunkOwner)) {
                        player.sendMessage(msg.get("territory.enemy_land", "{clan}", chunkOwner.getName()));
                        return true; // É invasão
                    }

                    // 2. Proteção Privada no Próprio Clã (Regra Interna)
                    // Apenas Oficiais e Líderes podem criar proteções privadas dentro do território do clã.
                    // Isso evita que membros novatos tranquem áreas importantes.
                    ClanRole role = playerClan.getRole(player.getUniqueId());
                    if (role == ClanRole.MEMBER) {
                        player.sendMessage(msg.get("general.no_permission"));
                        player.sendMessage("§cApenas Oficiais podem criar proteções privadas no território do Clã.");
                        return true; // É proibido
                    }
                } else {
                    // Se não conseguimos identificar o player, bloqueamos por segurança se tiver dono
                    return true;
                }
            }
        }
        return false; // Nenhuma violação encontrada
    }
}