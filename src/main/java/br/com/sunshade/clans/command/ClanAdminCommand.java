package br.com.sunshade.clans.command;

import br.com.sunshade.clans.config.MessageConfig;
import br.com.sunshade.clans.manager.ClanManager;
import br.com.sunshade.clans.manager.WarManager;
import br.com.sunshade.clans.model.Clan;
import br.com.sunshade.clans.model.ClanTier;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

public class ClanAdminCommand implements CommandExecutor {

    private final ClanManager clanManager;
    private final WarManager warManager;
    private final MessageConfig msg;

    public ClanAdminCommand(ClanManager clanManager, WarManager warManager, MessageConfig msg) {
        this.clanManager = clanManager;
        this.warManager = warManager;
        this.msg = msg;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("sunshadeclans.admin")) {
            sender.sendMessage(msg.get("general.no_permission"));
            return true;
        }

        // Mínimo de 2 argumentos para qualquer comando (comando + valor/tag)
        if (args.length < 2) {
            sender.sendMessage(msg.get("admin.help"));
            return true;
        }

        String subCommand = args[0].toLowerCase();

        // --- /clanadmin setwarmin <Valor> (Usa 2 argumentos) ---
        if (subCommand.equals("setwarmin")) {
            try {
                int amount = Integer.parseInt(args[1]);
                if (amount < 1) amount = 1;

                warManager.setMinPlayersToStartWar(amount);
                sender.sendMessage(msg.get("admin.war_min_set", "{amount}", String.valueOf(amount)));
            } catch (NumberFormatException e) {
                sender.sendMessage("§cNúmero inválido.");
            }
            return true;
        }

        // --- /clanadmin delete <tag> (Usa 2 argumentos) ---
        if (subCommand.equals("delete") || subCommand.equals("deletar")) {
            String targetTag = args[1];
            Clan target = clanManager.getClanByTag(targetTag);
            if (target == null) target = clanManager.getClanByName(targetTag);

            if (target == null) {
                sender.sendMessage(msg.get("admin.not_found", "{clan}", targetTag));
                return true;
            }

            clanManager.disbandClan(target);
            sender.sendMessage(msg.get("admin.clan_deleted", "{clan}", target.getName()));
            return true;
        }

        // --- COMANDOS QUE EXIGEM 3 ARGUMENTOS (Subcomando + Clan + Valor) ---
        if (args.length < 3) {
            sender.sendMessage(msg.get("admin.help"));
            return true;
        }

        String clanName = args[1];
        Clan clan = clanManager.getClanByTag(clanName);
        if (clan == null) clan = clanManager.getClanByName(clanName);

        if (clan == null) {
            sender.sendMessage(msg.get("admin.not_found", "{clan}", clanName));
            return true;
        }

        if (subCommand.equals("settier")) {
            try {
                ClanTier tier = ClanTier.valueOf(args[2].toUpperCase());
                clan.setTier(tier);
                sender.sendMessage(msg.get("admin.updated", "{clan}", clan.getName()));
            } catch (IllegalArgumentException e) {
                sender.sendMessage("§cTier invalido (Use: BANDO, GUILDA, ORDEM, IMPERIO).");
            }
            return true;
        }

        if (subCommand.equals("setbalance")) {
            try {
                double amount = Double.parseDouble(args[2]);
                clan.setBankBalance(amount);
                sender.sendMessage(msg.get("admin.updated", "{clan}", clan.getName()));
            } catch (NumberFormatException e) {
                sender.sendMessage("§cNumero invalido.");
            }
            return true;
        }

        if (subCommand.equals("setinfluence")) {
            try {
                int amount = Integer.parseInt(args[2]);
                clan.setInfluencePoints(amount);
                sender.sendMessage(msg.get("admin.updated", "{clan}", clan.getName()));
            } catch (NumberFormatException e) {
                sender.sendMessage("§cNumero invalido.");
            }
            return true;
        }

        sender.sendMessage(msg.get("admin.help"));
        return true;
    }
}