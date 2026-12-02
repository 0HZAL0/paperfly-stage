package cn.paperfly.workbench;

import static org.junit.Assert.*;
import org.junit.Test;

public final class EntryPresentationTest {
    @Test public void automaticEntryHidesHomeWhileConnectionCanStillAttach(){
        assertTrue(EntryPresentation.hideHome(true,false,false,false));
    }

    @Test public void connectedAutomaticEntryNeverExposesHome(){
        assertTrue(EntryPresentation.hideHome(true,true,false,true));
        assertTrue(EntryPresentation.hideHome(true,false,false,true));
    }

    @Test public void disconnectedFallbackEventuallyShowsConnectionHome(){
        assertFalse(EntryPresentation.hideHome(true,true,false,false));
    }

    @Test public void explicitHomeIsNeverHiddenByAutomaticRecovery(){
        assertFalse(EntryPresentation.hideHome(false,false,false,false));
        assertFalse(EntryPresentation.hideHome(false,false,false,true));
    }

    @Test public void stageRoutingKeepsHomeHidden(){
        assertTrue(EntryPresentation.hideHome(false,false,true,false));
    }
}
