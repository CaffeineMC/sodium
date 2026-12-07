package net.caffeinemc.mods.sodium.client.render.chunk.translucent_sorting;

import net.caffeinemc.mods.sodium.client.render.chunk.DeferMode;

public enum SortBehavior {
    OFF("OFF", "Off", SortMode.NONE),
    STATIC("S", "Static", SortMode.STATIC),
    DYNAMIC_DEFER_ALWAYS("DF", "Always Defer", PriorityMode.NONE, DeferMode.ALWAYS),
    DYNAMIC_DEFER_NEARBY_ONE_FRAME("N1", "Defer Nearby 1 Frame", PriorityMode.NEARBY, DeferMode.ONE_FRAME),
    DYNAMIC_DEFER_NEARBY_ZERO_FRAMES("N0", "Defer Nearby Zero Frames", PriorityMode.NEARBY, DeferMode.ZERO_FRAMES),
    DYNAMIC_DEFER_ALL_ONE_FRAME("A1", "Defer All 1 Frame", PriorityMode.ALL, DeferMode.ONE_FRAME),
    DYNAMIC_DEFER_ALL_ZERO_FRAMES("A0", "Defer All Zero Frames", PriorityMode.ALL, DeferMode.ZERO_FRAMES);

    private final String shortName;
    private final String longName;
    private final SortBehavior.SortMode sortMode;
    private final SortBehavior.PriorityMode priorityMode;
    private final DeferMode deferMode;

    SortBehavior(String shortName, String longName, SortBehavior.SortMode sortMode, SortBehavior.PriorityMode priorityMode,
            DeferMode deferMode) {
        this.shortName = shortName;
        this.longName = longName;
        this.sortMode = sortMode;
        this.priorityMode = priorityMode;
        this.deferMode = deferMode;
    }

    SortBehavior(String shortName,String longName, SortBehavior.SortMode sortMode) {
        this(shortName, longName, sortMode, null, null);
    }

    SortBehavior(String shortName, String longName, SortBehavior.PriorityMode priorityMode, DeferMode deferMode) {
        this(shortName, longName, SortMode.DYNAMIC, priorityMode, deferMode);
    }

    public String getShortName() {
        return this.shortName;
    }

    public String getLongName() {
        return this.longName;
    }

    public SortBehavior.SortMode getSortMode() {
        return this.sortMode;
    }

    public SortBehavior.PriorityMode getPriorityMode() {
        return this.priorityMode;
    }

    public DeferMode getDeferMode() {
        return this.deferMode;
    }

    public enum SortMode {
        NONE, STATIC, DYNAMIC
    }

    public enum PriorityMode {
        NONE, NEARBY, ALL
    }
}
