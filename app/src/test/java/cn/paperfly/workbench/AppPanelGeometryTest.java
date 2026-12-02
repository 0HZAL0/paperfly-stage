package cn.paperfly.workbench;

import org.junit.Test;
import static org.junit.Assert.*;

public class AppPanelGeometryTest {
    @Test public void landscapePickerIsCappedInsteadOfFillingTheScreen() {
        assertEquals(2205, AppPanelGeometry.width(3200, 2052, 2205));
        assertEquals(1539, AppPanelGeometry.height(2052, 2052, 0));
    }

    @Test public void portraitPickerUsesMostButNotAllOfTheWidth() {
        assertEquals(1922, AppPanelGeometry.width(2136, 3114, 2205));
        assertEquals(2336, AppPanelGeometry.height(3114, 3114, 0));
    }

    @Test public void keyboardAndMarginsReducePickerHeight() {
        assertEquals(900, AppPanelGeometry.height(2052, 950, 50));
        assertEquals(1, AppPanelGeometry.height(2052, 20, 50));
    }
}
