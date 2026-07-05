package de.liebki.soccer.skin;

import de.liebki.soccer.Config;
import de.liebki.soccer.Messages;
import de.liebki.soccer.Soccer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SkinChanger implements Listener
{
    private static int ITEMS_PER_PAGE;
    private static ButtonConfig PREV_PAGE_BUTTON;
    private static ButtonConfig NEXT_PAGE_BUTTON;
    private static ButtonConfig CLOSE_BUTTON;
    private static final Map<UUID, Integer> playerPages;
    private static final Map<UUID,SkullSkin> selectedSkin;
    private static final Map<UUID, Map<Integer, Inventory>> playerMenuCache;
    
    public static void loadConfig() {
        final File file = new File(Soccer.getInstance().getDataFolder(), "skins.yml");
        try {
            if (!file.exists()) {
                Soccer.getInstance().saveResource("skins.yml", false);
            }

            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
            if (cfg == null) {
                cfg = new YamlConfiguration();
            }

            final InputStream defaultStream = Soccer.getInstance().getResource("skins.yml");
            if (defaultStream != null) {
                final YamlConfiguration defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(defaultStream, StandardCharsets.UTF_8));
                boolean updated = false;
                for (final String key : defaults.getKeys(false)) {
                    if (!cfg.contains(key)) {
                        cfg.set(key, defaults.get(key));
                        updated = true;
                    }
                }
                if (updated) {
                    try {
                        cfg.save(file);
                    }
                    catch (final IOException saveEx) {
                        Soccer.getInstance().getLogger().warning("Failed to update skins.yml: " + saveEx.getMessage());
                    }
                }
            }

            SkinChanger.ITEMS_PER_PAGE = cfg.getInt("menu.items_per_page", 45);
            SkinChanger.PREV_PAGE_BUTTON = new ButtonConfig(cfg.getString("menu.buttons.previous_page.name", "&ePrevious Page"), Material.getMaterial(cfg.getString("menu.buttons.previous_page.material", "ARROW")), cfg.getInt("menu.buttons.previous_page.slot", 45));
            
            SkinChanger.NEXT_PAGE_BUTTON = new ButtonConfig(cfg.getString("menu.buttons.next_page.name", "&eNext Page"), Material.getMaterial(cfg.getString("menu.buttons.next_page.material", "ARROW")), cfg.getInt("menu.buttons.next_page.slot", 53));
            SkinChanger.CLOSE_BUTTON = new ButtonConfig(cfg.getString("menu.buttons.close.name", "&cClose"), Material.getMaterial(cfg.getString("menu.buttons.close.material", "BARRIER")), cfg.getInt("menu.buttons.close.slot", 49));
            
            if (SkinChanger.PREV_PAGE_BUTTON.material == null) {
                SkinChanger.PREV_PAGE_BUTTON.material = Material.ARROW;
            }
            if (SkinChanger.NEXT_PAGE_BUTTON.material == null) {
                SkinChanger.NEXT_PAGE_BUTTON.material = Material.ARROW;
            }
            if (SkinChanger.CLOSE_BUTTON.material == null) {
                SkinChanger.CLOSE_BUTTON.material = Material.BARRIER;
            }
            if (SkinChanger.PREV_PAGE_BUTTON.slot < 0 || SkinChanger.PREV_PAGE_BUTTON.slot >= 54) {
                SkinChanger.PREV_PAGE_BUTTON.slot = 45;
            }
            if (SkinChanger.NEXT_PAGE_BUTTON.slot < 0 || SkinChanger.NEXT_PAGE_BUTTON.slot >= 54) {
                SkinChanger.NEXT_PAGE_BUTTON.slot = 53;
            }
            if (SkinChanger.CLOSE_BUTTON.slot < 0 || SkinChanger.CLOSE_BUTTON.slot >= 54) {
                SkinChanger.CLOSE_BUTTON.slot = 49;
            }
        }

        catch (final Exception e) {
            SkinChanger.ITEMS_PER_PAGE = 45;
            SkinChanger.PREV_PAGE_BUTTON = new ButtonConfig("&ePrevious Page", Material.ARROW, 45);
            SkinChanger.NEXT_PAGE_BUTTON = new ButtonConfig("&eNext Page", Material.ARROW, 53);
            SkinChanger.CLOSE_BUTTON = new ButtonConfig("&cClose", Material.BARRIER, 49);
        }
    }
    
    public static void openMenu(final Player player, final SkullSkin currentSkin) {
        openMenu(player, currentSkin, SkinChanger.playerPages.getOrDefault(player.getUniqueId(), 0));
    }
    
    private static void openMenu(final Player player, final SkullSkin currentSkin, int page) {
        if (page < 0) {
            page = 0;
        }

        final UUID uuid = player.getUniqueId();
        SkinChanger.playerPages.put(uuid, page);

        final Map<Integer, Inventory> cache = SkinChanger.playerMenuCache.computeIfAbsent(uuid, k -> new ConcurrentHashMap());
        final Inventory inv = cache.get(page);

        if (inv != null) {
            player.openInventory(inv);
            return;
        }

        final String title = Messages.get("menu.title", new HashMap<String, String>());
        final String pageFormat = Messages.get("menu.page_format", Map.of("%page%", String.valueOf(page + 1)));
        
        final Inventory newInv = Bukkit.createInventory((InventoryHolder)new SkinMenuHolder(), 54, title + " (" + pageFormat);
        final List<String> skinIds = new ArrayList<String>(Soccer.getSkullsContainer().getALlSkinId());
        
        int startIndex = page * SkinChanger.ITEMS_PER_PAGE;
        int endIndex = Math.min(startIndex + SkinChanger.ITEMS_PER_PAGE, skinIds.size());
        
        final int maxPage = skinIds.isEmpty() ? 0 : ((int)Math.ceil(skinIds.size() / (double)SkinChanger.ITEMS_PER_PAGE) - 1);
        if (page > maxPage && !skinIds.isEmpty()) {
            page = maxPage;
            startIndex = page * SkinChanger.ITEMS_PER_PAGE;
            endIndex = Math.min(startIndex + SkinChanger.ITEMS_PER_PAGE, skinIds.size());
            SkinChanger.playerPages.put(uuid, page);
        }
        
        int slot = 0;
        for (int i = startIndex; i < endIndex; ++i) {
            final String id = skinIds.get(i);
            final SkullSkin skin = Soccer.getSkullsContainer().getSkull(id);
        
            final ItemStack item = skin.getItem();
            if (skin.equals(currentSkin)) {
                setItemName(item, String.valueOf(ChatColor.WHITE) + "> " + stripColors(item) + " <");
                addDescription(item, Messages.get("menu.already_selected", new HashMap<String, String>()));
            }
            else if (!skin.hasPermission(player)) {
                setItemName(item, Messages.get("menu.no_permission", new HashMap<String, String>()) + " " + stripColors(item));
                addDescription(item, Messages.get("menu.no_permission_msg", new HashMap<String, String>()));
            }
            else {
                addDescription(item, Messages.get("menu.can_select", new HashMap<String, String>()));
            }
            newInv.setItem(slot++, item);
        }
        if (page > 0) {
            final ItemStack prevButton = createNavigationItem(SkinChanger.PREV_PAGE_BUTTON.material, SkinChanger.PREV_PAGE_BUTTON.name);
            newInv.setItem(SkinChanger.PREV_PAGE_BUTTON.slot, prevButton);
        }
        if (endIndex < skinIds.size()) {
            final ItemStack nextButton = createNavigationItem(SkinChanger.NEXT_PAGE_BUTTON.material, SkinChanger.NEXT_PAGE_BUTTON.name);
            newInv.setItem(SkinChanger.NEXT_PAGE_BUTTON.slot, nextButton);
        }
        
        final ItemStack closeButton = createNavigationItem(SkinChanger.CLOSE_BUTTON.material, SkinChanger.CLOSE_BUTTON.name);
        newInv.setItem(SkinChanger.CLOSE_BUTTON.slot, closeButton);
        
        cache.put(page, newInv);
        player.openInventory(newInv);
    }
    
    @EventHandler
    public void onClick(final InventoryClickEvent e) {
        final HumanEntity whoClicked = e.getWhoClicked();
        if (!(whoClicked instanceof Player)) {
            return;
        }
        
        final Player p = (Player)whoClicked;
        final Inventory inv = e.getInventory();
        
        if (!(inv.getHolder() instanceof SkinMenuHolder)) {
            return;
        }
        
        e.setCancelled(true);
        final ItemStack clicked = e.getCurrentItem();
        
        if (clicked == null || clicked.getType() == Material.AIR) {
            return;
        }
        
        final int slot = e.getSlot();
        final UUID uuid = p.getUniqueId();
        
        final int currentPage = SkinChanger.playerPages.getOrDefault(uuid, 0);
        if (slot == SkinChanger.PREV_PAGE_BUTTON.slot) {
            SkinChanger.playerPages.put(uuid, currentPage - 1);
            openMenu(p, getSelectedSkin(p), currentPage - 1);
            return;
        }
        
        if (slot == SkinChanger.NEXT_PAGE_BUTTON.slot) {
            SkinChanger.playerPages.put(uuid, currentPage + 1);
            openMenu(p, getSelectedSkin(p), currentPage + 1);
            return;
        }
        
        if (slot == SkinChanger.CLOSE_BUTTON.slot) {
            p.closeInventory();
            return;
        }

        final SkullSkin newSkin = SkullSkin.getSkin(clicked);
        if (newSkin == null) {
            return;
        }
        if (!newSkin.hasPermission(p)) {
            Messages.send(p, "menu.no_permission_msg", new HashMap<String, String>());
            return;
        }
        
        final ItemStack updated = newSkin.getItem();
        final ItemMeta oldMeta = p.getInventory().getItemInMainHand().getItemMeta();
        
        final ItemMeta newMeta = updated.getItemMeta();
        if (oldMeta != null && newMeta != null) {
            final PersistentDataContainer oldData = oldMeta.getPersistentDataContainer();
            final Long token = oldData.get(Soccer.getBallRandomKey(), PersistentDataType.LONG);
            if (token != null) {
                newMeta.getPersistentDataContainer().set(Soccer.getBallRandomKey(), PersistentDataType.LONG, token);
                updated.setItemMeta(newMeta);
            }
        }
        
        p.getInventory().setItemInMainHand(updated);
        SkinChanger.selectedSkin.put(uuid, newSkin);
        
        Messages.send(p, "menu.select_success", Map.of("%skin%", stripColors(clicked)));
        p.closeInventory();
    }
    
    @EventHandler
    public void onClose(final InventoryCloseEvent e) {
        final Inventory inv = e.getInventory();
        if (!(inv.getHolder() instanceof SkinMenuHolder)) {
            return;
        }
    }
    
    @EventHandler
    public void onQuit(final PlayerQuitEvent e) {
        final UUID uuid = e.getPlayer().getUniqueId();
        SkinChanger.playerPages.remove(uuid);
        
        SkinChanger.selectedSkin.remove(uuid);
        SkinChanger.playerMenuCache.remove(uuid);
    }
    
    private static ItemStack createNavigationItem(final Material material, final String name) {
        final ItemStack item = new ItemStack(material);
        final ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', name));
            item.setItemMeta(meta);
        }
        return item;
    }
    
    private static String stripColors(final ItemStack item) {
        final ItemMeta meta = item.getItemMeta();
        return ChatColor.stripColor((meta != null) ? meta.getDisplayName() : "");
    }
    
    private static void setItemName(final ItemStack item, final String name) {
        final ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', name));
        item.setItemMeta(meta);
    }
    
    private static void addDescription(final ItemStack item, final String description) {
        final ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        
        final List<String> lore = new ArrayList<String>();
        for (final String line : description.split("@n")) {
            lore.add(ChatColor.translateAlternateColorCodes('&', line));
        }
        
        final List<String> existing = meta.hasLore() ? new ArrayList<String>(meta.getLore()) : new ArrayList<String>();
        existing.addAll(lore);
        
        meta.setLore((List)existing);
        item.setItemMeta(meta);
    }
    
    private SkullSkin getSelectedSkin(final Player player) {
        return SkinChanger.selectedSkin.getOrDefault(player.getUniqueId(), Soccer.getSkullsContainer().getSkull(Config.DEFAULT_SKULLSKIN));
    }
    
    static {
        playerPages = new ConcurrentHashMap<UUID, Integer>();
        selectedSkin = new ConcurrentHashMap<UUID, SkullSkin>();
        playerMenuCache = new ConcurrentHashMap<UUID, Map<Integer, Inventory>>();
    }
    
    private static class ButtonConfig
    {
        String name;
        Material material;
        int slot;
        
        ButtonConfig(final String name, final Material material, final int slot) {
            this.name = name;
            this.material = material;
            this.slot = slot;
        }
    }
    
    private static class SkinMenuHolder implements InventoryHolder
    {
        public Inventory getInventory() {
            return null;
        }
    }
}
