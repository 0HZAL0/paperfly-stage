package cn.paperfly.workbench.activation;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class ShizukuAccessTest {
    @Test public void supportsShellOnEveryAppSdkFromShizuku13() {
        assertTrue(ShizukuAccess.supported(13, 2000, 30, true));
        assertTrue(ShizukuAccess.supported(14, 2000, 37, true));
        assertFalse(ShizukuAccess.supported(12, 2000, 37, true));
        assertFalse(ShizukuAccess.supported(13, 2000, 29, true));
    }

    @Test public void rootRequiresAndroid14OrNewer() {
        assertFalse(ShizukuAccess.supported(13, 0, 33, true));
        assertTrue(ShizukuAccess.supported(13, 0, 34, true));
    }

    @Test public void secondaryUsersAndUnexpectedUidsAreIneligible() {
        assertFalse(ShizukuAccess.supported(13, 2000, 37, false));
        assertFalse(ShizukuAccess.supported(13, 0, 37, false));
        assertFalse(ShizukuAccess.supported(13, 1000, 37, true));
        assertFalse(ShizukuAccess.supported(13, 10001, 37, true));
    }
}
