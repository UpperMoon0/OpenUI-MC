package com.nstut.openui.controls;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import static org.junit.jupiter.api.Assertions.*;

class CheckmarkTest {
    @Test void focusChangesBothCheckedAndEmptyEdges() {
        for (var theme : java.util.Arrays.asList(com.nstut.openui.theme.Theme.dark(),
                com.nstut.openui.theme.Theme.light(), com.nstut.openui.theme.Theme.highContrast())) {
            for (boolean checked : new boolean[]{true, false}) {
                assertNotEquals(Checkmark.edge(theme.colors(), checked, false),
                        Checkmark.edge(theme.colors(), checked, true));
            }
        }
    }

    @Test void fitsInsideBorderAndRisesAfterTheBend() {
        for (int size = 5; size <= 24; size++) {
            int side = size;
            var ends = new ArrayList<Integer>();
            Checkmark.draw((x, y, right, bottom, color) -> {
                assertTrue(x > 13 && right < 13 + side);
                assertTrue(y > 27 && bottom < 27 + side);
                assertEquals(1, right - x);
                assertTrue(bottom > y);
                assertEquals(0xffabcdef, color);
                ends.add(bottom);
            }, 13, 27, size, 0xffabcdef);
            assertTrue(ends.size() >= 3);
            int bend = ends.size() / 3;
            for (int i = 1; i < ends.size(); i++)
                assertEquals(i <= bend ? 1 : -1, ends.get(i) - ends.get(i - 1));
            if (size == 10) assertEquals(8, ends.size());
        }
    }
}
