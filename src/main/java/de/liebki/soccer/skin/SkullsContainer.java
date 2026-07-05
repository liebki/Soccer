package de.liebki.soccer.skin;

import de.liebki.soccer.Config;
import de.liebki.soccer.Soccer;
import org.bukkit.configuration.MemorySection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class SkullsContainer
{
    private final Map<String,SkullSkin> nameUrlPair;

    public SkullsContainer() {
        this.nameUrlPair = new HashMap<String, SkullSkin>();
    }
    
    public void parseSkulls() {
        this.nameUrlPair.clear();
        final YamlConfiguration yamlConfiguration = YamlConfiguration.loadConfiguration(new File(Soccer.getInstance().getDataFolder(), "skins.yml"));
        
        final Set<String> idSet = yamlConfiguration.getKeys(false);
        for (final String id : idSet) {
            if (id.equalsIgnoreCase("menu")) {
                continue;
            }

            final MemorySection skinSection = (MemorySection)yamlConfiguration.get(id);
            final String name = skinSection.getString("name");

            final String url = skinSection.getString("url");
            final String perm = skinSection.getString("perm");
            
            final String bm = skinSection.getString("lock_msg");
            this.nameUrlPair.put(id, new SkullSkin(id, url, name, bm, perm));
        }
    }
    
    public Set<String> getALlSkinId() {
        return this.nameUrlPair.keySet();
    }
    
    public boolean containsId(final String id) {
        return this.nameUrlPair.containsKey(id);
    }
    
    public SkullSkin getSkull(final String id) {
        SkullSkin skull = this.nameUrlPair.get(id);
        if (skull == null) {
            skull = this.getSkull(Config.DEFAULT_SKULLSKIN);
        }
        return skull;
    }
}
