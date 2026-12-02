package cn.paperfly.workbench;

import static org.junit.Assert.*;
import org.junit.Test;

public final class HomePresentationTest {
    @Test public void readyCurrentHasTwoDistinctEntries(){
        HomePresentation value=HomePresentation.create(true,true,false,false,true,null);
        assertEquals(HomePresentation.Primary.CONTINUE,value.primary);
        assertTrue(value.showWorkspace);assertTrue(value.showRecent);assertTrue(value.primaryEnabled());assertTrue(value.recentEnabled());
    }
    @Test public void emptyHidesDuplicateRecentEntry(){
        HomePresentation value=HomePresentation.create(true,true,false,false,false,null);
        assertEquals(HomePresentation.Primary.OPEN,value.primary);assertFalse(value.showRecent);
    }
    @Test public void unauthorizedKeepsConfigurationButRoutesPrimaryToActivation(){
        HomePresentation value=HomePresentation.create(false,true,false,false,true,null);
        assertEquals(HomePresentation.Primary.ACTIVATE,value.primary);
        assertFalse(value.showWorkspace);assertFalse(value.showRecent);assertTrue(value.actionsEnabled);
    }
    @Test public void loadingAndProgressDisableDuplicateActions(){
        assertEquals(HomePresentation.Primary.LOADING,HomePresentation.create(true,false,false,false,false,null).primary);
        HomePresentation opening=HomePresentation.create(true,true,true,false,true,null);
        assertTrue(opening.primaryOpening);assertFalse(opening.primaryEnabled());assertFalse(opening.actionsEnabled);
        HomePresentation recent=HomePresentation.create(true,true,true,true,true,null);
        assertTrue(recent.recentOpening);assertFalse(recent.recentEnabled());
    }
    @Test public void failureOffersRetryWithoutOpeningContent(){
        HomePresentation value=HomePresentation.create(true,false,false,false,false,"读取失败");
        assertEquals(HomePresentation.Primary.RETRY,value.primary);
        assertTrue(value.primaryEnabled());assertFalse(value.actionsEnabled);assertFalse(value.showRecent);
    }
    @Test public void connectionPrimaryChangesWithAuthorization(){
        assertTrue(HomePresentation.create(false,true,false,false,true,null).connecting());
        assertFalse(HomePresentation.create(true,true,false,false,true,null).connecting());
    }
}
