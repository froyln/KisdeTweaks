package xyz.kisde.kisdetweaks.util;

public final class PlacementOrientationProtocol {
    private PlacementOrientationProtocol() {}

    public static int encode(int facing, int properties) {
        return facing + 2 + properties;
    }

    public static int trapdoor(int protocol, int facing, boolean top) {
        // Tweakeroo can add after-click counts in the same digits Carpet uses for trapdoor half.
        int direction = protocol % 10;
        return (direction >= 4 && direction <= 7 ? direction : encode(facing, 0)) + (top ? 10 : 0);
    }
}
