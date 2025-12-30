package br.com.sunshade.clans.listener;

import br.com.sunshade.clans.SunShadeClans;
import br.com.sunshade.clans.config.MessageConfig;
import br.com.sunshade.clans.gui.ClanMenu;
import br.com.sunshade.clans.gui.ClanTierMenu;
import br.com.sunshade.clans.gui.MemberMenu;
import br.com.sunshade.clans.listener.ChatInputListener.InputType; // Importante
import br.com.sunshade.clans.manager.ClanManager;
import br.com.sunshade.clans.manager.TerritoryManager;
import br.com.sunshade.clans.model.Clan;
import br.com.sunshade.clans.model.ClanRole;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.UUID;

public class ClanMenuListener implements Listener {

    private final SunShadeClans plugin;
    private final TerritoryManager territoryManager;
    private final MessageConfig msg;
    private final ChatInputListener chatListener;
    private final ClanManager clanManager;

    private final ClanMenu mainMenu = new ClanMenu();
    private final ClanTierMenu tierMenu = new ClanTierMenu();
    private final MiniMessage mm = MiniMessage.miniMessage();

    public ClanMenuListener(SunShadeClans plugin, TerritoryManager territoryManager, MessageConfig msg, ChatInputListener chatListener, ClanManager clanManager) {
        this.plugin = plugin;
        this.territoryManager = territoryManager;
        this.msg = msg;
        this.chatListener = chatListener;
        this.clanManager = clanManager;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = event.getView().getTitle();
        ItemStack item = event.getCurrentItem();

        // --- 1. MENU PRINCIPAL ---
        if (title.startsWith("Painel do Clã:")) {
            event.setCancelled(true);
            if (item == null || !item.hasItemMeta()) return;

            Clan clan = clanManager.getClanByPlayer(player);
            if (clan == null) {
                player.closeInventory();
                return;
            }

            Material mat = item.getType();

            // Upgrade (Beacon)
            if (mat == Material.BEACON) {
                tierMenu.open(player, clan);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1, 1);
            }
            // Membros (Livro)
            else if (mat == Material.WRITABLE_BOOK) {
                player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1, 1);
                new MemberMenu(clan).open(player);
            }
            // PvP (Espada/Escudo)
            else if (mat == Material.IRON_SWORD || mat == Material.SHIELD) {
                if (clan.getRole(player.getUniqueId()) == ClanRole.LEADER) {
                    player.performCommand("clan pvp");
                    player.closeInventory();
                } else {
                    player.sendMessage(msg.get("pvp.leader_only"));
                }
            }
            // Convidar (Papel) - RESTAURADO
            else if (mat == Material.PAPER) {
                if (clan.getRole(player.getUniqueId()) == ClanRole.MEMBER) {
                    player.sendMessage(msg.get("invite.must_be_official"));
                    return;
                }
                player.closeInventory();
                chatListener.addPlayer(player.getUniqueId(), InputType.INVITE);

                player.sendMessage(mm.deserialize("<br>"));
                player.sendMessage(mm.deserialize("<gradient:#55ffff:#00aaaa><b>RECRUTAMENTO</b></gradient>"));
                player.sendMessage(mm.deserialize("<gray>Digite no chat o <white>NOME</white> do jogador."));
                player.sendMessage(mm.deserialize("<gray>Ou digite <red>cancelar</red> para sair."));
                player.sendMessage(mm.deserialize("<br>"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
            }
            // Território (Mapa)
            else if (mat == Material.FILLED_MAP) {
                player.closeInventory();
                territoryManager.handleChunkAction(player, clan);
            }
            // Depositar (Ouro) - RESTAURADO
            else if (mat == Material.GOLD_INGOT) {
                player.closeInventory();
                chatListener.addPlayer(player.getUniqueId(), InputType.DEPOSIT);

                player.sendMessage(mm.deserialize("<br>"));
                player.sendMessage(mm.deserialize("<gradient:gold:yellow><b>BANCO DO CLÃ</b></gradient>"));
                player.sendMessage(mm.deserialize("<gray>Digite no chat o <green>VALOR</green> que deseja doar."));
                player.sendMessage(mm.deserialize("<gray>Ou digite <red>cancelar</red> para sair."));
                player.sendMessage(mm.deserialize("<br>"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
            }
        }

        // --- 2. MENU DE TIERS ---
        else if (title.equals("Patentes do Clã")) {
            event.setCancelled(true);
            if (item == null) return;

            if (item.getType() == Material.ARROW) { // Voltar
                Clan clan = clanManager.getClanByPlayer(player);
                if (clan != null) mainMenu.openMenu(player, clan);
                return;
            }

            if (item.getType() == Material.GOLD_BLOCK) {
                player.closeInventory();
                player.performCommand("clan upgrade");
            }
            else if (item.getType() == Material.RED_STAINED_GLASS_PANE) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
                player.sendMessage(mm.deserialize("<red>Você precisa evoluir o nível anterior primeiro."));
            }
        }

        // --- 3. MENU DE MEMBROS ---
        else if (event.getInventory().getHolder() instanceof MemberMenu) {
            event.setCancelled(true);

            // Voltar para o Painel (Flecha)
            if (item != null && item.getType() == Material.ARROW) {
                Clan clan = clanManager.getClanByPlayer(player);
                if (clan != null) mainMenu.openMenu(player, clan);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1, 1);
                return;
            }

            if (item == null || item.getType() != Material.PLAYER_HEAD) return;

            Clan clan = ((MemberMenu) event.getInventory().getHolder()).getClan();
            SkullMeta meta = (SkullMeta) item.getItemMeta();
            OfflinePlayer target = meta.getOwningPlayer();

            if (target == null) return;
            handleMemberManagement(player, clan, target, event.getClick());
        }
    }

    private void handleMemberManagement(Player admin, Clan clan, OfflinePlayer target, ClickType click) {
        UUID targetId = target.getUniqueId();
        ClanRole adminRole = clan.getRole(admin.getUniqueId());
        ClanRole targetRole = clan.getRole(targetId);

        if (admin.getUniqueId().equals(targetId)) return;

        if (!adminRole.canManage(targetRole)) {
            admin.sendMessage(msg.get("general.no_permission"));
            return;
        }

        if (click.isLeftClick()) {
            if (targetRole == ClanRole.MEMBER) {
                clan.addMember(targetId, ClanRole.OFFICER);
                admin.sendMessage(msg.get("general.prefix").append(mm.deserialize("<green>Membro promovido!")));
                notifyTarget(target, "promoted", "Oficial");
            }
        } else if (click.isRightClick()) {
            if (targetRole == ClanRole.OFFICER) {
                clan.addMember(targetId, ClanRole.MEMBER);
                admin.sendMessage(msg.get("general.prefix").append(mm.deserialize("<yellow>Membro rebaixado.")));
                notifyTarget(target, "demoted", "Membro");
            } else if (targetRole == ClanRole.MEMBER) {
                clan.removeMember(targetId);
                admin.sendMessage(msg.get("general.prefix").append(mm.deserialize("<red>Membro expulso.")));
                notifyTarget(target, "kicked", clan.getName());
            }
        }
        new MemberMenu(clan).open(admin);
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