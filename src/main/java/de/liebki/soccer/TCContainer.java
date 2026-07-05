package de.liebki.soccer;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TCContainer
{
    private final Map<Player, ThrowController> controllers;
    
    public TCContainer() {
        this.controllers = new HashMap<Player, ThrowController>();
    }
    
    public void addController(final ThrowController controller, final Player player) {
        this.controllers.put(player, controller);
    }
    
    public ThrowController getController(final Player player) {
        return this.controllers.get(player);
    }
    
    public void removeController(final Player player) {
        final ThrowController controller = this.controllers.get(player);
        if (controller == null) {
            return;
        }
        
        controller.kill();
        this.controllers.remove(player);
    }

    public List<ThrowController> getAllControllers() {
        return List.copyOf(this.controllers.values());
    }
}
