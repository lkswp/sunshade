package br.com.sunshade.clans.hook;

import br.com.sunshade.clans.SunShadeClans;
import br.com.sunshade.clans.manager.ClanManager;
import br.com.sunshade.clans.model.Clan;
import br.com.sunshade.clans.model.ClanRole;
import br.com.sunshade.clans.model.ClanTier;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

public class ClanPlaceholderExpansion extends PlaceholderExpansion {

    private final SunShadeClans plugin;
    private final ClanManager clanManager;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final LegacyComponentSerializer legacy = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    public ClanPlaceholderExpansion(SunShadeClans plugin, ClanManager clanManager) {
        this.plugin = plugin;
        this.clanManager = clanManager;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "sunshadeclans";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Lucas";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0";
    }

    @Override
    public boolean persist() {
        return true; // Mantém a expansão ativa mesmo se o PAPI recarregar
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";

        // Placeholder genérico de "tem clan?" (útil para scoreboards condicionais)
        if (params.equalsIgnoreCase("has_clan")) {
            return (clanManager.getClanByPlayer(player.getPlayer()) != null) ? "true" : "false";
        }

        Clan clan = clanManager.getClanByPlayer(player.getPlayer());
        if (clan == null) {
            return ""; // Retorna vazio se não tiver clã
        }

        switch (params.toLowerCase()) {
            case "name":
                return clan.getName();

            case "tag":
                return clan.getTag();

            case "tag_formatted":
                // Pega a cor baseada no Tier e aplica na TAG
                // Retorna em formato Legacy (&) para funcionar em Scoreboards comuns
                return formatTagByTier(clan.getTag(), clan.getTier());

            case "tier":
                // Converte o MiniMessage do Tier para Legacy (com cores)
                return miniToLegacy(clan.getTier().getStylizedName());

            case "tier_raw":
                return clan.getTier().name(); // BANDO, GUILDA (Sem cor)

            case "role":
                ClanRole role = clan.getRole(player.getUniqueId());
                return role.getDisplayName();

            case "balance":
                return String.format("%.0f", clan.getBankBalance());

            case "influence":
                return String.valueOf(clan.getInfluencePoints());

            case "members":
                return String.valueOf(clan.getMembers().size());

            case "max_members":
                return "20"; // Exemplo, ou lógica dinâmica se tiver

            default:
                return null; // Placeholder inválido
        }
    }

    // Utilitário: Transforma a TAG na cor do Tier
    private String formatTagByTier(String tag, ClanTier tier) {
        String format;
        switch (tier) {
            case BANDO:   format = "<gray>[" + tag + "]"; break;
            case ORDEM:   format = "<green>[" + tag + "]"; break;
            case GUILDA:  format = "<gold>[" + tag + "]"; break;
            case IMPERIO: format = "<gradient:#ff5555:#aa0000>[" + tag + "]</gradient>"; break;
            default:      format = "<white>[" + tag + "]";
        }
        return miniToLegacy(format);
    }

    // Utilitário: MiniMessage -> Legacy (&a, &c...) para compatibilidade com Scoreboards
    private String miniToLegacy(String miniMessageText) {
        return legacy.serialize(mm.deserialize(miniMessageText));
    }
}