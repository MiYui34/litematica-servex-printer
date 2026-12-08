package me.aleksilassila.litematica.printer.printer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlacementLookTest {
    @Test
    void vanillaHorizontalClicksWaitForRotationInEveryCardinalDirection() {
        for (int yaw : new int[]{0, 90, 180, -90}) {
            assertTrue(ActionManager.requiresLookTick(new PlayerLook(yaw, 0), false));
        }
    }

    @Test
    void verticalAndPrecisionPlacementClicksCanBeSentImmediately() {
        assertFalse(ActionManager.requiresLookTick(new PlayerLook(90, 90), false));
        assertFalse(ActionManager.requiresLookTick(new PlayerLook(90, -90), false));
        assertFalse(ActionManager.requiresLookTick(new PlayerLook(90, 0), true));
    }
}
