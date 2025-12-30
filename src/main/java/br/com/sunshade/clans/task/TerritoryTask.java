package br.com.sunshade.clans.task;

import br.com.sunshade.clans.manager.ClanManager;
import br.com.sunshade.clans.model.Clan;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Objects;

public class TerritoryTask extends BukkitRunnable {

    private final ClanManager clanManager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public TerritoryTask(ClanManager clanManager) {
        this.clanManager = clanManager;
    }

    @Override
    public void run() {
        for (Player player : org.bukkit.Bukkit.getOnlinePlayers()) {
            // 1. Action Bar Dinâmica
            updateActionBar(player);

            // 2. Partículas Inteligentes (Bordas Coloridas)
            visualizeConnectedClaims(player);
        }
    }

    private void updateActionBar(Player player) {
        Chunk chunk = player.getLocation().getChunk();
        Clan owner = clanManager.getClanByChunk(chunk);

        String msg;
        if (owner == null) {
            // Natureza
            msg = "<gradient:#b3ffab:#12fff7>🍃 Natureza</gradient>";
        } else {
            // Território de Clã
            Clan playerClan = clanManager.getClanByPlayer(player);
            boolean isAlly = (playerClan != null && playerClan.equals(owner));

            String color = isAlly ? "<green>" : "<red>";
            String icon = isAlly ? "🛡" : "⚔";

            // Lógica de Status dinâmico
            String status;
            if (isAlly) {
                // Para membros do clã: Mostra se o PvP está ativado entre eles
                status = owner.isFriendlyFire() ? "<red>Fogo Amigo ON" : "<green>Seguro";
            } else {
                // Para invasores: Aviso de Perigo
                status = "<dark_red><b>⚠ PERIGO!</b>";
            }

            // Ex: "⚔ [TAG] NomeDoClan | ⚠ PERIGO!"
            msg = color + icon + " <b>[" + owner.getTag() + "] " + owner.getName() + "</b> <dark_gray>| " + status;
        }

        player.sendActionBar(mm.deserialize(msg));
    }

    private void visualizeConnectedClaims(Player player) {
        Clan playerClan = clanManager.getClanByPlayer(player);

        Chunk center = player.getLocation().getChunk();
        World world = player.getWorld();
        int radius = 1; // Raio 3x3 para visualização

        double y = player.getLocation().getY() + 0.5;
        if (y < -60 || y > 320) return;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int cx = center.getX() + dx;
                int cz = center.getZ() + dz;

                if (!world.isChunkLoaded(cx, cz)) continue;
                Chunk currentChunk = world.getChunkAt(cx, cz);

                Clan chunkOwner = clanManager.getClanByChunk(currentChunk);

                if (chunkOwner != null) {
                    // Cor da borda: Verde para aliado, Vermelho para invasor
                    Color color = (playerClan != null && playerClan.equals(chunkOwner)) ? Color.LIME : Color.RED;
                    drawSmartBorders(player, world, currentChunk, chunkOwner, y, color);
                }
            }
        }
    }

    private void drawSmartBorders(Player player, World world, Chunk chunk, Clan subjectClan, double y, Color color) {
        int cx = chunk.getX();
        int cz = chunk.getZ();

        int minX = cx * 16;
        int minZ = cz * 16;
        int maxX = minX + 16;
        int maxZ = minZ + 16;

        Particle.DustOptions dust = new Particle.DustOptions(color, 1.0f);

        // Norte
        if (needsBorder(world, cx, cz - 1, subjectClan)) {
            for (double x = minX; x <= maxX; x += 1.0) {
                player.spawnParticle(Particle.DUST, x, y, minZ, 1, dust);
            }
        }

        // Sul
        if (needsBorder(world, cx, cz + 1, subjectClan)) {
            for (double x = minX; x <= maxX; x += 1.0) {
                player.spawnParticle(Particle.DUST, x, y, maxZ, 1, dust);
            }
        }

        // Oeste
        if (needsBorder(world, cx - 1, cz, subjectClan)) {
            for (double z = minZ; z <= maxZ; z += 1.0) {
                player.spawnParticle(Particle.DUST, minX, y, z, 1, dust);
            }
        }

        // Leste
        if (needsBorder(world, cx + 1, cz, subjectClan)) {
            for (double z = minZ; z <= maxZ; z += 1.0) {
                player.spawnParticle(Particle.DUST, maxX, y, z, 1, dust);
            }
        }
    }

    private boolean needsBorder(World world, int x, int z, Clan subjectClan) {
        if (!world.isChunkLoaded(x, z)) return true;
        Chunk neighbor = world.getChunkAt(x, z);
        Clan neighborOwner = clanManager.getClanByChunk(neighbor);
        return !Objects.equals(subjectClan, neighborOwner);
    }
}