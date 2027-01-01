package dev.clarity.util;

import net.minecraft.world.phys.BlockHitResult;

public final class PlaceArbiter {
    private static boolean used = false;
    private static boolean struck = false;
    private static BlockHitResult last = null;

    private PlaceArbiter() {}

    public static void newTick() {
        used = false;
        struck = false;
        last = null;
    }

    public static void strike() {
        struck = true;
    }

    public static boolean struck() {
        return struck;
    }

    public static boolean tryPlace() {
        if (used) {
            return false;
        }

        used = true;
        return true;
    }

    public static boolean tryPlace(BlockHitResult blockHitResult) {
        if (!used) {
            used = true;
            last = blockHitResult;
            return true;
        } else {
            return last != null
                    && blockHitResult != null
                    && last.getBlockPos().equals(blockHitResult.getBlockPos())
                    && last.getDirection() == blockHitResult.getDirection()
                    && last.getLocation().equals(blockHitResult.getLocation());
        }
    }

    public static boolean used() {
        return used;
    }
}
