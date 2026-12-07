package net.caffeinemc.mods.sodium.client.render.chunk.translucent_sorting.trigger;

import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.caffeinemc.mods.sodium.client.SodiumClientMod;
import net.caffeinemc.mods.sodium.client.render.chunk.translucent_sorting.SortBehavior;
import net.caffeinemc.mods.sodium.client.render.chunk.translucent_sorting.SortType;
import net.caffeinemc.mods.sodium.client.render.chunk.translucent_sorting.data.*;
import net.minecraft.client.gui.components.debug.DebugFact;
import net.minecraft.core.SectionPos;
import org.joml.Vector3dc;
import org.joml.Vector3fc;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * This class is a central point in translucency sorting. It counts the number
 * of translucent data objects for each sort type and delegates triggering of
 * sections for dynamic sorting to the trigger components.
 * <p>
 * TODO:
 * - investigate why there's a similar number of STA and DYN sections. This might be normal, the counters might be broken or the heuristic is actually wrong.
 *
 * @author douira (the translucent_sorting package)
 */
public class SortTriggering {
    /**
     * To avoid generating a collection of the triggered sections, this callback is
     * used to process the triggered sections directly as they are queried from the
     * normal lists' interval trees. The callback is given the section coordinates,
     * and a boolean indicating if the trigger was a direct trigger.
     */
    private BiConsumer<Long, Boolean> triggerSectionCallback;

    /**
     * The dynamic data being caught up. When a section is rebuilt (initially or
     * later) it might not have the required trigger data registered yet so that it
     * might miss being triggered between being scheduled for rebuild and being
     * integrated. This is solved by catching up the section being integrated with
     * the movement that has happened in the meantime.
     */
    private DynamicData catchupData = null;

    /**
     * The number of triggered sections and normals. The normals are kept in a
     * hashmap to count them, triggered sections are not deduplicated.
     */
    private int gfniTriggerCount = 0;
    private int directTriggerCount = 0;
    private final ObjectOpenHashSet<Vector3fc> triggeredNormals = new ObjectOpenHashSet<>();
    private int triggeredNormalCount = 0;

    /**
     * A map of the number of times each sort type is currently in use.
     */
    private final int[] sortTypeCounters = new int[SortType.values().length];

    private final GFNITriggers gfni = new GFNITriggers();
    private final DirectTriggers direct = new DirectTriggers();

    interface SectionTriggers<T extends DynamicData> {
        void processTriggers(SortTriggering ts, CameraMovement movement);

        void removeSection(long sectionPos, TranslucentData data);
    }

    /**
     * Triggers the sections that the given camera movement crosses face planes of.
     *
     * @param triggerSectionCallback called for each section that is triggered
     * @param movement               the camera movement to trigger for
     */
    public void triggerSections(BiConsumer<Long, Boolean> triggerSectionCallback, CameraMovement movement) {
        this.triggeredNormals.clear();
        this.triggerSectionCallback = triggerSectionCallback;
        var oldGfniTriggerCount = this.gfniTriggerCount;
        var oldDirectTriggerCount = this.directTriggerCount;
        this.gfniTriggerCount = 0;
        this.directTriggerCount = 0;

        this.gfni.processTriggers(this, movement);
        this.direct.processTriggers(this, movement);

        if (this.gfniTriggerCount > 0 || this.directTriggerCount > 0) {
            this.triggeredNormalCount = this.triggeredNormals.size();
        } else {
            this.gfniTriggerCount = oldGfniTriggerCount;
            this.directTriggerCount = oldDirectTriggerCount;
        }

        this.triggerSectionCallback = null;
    }

    private boolean isCatchingUp() {
        return this.catchupData != null;
    }

    void triggerSectionGFNI(long sectionPos, Vector3fc normal) {
        if (this.isCatchingUp()) {
            this.triggerSectionCatchup(sectionPos, false);
            return;
        }

        this.triggeredNormals.add(normal);
        this.triggerSectionCallback.accept(sectionPos, false);
        this.gfniTriggerCount++;
    }

    void triggerSectionDirect(SectionPos sectionPos) {
        if (this.isCatchingUp()) {
            this.triggerSectionCatchup(sectionPos.asLong(), true);
            return;
        }

        this.triggerSectionCallback.accept(sectionPos.asLong(), true);
        this.directTriggerCount++;
    }

    private void triggerSectionCatchup(long sectionPos, boolean isDirectTrigger) {
        // catchup triggering might be disabled
        if (this.triggerSectionCallback != null) {
            // do prepareTrigger here since it can't be done through the render section as
            // it hasn't been put there yet, or it contains an old data object
            this.catchupData.prepareTrigger(isDirectTrigger);

            // schedule the section to be re-sorted
            this.triggerSectionCallback.accept(sectionPos, isDirectTrigger);
        }
    }

    public void applyTopoSortingTriggerChanges(DynamicTopoData data, DynamicTopoData.DynamicTopoSorter topoSorter, SectionPos pos, Vector3dc cameraPos) {
        if (!data.isMatchingSorter(topoSorter)) {
            return;
        }

        if (data.checkAndApplyGFNITriggerOff(topoSorter)) {
            this.gfni.removeSection(pos.asLong(), data);
        }
        if (data.checkAndApplyDirectTriggerOn(topoSorter)) {
            // use dummy camera movement since there's no risk of the camera moving between
            // the section being scheduled and integrated (there's no building going on
            // here)
            this.direct.integrateSection(this, pos, data, new CameraMovement(cameraPos, cameraPos));
        }
        if (data.checkAndApplyDirectTriggerOff(topoSorter)) {
            this.direct.removeSection(pos.asLong(), data);
        }

        data.applyTopoSortFailureCounterChange(topoSorter);
    }

