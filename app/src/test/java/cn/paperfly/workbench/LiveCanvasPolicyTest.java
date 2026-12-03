package cn.paperfly.workbench;

import org.junit.Test;
import static org.junit.Assert.*;

public class LiveCanvasPolicyTest {
    @Test public void honorApi37UsesLegacyDisplayForImeCompatibility(){
        assertFalse(LiveCanvasPolicy.stableCanvasAllowed("HONOR",37));
        assertFalse(LiveCanvasPolicy.stableCanvasAllowed("HONOR","HES-W00",37));
    }

    @Test public void xiaomiHyperOs4Api37DevicesUseLegacyDisplayForImeCompatibility(){
        assertFalse(LiveCanvasPolicy.stableCanvasAllowed("Xiaomi","violin",37));
        assertFalse(LiveCanvasPolicy.stableCanvasAllowed("Xiaomi","dali",37));
        assertTrue(LiveCanvasPolicy.stableCanvasAllowed("Xiaomi","uke",37));
        assertTrue(LiveCanvasPolicy.stableCanvasAllowed("Xiaomi","violin",36));
        assertTrue(LiveCanvasPolicy.stableCanvasAllowed("Xiaomi","dali",36));
    }

    @Test public void lenovoTb710fuApi35UsesLegacyDisplayForLocalIme(){
        assertFalse(LiveCanvasPolicy.stableCanvasAllowed("Lenovo","TB710FU",35));
        assertTrue(LiveCanvasPolicy.stableCanvasAllowed("Lenovo","TB710FU",34));
        assertTrue(LiveCanvasPolicy.stableCanvasAllowed("Lenovo","TB323FU",35));
    }

    @Test public void otherSupportedDevicesKeepStableCanvas(){
        assertTrue(LiveCanvasPolicy.stableCanvasAllowed("Lenovo",36));
        assertTrue(LiveCanvasPolicy.stableCanvasAllowed("vivo",37));
        assertTrue(LiveCanvasPolicy.stableCanvasAllowed("Lenovo","TB323FU",36));
        assertFalse(LiveCanvasPolicy.stableCanvasAllowed("Lenovo",30));
    }

    @Test public void bothBilibiliVariantsUseTheOptionalPerDisplaySizeOverride(){
        assertTrue(LiveCanvasPolicy.ignoreActivitySizeRestrictions("tv.danmaku.bilibilihd"));
        assertTrue(LiveCanvasPolicy.ignoreActivitySizeRestrictions("tv.danmaku.bili"));
        assertFalse(LiveCanvasPolicy.ignoreActivitySizeRestrictions("com.tencent.mm"));
    }
}
