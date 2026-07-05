package de.liebki.soccer.game;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GameSession {
    private final String name;
    private Cuboid goal1;
    private Cuboid goal2;
    private final Set<UUID> team1Players;
    private final Set<UUID> team2Players;
    private int team1Points;
    private int team2Points;

    public GameSession(final String name) {
        this.name = name;
        this.team1Players = ConcurrentHashMap.newKeySet();
        this.team2Players = ConcurrentHashMap.newKeySet();
    }

    public String getName() {
        return this.name;
    }

    public Cuboid getGoal(final int index) {
        if (index == 1) {
            return this.goal1;
        }

        if (index == 2) {
            return this.goal2;
        }

        return null;
    }

    public void setGoal(final int index, final Cuboid goal) {
        if (index == 1) {
            this.goal1 = goal;
        } else if (index == 2) {
            this.goal2 = goal;
        }
    }

    public void removeGoal(final int index) {
        if (index == 1) {
            this.goal1 = null;
        } else if (index == 2) {
            this.goal2 = null;
        }
    }

    public boolean hasBothGoals() {
        return this.goal1 != null && this.goal2 != null;
    }

    public void clearRuntimeState() {
        this.team1Players.clear();
        this.team2Players.clear();

        this.team1Points = 0;
        this.team2Points = 0;
    }

    public void joinTeam(final UUID playerId, final int team) {
        this.team1Players.remove(playerId);
        this.team2Players.remove(playerId);
        
        if (team == 1) {
            this.team1Players.add(playerId);
        } else if (team == 2) {
            this.team2Players.add(playerId);
        }
    }

    public void leave(final UUID playerId) {
        this.team1Players.remove(playerId);
        this.team2Players.remove(playerId);
    }

    public Integer getPlayerTeam(final UUID playerId) {
        if (this.team1Players.contains(playerId)) {
            return 1;
        }
        if (this.team2Players.contains(playerId)) {
            return 2;
        }
        return null;
    }

    public Set<UUID> getTeamPlayers(final int team) {
        if (team == 1) {
            return Set.copyOf(this.team1Players);
        }
        if (team == 2) {
            return Set.copyOf(this.team2Players);
        }
        return Set.of();
    }

    public int getPoints(final int team) {
        if (team == 1) {
            return this.team1Points;
        }
        if (team == 2) {
            return this.team2Points;
        }
        return 0;
    }

    public void addPoint(final int team) {
        if (team == 1) {
            ++this.team1Points;
        } else if (team == 2) {
            ++this.team2Points;
        }
    }
}