    private void decrementSortTypeCounter(TranslucentData oldData) {
        if (oldData != null) {
            this.sortTypeCounters[oldData.getSortType().ordinal()]--;
        }
    }

    private void incrementSortTypeCounter(TranslucentData newData) {
        this.sortTypeCounters[newData.getSortType().ordinal()]++;
    }

    /**
     * Removes a section from direct and GFNI triggering. This removes all its face
     * planes.
     *
     * @param oldData    the data of the section to remove
     * @param sectionPos the section to remove
     */
    public void removeSection(TranslucentData oldData, long sectionPos) {
        if (oldData == null) {
            return;
        }
        this.gfni.removeSection(sectionPos, oldData);
        this.direct.removeSection(sectionPos, oldData);
        this.decrementSortTypeCounter(oldData);
    }

    /**
     * Integrates the data from a geometry collector into GFNI or direct triggering.
     */
    public void integrateTranslucentData(TranslucentData oldData, TranslucentData newData, Sorter sorter, Vector3dc cameraPos, BiConsumer<Long, Boolean> triggerSectionCallback) {
        if (oldData == newData) {
            return;
        }

        var pos = newData.sectionPos;

        this.incrementSortTypeCounter(newData);

        if (newData instanceof DynamicData dynamicData) {
            this.direct.removeSection(pos.asLong(), oldData);
            this.decrementSortTypeCounter(oldData);
            this.triggerSectionCallback = triggerSectionCallback;
            this.catchupData = dynamicData;
            var movement = new CameraMovement(dynamicData.getInitialCameraPos(), cameraPos);

            // retrieve the geometry planes for integrating this section from the sorter that was used.
            /* This ensures that even if we delete the geometry planes from the data itself, any sorters that still have reference to it are able to re-integrate the dynamic TS data. The scenario is that when there are two racing meshing tasks, of which the second one can reuse the original data but the first one makes new data. The first one makes it so the old and new data are different, and then the second one re-uses the previous old data, which is still available because they were dispatched at the same time and before the first task was completed to update the TS data on the RS. This means that the old and new data are different, so that integration is necessary, but the new data was already integrated two results ago. The solution is that we store the geometry planes necessary for integration on the sorter, since it can hold a reference to them even if they get cleared from the TS data after it's been integrated.*/
            var geometryPlanes = ((DynamicSorter) sorter).getGeometryPlanes();

            if (dynamicData instanceof DynamicTopoData topoSortData) {
                if (topoSortData.GFNITriggerEnabled()) {
                    this.gfni.integrateSection(this, pos, geometryPlanes, movement);
                }
                if (topoSortData.directTriggerEnabled()) {
                    this.direct.integrateSection(this, pos, topoSortData, movement);
                }
            } else {
                this.gfni.integrateSection(this, pos, geometryPlanes, movement);
            }

            dynamicData.discardGeometryPlanesAfterIntegration();

            this.triggerSectionCallback = null;
            this.catchupData = null;
        } else {
            this.removeSection(oldData, pos.asLong());
        }
    }

    public void addDebugStrings(BiConsumer<String, Consumer<DebugFact>> addFact, SortBehavior sortBehavior, boolean verbose) {
        var splittingMode = SodiumClientMod.options().performance.quadSplittingMode;

        if (verbose) {
            addFact.accept("Modes", fact -> fact.value("Sorting %s, Splitting %s".formatted(
                    sortBehavior.getLongName(),
                    splittingMode.getLongName())));
            addFact.accept("Sort Updates", fact -> fact.value("NL=%02d TrN=%02d TrS=G%03d/D%03d".formatted(
                    this.gfni.getUniqueNormalCount(),
                    this.triggeredNormalCount,
                    this.gfniTriggerCount,
                    this.directTriggerCount)));
            addFact.accept("Sort Types", fact -> fact.value("N=%05d SNR=%05d STA=%05d DYN=%05d (DIR=%02d)".formatted(
                    this.sortTypeCounters[SortType.NONE.ordinal()],
                    this.sortTypeCounters[SortType.STATIC_NORMAL_RELATIVE.ordinal()],
                    this.sortTypeCounters[SortType.STATIC_TOPO.ordinal()],
                    this.sortTypeCounters[SortType.DYNAMIC.ordinal()],
                    this.direct.getDirectTriggerCount())));
        } else {
            addFact.accept("Sorting", fact -> fact.value("%s (Split %s) Static=%d Dynamic=%d".formatted(
                    sortBehavior.getShortName(),
                    splittingMode.getLongName(),
                    this.sortTypeCounters[SortType.STATIC_NORMAL_RELATIVE.ordinal()] + this.sortTypeCounters[SortType.STATIC_TOPO.ordinal()],
                    this.sortTypeCounters[SortType.DYNAMIC.ordinal()]
            )));
        }
    }
}
