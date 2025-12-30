package br.com.sunshade.clans.config;

import br.com.sunshade.clans.SunShadeClans;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.List;
import java.util.stream.Collectors;

public class MessageConfig {

    private final SunShadeClans plugin;
    private FileConfiguration config;
    private File file;

    public MessageConfig(SunShadeClans plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        config = YamlConfiguration.loadConfiguration(file);
    }

    public net.kyori.adventure.text.Component get(String path) {
        String found = config.getString(path);
        if (found == null) return net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<red>Mensagem não encontrada: " + path);
        return net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(found);
    }

    // Sobrecarga para suportar placeholders simples
    public net.kyori.adventure.text.Component get(String path, String... placeholders) {
        String found = config.getString(path);
        if (found == null) return net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<red>Mensagem não encontrada: " + path);

        for (int i = 0; i < placeholders.length; i += 2) {
            if (i + 1 < placeholders.length) {
                found = found.replace(placeholders[i], placeholders[i+1]);
            }
        }
        return net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(found);
    }

    public String getRaw(String path) {
        return config.getString(path, path);
    }
}