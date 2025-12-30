package br.com.sunshade.clans.hook;

import br.com.sunshade.clans.SunShadeClans;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public class EconomyHook {

    private final SunShadeClans plugin;
    private Economy economy = null;

    public EconomyHook(SunShadeClans plugin) {
        this.plugin = plugin;
        setupEconomy();
    }

    private boolean setupEconomy() {
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economy = rsp.getProvider();
        return economy != null;
    }

    public boolean isEnabled() {
        return economy != null;
    }

    public boolean has(Player player, double amount) {
        if (!isEnabled()) return false;
        return economy.has(player, amount);
    }

    public void withdraw(Player player, double amount) {
        if (!isEnabled()) return;
        economy.withdrawPlayer(player, amount);
    }

    public void deposit(Player player, double amount) {
        if (!isEnabled()) return;
        economy.depositPlayer(player, amount);
    }

    public String format(double amount) {
        if (!isEnabled()) return String.format("%.2f", amount);
        return economy.format(amount);
    }
}