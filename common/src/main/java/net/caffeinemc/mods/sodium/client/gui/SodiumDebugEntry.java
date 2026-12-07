package net.caffeinemc.mods.sodium.client.gui;

import net.caffeinemc.mods.sodium.client.SodiumClientMod;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.debug.DebugColumn;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;

/**
 * A debug entry that displays information about Sodium, including the version and other debug strings.
 *
 * It holds a weak reference to the {@link DebugScreenDisplayer} that it was last displayed with. It will skip supplying debug facts if they have already been supplied to the same displayer by another instance of this class that has priority.
 */
public class SodiumDebugEntry implements DebugScreenEntry {
    private static final DebugGroup DEBUG_GROUP = DebugGroup.Builder.titled("Sodium").withPreferredColumn(DebugColumn.Side.RIGHT).build();
    private final boolean verbose;
    private final SodiumDebugEntry givePriorityTo;
    private WeakReference<DebugScreenDisplayer> displayer = null;

    public SodiumDebugEntry(boolean verbose) {
        this.verbose = verbose;
        this.givePriorityTo = null;
    }

    public SodiumDebugEntry(boolean verbose, SodiumDebugEntry givePriorityTo) {
        this.verbose = verbose;
        this.givePriorityTo = givePriorityTo;
    }

    private static ChatFormatting getVersionColor() {
        String version = SodiumClientMod.getVersion();
        ChatFormatting color;

        if (version.contains("-local")) {
            color = ChatFormatting.RED;
        } else if (version.contains("-snapshot")) {
            color = ChatFormatting.LIGHT_PURPLE;
        } else {
            color = ChatFormatting.GREEN;
        }

        return color;
    }

    @Override
    public void display(DebugScreenDisplayer debugScreenDisplayer, @Nullable Level level, @Nullable LevelChunk levelChunk, @Nullable LevelChunk levelChunk2) {
        this.displayer = new WeakReference<>(debugScreenDisplayer);
        if (this.givePriorityTo != null && this.givePriorityTo.alreadyRenderedWith(debugScreenDisplayer)) {
            return;
        }

        debugScreenDisplayer.addFactToGroup(DEBUG_GROUP, "Version", fact -> fact.formattedValue("%s%s", getVersionColor(), SodiumClientMod.getVersion()));

        var renderer = SodiumWorldRenderer.instanceNullable();

        if (renderer != null) {
            renderer.getDebugStrings(this.verbose, (x, i) -> debugScreenDisplayer.addFactToGroup(DEBUG_GROUP, x, i));
        }
    }

    private boolean alreadyRenderedWith(DebugScreenDisplayer debugScreenDisplayer) {
        return this.displayer != null && this.displayer.get() == debugScreenDisplayer;
    }
}
