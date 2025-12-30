package br.com.sunshade.clans;

import br.com.sunshade.clans.command.ClanAdminCommand;
import br.com.sunshade.clans.command.ClanCommand;
import br.com.sunshade.clans.config.MessageConfig;
import br.com.sunshade.clans.hook.ClanPlaceholderExpansion;
import br.com.sunshade.clans.hook.EconomyHook;
import br.com.sunshade.clans.listener.*;
import br.com.sunshade.clans.manager.ClanInviteManager;
import br.com.sunshade.clans.manager.ClanManager;
import br.com.sunshade.clans.manager.TerritoryManager;
import br.com.sunshade.clans.manager.WarManager;
import br.com.sunshade.clans.storage.SQLManager;
import br.com.sunshade.clans.task.TerritoryTask;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class SunShadeClans extends JavaPlugin {

    private ClanManager clanManager;
    private TerritoryManager territoryManager;
    private WarManager warManager;
    private SQLManager sqlManager;
    private ClanInviteManager inviteManager;
    private MessageConfig messageConfig;
    private EconomyHook economyHook;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.messageConfig = new MessageConfig(this);

        this.clanManager = new ClanManager();
        this.inviteManager = new ClanInviteManager();
        this.warManager = new WarManager();

        this.economyHook = new EconomyHook(this);
        if (!economyHook.isEnabled()) {
            getLogger().warning("Vault nao encontrado! Economia desativada.");
        }

        try {
            this.sqlManager = new SQLManager(this);
            this.clanManager.setSQLManager(this.sqlManager);
        } catch (Exception e) {
            getLogger().severe("ERRO CRITICO: Banco de Dados Falhou. Desligando plugin.");
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.territoryManager = new TerritoryManager(clanManager, messageConfig);
        this.territoryManager.setSQLManager(this.sqlManager);

        if (getCommand("clan") != null) {
            getCommand("clan").setExecutor(new ClanCommand(clanManager, inviteManager, messageConfig, economyHook, territoryManager, warManager));
        }

        if (getCommand("clanadmin") != null) {
            getCommand("clanadmin").setExecutor(new ClanAdminCommand(clanManager, warManager, messageConfig));
        }

        getServer().getPluginManager().registerEvents(new NexusListener(clanManager, messageConfig), this);
        getServer().getPluginManager().registerEvents(new TaxListener(clanManager), this);
        getServer().getPluginManager().registerEvents(new PvPListener(clanManager, messageConfig), this);

        ChatInputListener chatListener = new ChatInputListener(this);
        getServer().getPluginManager().registerEvents(chatListener, this);

        // --- REGISTRO ATUALIZADO DO MENU LISTENER ---
        getServer().getPluginManager().registerEvents(new ClanMenuListener(this, territoryManager, messageConfig, chatListener, clanManager), this);
        // --------------------------------------------

        getServer().getPluginManager().registerEvents(new ProtectionListener(this, clanManager, warManager, messageConfig), this);
        getServer().getPluginManager().registerEvents(new TerritoryListener(clanManager), this);

        if (Bukkit.getPluginManager().isPluginEnabled("GriefPrevention")) {
            getServer().getPluginManager().registerEvents(new GriefPreventionListener(this, clanManager, messageConfig), this);
        }

        new TerritoryTask(clanManager).runTaskTimer(this, 0L, 15L);

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new ClanPlaceholderExpansion(this, clanManager).register();
        }

        getLogger().info("SunShadeClans carregado! Sistema de Patentes Visual Ativo.");
    }

    @Override
    public void onDisable() {
        if (clanManager != null) clanManager.saveAll();
        if (sqlManager != null) sqlManager.close();
        getLogger().info("SunShadeClans desligado.");
    }
}