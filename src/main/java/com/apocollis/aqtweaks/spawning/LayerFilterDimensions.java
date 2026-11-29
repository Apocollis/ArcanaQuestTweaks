package com.apocollis.aqtweaks.spawning;

/** {@code Layer Filter Dimensions}: the dimension ids where the cave/surface filter runs. No Minecraft types. */
final class LayerFilterDimensions {

    private LayerFilterDimensions() {}

    static boolean contains(int dimension, int[] dimensions) {
        if (dimensions == null) {
            return false;
        }
        for (int id : dimensions) {
            if (id == dimension) {
                return true;
            }
        }
        return false;
    }
}
