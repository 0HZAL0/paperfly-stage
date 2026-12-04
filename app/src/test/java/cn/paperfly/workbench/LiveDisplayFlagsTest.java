package cn.paperfly.workbench;

import org.junit.Test;
import static org.junit.Assert.*;

public class LiveDisplayFlagsTest {
    private static final int BASE = 1 << 0;

    @SuppressWarnings("unused")
    public static final class Api34DisplayManager {
        public static final int VIRTUAL_DISPLAY_FLAG_SUPPORTS_TOUCH = 1 << 6;
        public static final int VIRTUAL_DISPLAY_FLAG_TRUSTED = 1 << 10;
        public static final int VIRTUAL_DISPLAY_FLAG_OWN_DISPLAY_GROUP = 1 << 11;
        public static final int VIRTUAL_DISPLAY_FLAG_OWN_FOCUS = 1 << 14;
    }

    @SuppressWarnings("unused")
    public static final class Api33DisplayManager {
        public static final int VIRTUAL_DISPLAY_FLAG_SUPPORTS_TOUCH = 1 << 6;
        public static final int VIRTUAL_DISPLAY_FLAG_TRUSTED = 1 << 10;
        public static final int VIRTUAL_DISPLAY_FLAG_OWN_DISPLAY_GROUP = 1 << 11;
    }

    @SuppressWarnings("unused")
    public static final class Api31DisplayManager {
        public static final int VIRTUAL_DISPLAY_FLAG_SUPPORTS_TOUCH = 1 << 6;
        public static final int VIRTUAL_DISPLAY_FLAG_TRUSTED = 1 << 10;
    }

    @Test public void api34StripsOwnFocusAndKeepsDisplayGroup() {
        int expected = BASE
                | Api34DisplayManager.VIRTUAL_DISPLAY_FLAG_SUPPORTS_TOUCH
                | Api34DisplayManager.VIRTUAL_DISPLAY_FLAG_TRUSTED
                | Api34DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_DISPLAY_GROUP;
        int actual = LiveDisplay.virtualDisplayFlags(
                Api34DisplayManager.class,
                BASE | Api34DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_FOCUS);
        assertEquals(expected, actual);
    }

    @Test public void api33ToleratesMissingOwnFocusFlag() {
        int expected = BASE
                | Api33DisplayManager.VIRTUAL_DISPLAY_FLAG_SUPPORTS_TOUCH
                | Api33DisplayManager.VIRTUAL_DISPLAY_FLAG_TRUSTED
                | Api33DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_DISPLAY_GROUP;
        assertEquals(expected, LiveDisplay.virtualDisplayFlags(Api33DisplayManager.class, BASE));
    }

    @Test public void api31ToleratesMissingOwnDisplayGroupAndOwnFocusFlags() {
        int expected = BASE
                | Api31DisplayManager.VIRTUAL_DISPLAY_FLAG_SUPPORTS_TOUCH
                | Api31DisplayManager.VIRTUAL_DISPLAY_FLAG_TRUSTED;
        assertEquals(expected, LiveDisplay.virtualDisplayFlags(Api31DisplayManager.class, BASE));
    }

    @Test public void resolveRefreshRateSelectsHighestSupportedOverIdleActiveRate() {
        assertEquals(144f, LiveDisplay.resolveRefreshRate(60f, new float[]{60f, 90f, 120f, 144f}), 0.01f);
        assertEquals(120f, LiveDisplay.resolveRefreshRate(120f, new float[]{60f, 90f}), 0.01f);
        assertEquals(60f, LiveDisplay.resolveRefreshRate(60f, null), 0.01f);
        assertEquals(0f, LiveDisplay.resolveRefreshRate(0f, new float[0]), 0.01f);
    }
}
