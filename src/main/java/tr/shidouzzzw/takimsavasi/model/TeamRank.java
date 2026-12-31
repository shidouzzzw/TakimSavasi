package tr.shidouzzzw.takimsavasi.model;

import tr.shidouzzzw.takimsavasi.util.Text;

public class TeamRank {
    private final String id;
    private final String displayName;
    private final String prefix;
    private final int priority;
    private final boolean canGather;
    private final boolean canManageRanks;

    public TeamRank(String id, String displayName, String prefix, int priority, boolean canGather, boolean canManageRanks) {
        this.id = id;
        this.displayName = displayName;
        this.prefix = prefix == null ? "" : prefix;
        this.priority = priority;
        this.canGather = canGather;
        this.canManageRanks = canManageRanks;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getColoredName() {
        return Text.color(displayName);
    }

    public String getPrefix() {
        return prefix;
    }

    public String getColoredPrefix() {
        return Text.color(prefix);
    }

    public int getPriority() {
        return priority;
    }

    public boolean canGather() {
        return canGather;
    }

    public boolean canManageRanks() {
        return canManageRanks;
    }
}
