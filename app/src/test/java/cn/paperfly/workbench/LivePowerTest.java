package cn.paperfly.workbench;

import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import static org.junit.Assert.*;

public class LivePowerTest {
    private static final class Backend implements LivePower.Backend {
        final List<String> calls=new ArrayList<>();
        boolean fail;
        @Override public void activity(int display) throws Exception {
            if(fail)throw new Exception("power unavailable");
            calls.add("activity:"+display);
        }
        @Override public void wake(int display) throws Exception {
            if(fail)throw new Exception("wake unavailable");
            calls.add("wake:"+display);
        }
    }
    private LivePower power(Backend backend,IntPredicate off){return new LivePower(backend,off);}

    @Test public void forwardedInputRefreshesOnlyItsOwnPowerGroup(){
        Backend backend=new Backend();LivePower power=power(backend,id->false);
        power.input(7);power.input(9);
        assertEquals(List.of("activity:7","activity:9"),backend.calls);
    }

    @Test public void focusWakesSleepingDisplayBeforeRefreshingActivity(){
        Backend backend=new Backend();LivePower power=power(backend,id->id==7);
        power.focus(7);
        assertEquals(List.of("wake:7","activity:7"),backend.calls);
    }

    @Test public void focusOnAwakeDisplayDoesNotWakeItAgain(){
        Backend backend=new Backend();LivePower power=power(backend,id->false);
        power.focus(7);
        assertEquals(List.of("activity:7"),backend.calls);
    }

    @Test public void missingDisplayKeepsTheExistingFocusPath(){
        Backend backend=new Backend();LivePower power=power(backend,id->false);
        power.focus(8);
        assertEquals(List.of("activity:8"),backend.calls);
    }

    @Test public void powerFailureDoesNotBlockInputAndLaterInputRetries(){
        Backend backend=new Backend();backend.fail=true;LivePower power=power(backend,id->false);
        power.input(7);power.focus(7);
        backend.fail=false;power.input(7);
        assertEquals(List.of("activity:7"),backend.calls);
    }

    @Test public void rapidInputWithinThrottleWindowAvoidsRedundantPowerIpcPerDisplay(){
        Backend backend=new Backend();
        long[] now={1000L};
        LivePower power=new LivePower(backend,id->false,()->now[0],LivePower.DEFAULT_ACTIVITY_INTERVAL_MS);
        power.input(7);
        now[0]=1200L;power.input(7);
        now[0]=1500L;power.input(9);
        now[0]=1799L;power.input(7);
        now[0]=1800L;power.input(7);
        assertEquals(List.of("activity:7","activity:9","activity:7"),backend.calls);
    }

    @Test public void focusSeedsThrottleAndForgetRearmsClosedDisplay(){
        Backend backend=new Backend();
        long[] now={2000L};
        LivePower power=new LivePower(backend,id->false,()->now[0],LivePower.DEFAULT_ACTIVITY_INTERVAL_MS);
        power.focus(7);
        now[0]=2100L;power.input(7);
        power.forget(7);
        now[0]=2150L;power.input(7);
        assertEquals(List.of("activity:7","activity:7"),backend.calls);
    }

    @Test public void failedThrottledInputDoesNotSuppressImmediateRetry(){
        Backend backend=new Backend();backend.fail=true;
        long[] now={3000L};
        LivePower power=new LivePower(backend,id->false,()->now[0],LivePower.DEFAULT_ACTIVITY_INTERVAL_MS);
        power.input(7);
        backend.fail=false;
        now[0]=3050L;power.input(7);
        assertEquals(List.of("activity:7"),backend.calls);
    }

    @Test public void rapidFocusWithinThrottleWindowSkipsRedundantPowerIpc(){
        Backend backend=new Backend();
        long[] now={4000L};
        LivePower power=new LivePower(backend,id->false,()->now[0],LivePower.DEFAULT_ACTIVITY_INTERVAL_MS);
        power.focus(7);
        now[0]=4200L;power.focus(7);
        now[0]=4800L;power.focus(7);
        assertEquals(List.of("activity:7","activity:7"),backend.calls);
    }
}
