package de.liebki.soccer.game;

import org.bukkit.Location;

public class GoalSelectionSession {
    private final String gameName;
    private final int goalIndex;
    private Location first;
    private Location second;

    public GoalSelectionSession(final String gameName, final int goalIndex) {
        this.gameName = gameName;
        this.goalIndex = goalIndex;
    }

    public String getGameName() {
        return this.gameName;
    }

    public int getGoalIndex() {
        return this.goalIndex;
    }

    public Location getFirst() {
        return this.first;
    }

    public void setFirst(final Location first) {
        this.first = first;
    }

    public Location getSecond() {
        return this.second;
    }

    public void setSecond(final Location second) {
        this.second = second;
    }

    public boolean isComplete() {
        return this.first != null && this.second != null;
    }
}

