package cn.paperfly.workbench;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CloneUserPolicyTest {
    @Test public void onlyNonOwnerUsersWithTheCloneFlagAreAccepted() {
        assertTrue(CloneUserPolicy.isClone(0, 128, 0x04000410));
        assertTrue(CloneUserPolicy.isClone(0, 129, 0x44000410));
        assertFalse(CloneUserPolicy.isClone(0, 0, 0x04000410));
        assertFalse(CloneUserPolicy.isClone(0, 10, 0x10));
        assertFalse(CloneUserPolicy.isClone(0, 11, 0));
        assertFalse(CloneUserPolicy.isClone(0, -1, 0x04000410));
    }
}
