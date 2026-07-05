package de.liebki.soccer.skin;

import de.liebki.soccer.Config;
import de.liebki.soccer.Soccer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SkullSkin
{
    private static final Pattern TEXTURE_PATTERN;
    private final String url;
    private final String name;
    private final String id;
    private final String blockMsg;
    private final String permission;
    
    public SkullSkin(final String id, String url, final String name, final String blockMsg, final String permission) {
        if (url == null) {
            url = "";
        }

        final String resolved = url.trim();
        final Matcher m = SkullSkin.TEXTURE_PATTERN.matcher(resolved);

        if (m.matches()) {
            final String core = m.group(1);
            this.url = "http://textures.minecraft.net/texture/" + core;
        }
        else if (resolved.startsWith("http://") || resolved.startsWith("https://")) {
            this.url = resolved;
        }
        else {
            this.url = "";
        }

        this.id = id;
        this.name = name;

        this.blockMsg = blockMsg;
        this.permission = permission;
    }
    
    public ItemStack getItem() {
        final ItemStack skull = getSkullByUrl(this.url);
        final ItemMeta meta = skull.getItemMeta();

        if (meta == null) {
            return skull;
        }

        if (this.name != null && !this.name.isEmpty()) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', this.name));
        }
        else {
            meta.setDisplayName(Config.BALL_NAME);
        }
        final List<String> existing = meta.hasLore() ? new ArrayList<String>(meta.getLore()) : new ArrayList<String>();
        for (final String line : Config.BALL_LORE) {
            existing.add(ChatColor.translateAlternateColorCodes('&', line));
        }

        meta.setLore((List)existing);
        final PersistentDataContainer container = meta.getPersistentDataContainer();

        container.set(Soccer.getBallKey(), PersistentDataType.STRING, this.id);
        container.set(Soccer.getBallRandomKey(), PersistentDataType.LONG, System.currentTimeMillis() + (long)(Math.random() * 1000000.0));

        skull.setItemMeta(meta);
        return skull;
    }
    
    public static SkullSkin getSkin(final ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }

        final ItemMeta meta = item.getItemMeta();
        final PersistentDataContainer dataContainer = meta.getPersistentDataContainer();

        final String id = (String)dataContainer.get(Soccer.getBallKey(), PersistentDataType.STRING);
        if (id == null) {
            return null;
        }

        if (Soccer.getSkullsContainer().containsId(id)) {
            return Soccer.getSkullsContainer().getSkull(id);
        }

        if (meta instanceof final SkullMeta skullMeta) {
            try {
                final PlayerProfile profile = skullMeta.getOwnerProfile();
                if (profile != null) {
                    final PlayerTextures textures = profile.getTextures();
                    final URL skinUrl = textures.getSkin();

                    if (skinUrl != null) {
                        final String urlString = skinUrl.toString();
                        final String displayName = meta.hasDisplayName() ? meta.getDisplayName() : Config.BALL_NAME;
                        return new SkullSkin(id, urlString, displayName, "", "");
                    }
                }
            }
            catch (final Exception ex) {}
        }
        return Soccer.getSkullsContainer().getSkull(Config.DEFAULT_SKULLSKIN);
    }
    
    private static ItemStack getSkullByUrl(final String url) {
        final ItemStack skull = new ItemStack(Material.PLAYER_HEAD, 1);
        final SkullMeta skullMeta = (SkullMeta)skull.getItemMeta();

        final PlayerProfile profile = Bukkit.createPlayerProfile(UUID.randomUUID());
        final PlayerTextures textures = profile.getTextures();

        try {
            if (url != null && !url.isEmpty()) {
                textures.setSkin(new URL(url));
            }
        }
        catch (final MalformedURLException e) {
            Soccer.getInstance().getLogger().warning("Malformed skull URL: " + url);
        }

        profile.setTextures(textures);
        if (skullMeta != null) {
            skullMeta.setOwnerProfile(profile);
            skull.setItemMeta((ItemMeta)skullMeta);
        }
        return skull;
    }
    
    public boolean hasPermission(final Player player) {
        return this.permission == null || this.permission.isEmpty() || player.hasPermission(this.permission);
    }
    
    public String getBlockMsg() {
        return (this.blockMsg != null && !this.blockMsg.isEmpty()) ? ChatColor.translateAlternateColorCodes('&', this.blockMsg) : (String.valueOf(ChatColor.RED) + "You don't have access to this skin!");
    }
    
    public String getId() {
        return this.id;
    }
    
    public String getName() {
        return this.name;
    }

    public static ItemStack createDecorativeHead(final String url, final String displayName) {
        final ItemStack skull = getSkullByUrl(url);
        final ItemMeta meta = skull.getItemMeta();

        if (meta != null && displayName != null && !displayName.isEmpty()) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', displayName));
            skull.setItemMeta(meta);
        }
        
        return skull;
    }
    
    static {
        TEXTURE_PATTERN = Pattern.compile("^(?:https?://textures\\.minecraft\\.net/texture/)?([a-zA-Z0-9]+)$");
    }
}
