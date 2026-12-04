package cn.paperfly.workbench;

import org.junit.Test;
import static org.junit.Assert.*;

public class CanvasBudgetTest {
    @Test public void windowsKeepTheirInitialQualityWithinTheSession(){
        CanvasBudget budget=new CanvasBudget(1000);
        assertTrue(budget.reserve(1,600,300));
        assertTrue(budget.reserve(1,600,300));
        assertFalse(budget.reserve(2,600,300));
        assertFalse(budget.reserve(2,600,300));
    }
    @Test public void removingAWindowReleasesOnlyItsReservation(){
        CanvasBudget budget=new CanvasBudget(1000);
        assertTrue(budget.reserve(1,600,300));
        assertFalse(budget.reserve(2,600,300));
        budget.release(1);
        assertTrue(budget.reserve(3,600,300));
        budget.release(1);
        assertTrue(budget.reserve(3,600,300));
    }
    @Test public void firstWindowCanAlwaysOpenWhenItsNativeBufferExceedsTheBudget(){
        CanvasBudget budget=new CanvasBudget(1000);
        assertTrue(budget.reserve(1,1200,300));
        assertFalse(budget.reserve(2,600,300));
    }
    @Test public void releasingAFailedWindowFreesBudgetForRetryAndLaterWindows(){
        CanvasBudget budget=new CanvasBudget(1000);
        assertTrue(budget.reserve(1,600,300));
        budget.release(1);
        assertTrue(budget.reserve(2,600,300));
        assertFalse(budget.reserve(1,600,300));
    }
}
