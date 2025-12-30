package br.com.sunshade.clans.command;

import br.com.sunshade.clans.config.MessageConfig;
import br.com.sunshade.clans.gui.ClanMenu;
import br.com.sunshade.clans.hook.EconomyHook;
import br.com.sunshade.clans.manager.ClanInviteManager;
import br.com.sunshade.clans.manager.ClanManager;
import br.com.sunshade.clans.manager.TerritoryManager;
import br.com.sunshade.clans.manager.WarManager;
import br.com.sunshade.clans.model.Clan;
import br.com.sunshade.clans.model.ClanRole;
import br.com.sunshade.clans.model.ClanTier;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class ClanCommand implements CommandExecutor {

    private final ClanManager clanManager;
    private final ClanInviteManager inviteManager;
    private final MessageConfig msg;
    private final EconomyHook economyHook;
    private final ClanMenu clanMenu;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final TerritoryManager territoryManager;
    private final WarManager warManager;

    public ClanCommand(ClanManager clanManager, ClanInviteManager inviteManager, MessageConfig msg, EconomyHook economyHook, TerritoryManager territoryManager, WarManager warManager) {
        this.clanManager = clanManager;
        this.inviteManager = inviteManager;
        this.msg = msg;
        this.economyHook = economyHook;
        this.territoryManager = territoryManager;
        this.warManager = warManager;
        this.clanMenu = new ClanMenu();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(msg.get("general.only_players"));
            return true;
        }

        // --- /clan (Abre GUI) ---
        if (args.length == 0) {
            Clan clan = clanManager.getClanByPlayer(player);
            if (clan == null) {
                player.sendMessage(msg.get("clan.no_clan"));
                player.playSound(player.getLocation(), Sound.valueOf(msg.getRaw("general.error_sound")), 1, 1);
                return true;
            }
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1, 1);
            clanMenu.openMenu(player, clan);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        // --- /clan criar ---
        if (subCommand.equals("criar")) {
            if (args.length < 3) {
                player.sendMessage(msg.get("clan.usage_create"));
                return true;
            }
            String tag = args[1];
            String name = args[2];
            if (tag.length() > 4) {
                player.sendMessage(msg.get("clan.tag_too_long"));
                return true;
            }
            Clan newClan = clanManager.createClan(player, tag, name);
            if (newClan != null) {
                player.playSound(player.getLocation(), Sound.valueOf(msg.getRaw("general.success_sound")), 1.0f, 1.0f);
                player.sendMessage(msg.get("clan.created_chat", "{name}", name));
            } else {
                player.sendMessage(msg.get("clan.name_exists"));
                player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 1.0f, 0.5f);
            }
            return true;
        }

        // --- /clan ajuda ---
        if (subCommand.equals("ajuda") || subCommand.equals("help")) {
            player.sendMessage(msg.get("cmd.help"));
            return true;
        }

        // --- /clan convidar ---
        if (subCommand.equals("convidar")) {
            if (args.length < 2) {
                player.sendMessage(msg.get("invite.usage"));
                return true;
            }
            handleInvite(player, args[1]);
            return true;
        }

        // --- /clan aceitar ---
        if (subCommand.equals("aceitar")) {
            handleAccept(player);
            return true;
        }

        // --- /clan recusar ---
        if (subCommand.equals("recusar")) {
            handleRefuse(player);
            return true;
        }

        // --- CHECAGENS DE MEMBRO ---
        Clan clan = clanManager.getClanByPlayer(player);
        if (clan == null) {
            player.sendMessage(msg.get("clan.no_clan"));
            return true;
        }

        // --- /clan depositar ---
        if (subCommand.equals("depositar") || subCommand.equals("doar")) {
            if (!economyHook.isEnabled()) {
                player.sendMessage(msg.get("economy.vault_error"));
                return true;
            }

            if (args.length < 2) {
                player.sendMessage(msg.get("economy.usage"));
                return true;
            }

            double amount;
            try {
                amount = Double.parseDouble(args[1]);
                if (amount <= 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                player.sendMessage(msg.get("economy.invalid_amount"));
                return true;
            }

            if (!economyHook.has(player, amount)) {
                player.sendMessage(msg.get("economy.no_funds"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
                return true;
            }

            economyHook.withdraw(player, amount);
            clan.setBankBalance(clan.getBankBalance() + amount);

            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
            player.sendMessage(msg.get("economy.deposited", "{amount}", economyHook.format(amount)));
            player.sendMessage(msg.get("economy.new_balance", "{balance}", economyHook.format(clan.getBankBalance())));
            return true;
        }

        // --- /clan info ---
        if (subCommand.equals("info")) {
            String leaderName = (clan.getLeaderId() != null) ? Bukkit.getOfflinePlayer(clan.getLeaderId()).getName() : "Ninguém";
            String pvpStatus = clan.isFriendlyFire() ? "<green>LIGADO" : "<green>DESLIGADO";
            String balanceFormatted = economyHook.isEnabled() ? economyHook.format(clan.getBankBalance()) : String.valueOf(clan.getBankBalance());

            player.sendMessage(msg.get("info.header", "{clan}", clan.getName()));
            player.sendMessage(msg.get("info.leader", "{leader}", leaderName != null ? leaderName : "?"));
            player.sendMessage(msg.get("info.stats",
                    "{tier}", clan.getTier().getStylizedName(),
                    "{balance}", balanceFormatted,
                    "{influence}", String.valueOf(clan.getInfluencePoints())
            ));
            player.sendMessage(msg.get("info.members", "{count}", String.valueOf(clan.getMembers().size())));
            player.sendMessage(msg.get("info.pvp_status", "{status}", pvpStatus));
            player.sendMessage(msg.get("info.footer"));
            return true;
        }

        // --- /clan upgrade ---
        if (subCommand.equals("upgrade") || subCommand.equals("upar")) {
            handleUpgrade(player, clan);
            return true;
        }

        // --- /clan territorio ---
        if (subCommand.equals("territorio") || subCommand.equals("claim")) {
            territoryManager.handleChunkAction(player, clan);
            return true;
        }

        // --- /clan confirmarterritorio ---
        if (subCommand.equals("confirmarterritorio")) {
            territoryManager.confirmAction(player);
            return true;
        }

        // --- /clan guerra (CORRIGIDO) ---
        if (subCommand.equals("guerra") || subCommand.equals("war")) {
            Chunk chunk = player.getLocation().getChunk();
            Clan targetClan = clanManager.getClanByChunk(chunk);
            Clan attackerClan = clanManager.getClanByPlayer(player);

            // 1. Apenas Oficiais e Líderes podem declarar guerra
            if (attackerClan.getRole(player.getUniqueId()) == ClanRole.MEMBER) {
                // Reaproveitando a mensagem "Apenas oficiais..." do invite
                player.sendMessage(msg.get("invite.must_be_official"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
                return true;
            }

            if (targetClan == null) {
                player.sendMessage(msg.get("war.not_in_territory"));
                return true;
            }

            if (targetClan.equals(attackerClan)) {
                player.sendMessage(msg.get("war.own_territory"));
                return true;
            }

            if (warManager.isAtWar(targetClan)) {
                player.sendMessage(msg.get("war.already_at_war"));
                return true;
            }

            long membersOnline = targetClan.getMembers().keySet().stream()
                    .filter(uuid -> Bukkit.getPlayer(uuid) != null)
                    .count();

            int minRequired = warManager.getMinPlayersToStartWar();

            if (membersOnline < minRequired) {
                player.sendMessage(msg.get("war.not_enough_online", "{count}", String.valueOf(minRequired)));
                return true;
            }

            warManager.startWar(targetClan);

            Bukkit.broadcast(msg.get("war.started_broadcast",
                    "{defender}", targetClan.getName(),
                    "{attacker}", (attackerClan != null ? attackerClan.getName() : "Invasores"),
                    "{x}", String.valueOf(chunk.getX() * 16),
                    "{z}", String.valueOf(chunk.getZ() * 16)
            ));

            player.getWorld().playSound(player.getLocation(), Sound.EVENT_RAID_HORN, 50, 1);
            return true;
        }

        // --- /clan pvp ---
        if (subCommand.equals("pvp")) {
            if (clan.getRole(player.getUniqueId()) != ClanRole.LEADER) {
                player.sendMessage(msg.get("pvp.leader_only"));
                return true;
            }
            clan.setFriendlyFire(!clan.isFriendlyFire());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1, 1);
            if (clan.isFriendlyFire()) {
                player.sendMessage(msg.get("pvp.toggle_on"));
            } else {
                player.sendMessage(msg.get("pvp.toggle_off"));
            }
            return true;
        }

        // --- /clan sair ---
        if (subCommand.equals("sair")) {
            if (clan.getMembers().size() == 1) {
                clanManager.disbandClan(clan);
                player.sendMessage(msg.get("cmd.leave_disband"));
                player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.5f, 0.5f);
                return true;
            }

            if (clan.getRole(player.getUniqueId()) == ClanRole.LEADER) {
                player.sendMessage(msg.get("cmd.leave_leader"));
            } else {
                clan.removeMember(player.getUniqueId());
                player.sendMessage(msg.get("cmd.leave_success"));
                player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_BREAK, 1, 2);
            }
            return true;
        }

        // --- GESTÃO DE MEMBROS ---
        if (args.length < 2) {
            if (subCommand.equals("promover") || subCommand.equals("rebaixar") || subCommand.equals("expulsar")) {
                player.sendMessage(msg.get("general.prefix").append(mm.deserialize("<red>Uso: /clan " + subCommand + " <jogador>")));
                return true;
            }
            player.sendMessage(msg.get("cmd.help"));
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        if (!clan.getMembers().containsKey(target.getUniqueId())) {
            player.sendMessage(msg.get("cmd.target_not_in_clan"));
            return true;
        }

        if (subCommand.equals("promover")) {
            handleMemberAction(player, clan, target, "promover");
        } else if (subCommand.equals("rebaixar")) {
            handleMemberAction(player, clan, target, "rebaixar");
        } else if (subCommand.equals("expulsar")) {
            handleMemberAction(player, clan, target, "expulsar");
        } else {
            player.sendMessage(msg.get("cmd.help"));
        }

        return true;
    }

    // --- MÉTODOS AUXILIARES (IGUAIS) ---
    private void handleInvite(Player player, String targetName) {
        Clan clan = clanManager.getClanByPlayer(player);
        ClanRole role = clan.getRole(player.getUniqueId());
        if (role == ClanRole.MEMBER) {
            player.sendMessage(msg.get("invite.must_be_official"));
            return;
        }
        Player target = Bukkit.getPlayer(targetName);
        if (target == null) {
            player.sendMessage(msg.get("invite.player_not_found"));
            return;
        }
        if (clanManager.getClanByPlayer(target) != null) {
            player.sendMessage(msg.get("invite.player_has_clan"));
            return;
        }
        if (target.equals(player)) {
            player.sendMessage(msg.get("invite.self_invite"));
            return;
        }
        inviteManager.createInvite(target.getUniqueId(), clan.getTag());
        player.sendMessage(msg.get("invite.sent", "{player}", target.getName()));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
        target.playSound(target.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1);
        target.sendMessage(msg.get("invite.received_chat", "{clan}", clan.getName()));
        target.sendMessage(msg.get("invite.buttons"));
    }

    private void handleAccept(Player player) {
        if (!inviteManager.hasInvite(player.getUniqueId())) {
            player.sendMessage(msg.get("invite.no_pending"));
            return;
        }
        String tag = inviteManager.getInviteClanTag(player.getUniqueId());
        Clan targetClan = null;
        for (Clan c : clanManager.getAllClans()) {
            if (c.getTag().equalsIgnoreCase(tag)) {
                targetClan = c;
                break;
            }
        }
        if (targetClan == null) {
            player.sendMessage(msg.get("invite.clan_deleted"));
            inviteManager.removeInvite(player.getUniqueId());
            return;
        }
        if (clanManager.getClanByPlayer(player) != null) {
            player.sendMessage(msg.get("clan.already_has_clan"));
            inviteManager.removeInvite(player.getUniqueId());
            return;
        }
        targetClan.addMember(player.getUniqueId(), ClanRole.MEMBER);
        inviteManager.removeInvite(player.getUniqueId());
        player.playSound(player.getLocation(), Sound.valueOf(msg.getRaw("general.success_sound")), 1, 1);
        player.sendMessage(msg.get("invite.accepted_self", "{clan}", targetClan.getName()));
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (targetClan.getMembers().containsKey(p.getUniqueId())) {
                p.sendMessage(msg.get("invite.accepted_broadcast", "{player}", player.getName()));
            }
        }
    }

    private void handleRefuse(Player player) {
        if (!inviteManager.hasInvite(player.getUniqueId())) {
            player.sendMessage(msg.get("invite.no_pending"));
            return;
        }
        inviteManager.removeInvite(player.getUniqueId());
        player.sendMessage(msg.get("invite.refused"));
    }

    private void handleUpgrade(Player player, Clan clan) {
        if (!clan.getRole(player.getUniqueId()).equals(ClanRole.LEADER)) {
            player.sendMessage(msg.get("pvp.leader_only"));
            return;
        }
        ClanTier current = clan.getTier();
        ClanTier next = current.getNextTier();
        if (next != null) {
            if (clan.getBankBalance() < current.getUpgradeCost()) {
                player.sendMessage(msg.get("territory.no_money", "{cost}", String.valueOf(current.getUpgradeCost())));
                return;
            }
            if (clan.getInfluencePoints() < current.getUpgradeInfluence()) {
                player.sendMessage(msg.get("territory.no_influence", "{cost}", String.valueOf(current.getUpgradeInfluence())));
                return;
            }
            if (current.getUpgradeItem() != null) {
                if(!player.getInventory().contains(current.getUpgradeItem())) {
                    player.sendMessage(msg.get("upgrade.missing_item", "{item}", current.getUpgradeItem().name()));
                    return;
                }
                player.getInventory().remove(new ItemStack(current.getUpgradeItem(), 1));
            }
            clan.setBankBalance(clan.getBankBalance() - current.getUpgradeCost());
            clan.setInfluencePoints(clan.getInfluencePoints() - current.getUpgradeInfluence());
            clan.setTier(next);
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
            Bukkit.broadcast(msg.get("upgrade.success_broadcast", "{clan}", clan.getName(), "{tier}", next.getStylizedName()));
        } else {
            player.sendMessage(msg.get("upgrade.max_level"));
        }
    }

    private void handleMemberAction(Player admin, Clan clan, OfflinePlayer target, String action) {
        UUID targetId = target.getUniqueId();
        ClanRole adminRole = clan.getRole(admin.getUniqueId());
        ClanRole targetRole = clan.getRole(targetId);
        if (admin.getUniqueId().equals(targetId)) {
            admin.sendMessage(msg.get("general.no_permission"));
            return;
        }
        if (!adminRole.canManage(targetRole)) {
            admin.sendMessage(msg.get("general.no_permission"));
            return;
        }
        switch (action) {
            case "promover":
                if (targetRole == ClanRole.MEMBER) {
                    clan.addMember(targetId, ClanRole.OFFICER);
                    admin.sendMessage(msg.get("general.prefix").append(mm.deserialize("<green>Membro promovido!")));
                    notifyTarget(target, "promoted", "Oficial");
                } else {
                    admin.sendMessage(msg.get("general.prefix").append(mm.deserialize("<yellow>Já está no posto máximo.")));
                }
                break;
            case "rebaixar":
                if (targetRole == ClanRole.OFFICER) {
                    clan.addMember(targetId, ClanRole.MEMBER);
                    admin.sendMessage(msg.get("general.prefix").append(mm.deserialize("<yellow>Membro rebaixado.")));
                    notifyTarget(target, "demoted", "Membro");
                } else {
                    admin.sendMessage(msg.get("general.prefix").append(mm.deserialize("<yellow>Já é Membro.")));
                }
                break;
            case "expulsar":
                clan.removeMember(targetId);
                admin.sendMessage(msg.get("general.prefix").append(mm.deserialize("<red>Membro expulso.")));
                notifyTarget(target, "kicked", clan.getName());
                break;
        }
    }

    private void notifyTarget(OfflinePlayer target, String type, String value) {
        if (target.isOnline()) {
            Player p = target.getPlayer();
            if (p != null) {
                if (type.equals("promoted")) {
                    p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 2);
                    p.showTitle(Title.title(msg.get("notification.promoted_title"), msg.get("notification.promoted_subtitle", "{role}", value)));
                    p.sendMessage(msg.get("notification.promoted_chat", "{role}", value));
                } else if (type.equals("demoted")) {
                    p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.5f, 2);
                    p.showTitle(Title.title(msg.get("notification.demoted_title"), msg.get("notification.demoted_subtitle", "{role}", value)));
                    p.sendMessage(msg.get("notification.demoted_chat", "{role}", value));
                } else if (type.equals("kicked")) {
                    p.playSound(p.getLocation(), Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, 1, 1);
                    p.showTitle(Title.title(msg.get("notification.kicked_title"), msg.get("notification.kicked_subtitle")));
                    p.sendMessage(msg.get("notification.kicked_chat", "{clan}", value));
                }
            }
        }
    }
}