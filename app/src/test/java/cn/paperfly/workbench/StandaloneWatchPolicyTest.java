package cn.paperfly.workbench;

import org.junit.Test;
import static org.junit.Assert.*;

public class StandaloneWatchPolicyTest {
    @Test public void detachedPollingKeepsFastDiscovery(){
        StandaloneWatchPolicy policy=new StandaloneWatchPolicy();
        assertEquals(1000L,policy.onSuccess(false));
        assertEquals(1000L,policy.onSuccess(false));
    }

    @Test public void attachedPollingUsesSteadyIntervalAndDetachRestoresDiscovery(){
        StandaloneWatchPolicy policy=new StandaloneWatchPolicy();
        assertEquals(5000L,policy.onSuccess(true));
        assertEquals(5000L,policy.onSuccess(true));
        assertEquals(1000L,policy.onSuccess(false));
    }

    @Test public void failuresUseBoundedExponentialBackoff(){
        StandaloneWatchPolicy policy=new StandaloneWatchPolicy();
        assertEquals(1000L,policy.onFailure());
        assertEquals(2000L,policy.onFailure());
        assertEquals(4000L,policy.onFailure());
        assertEquals(8000L,policy.onFailure());
        assertEquals(16000L,policy.onFailure());
        assertEquals(30000L,policy.onFailure());
        assertEquals(30000L,policy.onFailure());
    }

    @Test public void failureLogsAreRateLimited(){
        StandaloneWatchPolicy policy=new StandaloneWatchPolicy();
        policy.onFailure();
        assertTrue(policy.shouldLogFailure(1000L));
        policy.onFailure();
        assertFalse(policy.shouldLogFailure(30999L));
        policy.onFailure();
        assertTrue(policy.shouldLogFailure(31000L));
    }

    @Test public void successfulRecoveryResetsBackoffAndLogEpisode(){
        StandaloneWatchPolicy policy=new StandaloneWatchPolicy();
        policy.onFailure();
        assertTrue(policy.shouldLogFailure(1000L));
        policy.onFailure();
        policy.onFailure();
        assertEquals(5000L,policy.onSuccess(true));
        assertEquals(1000L,policy.onFailure());
        assertTrue(policy.shouldLogFailure(2000L));
        assertEquals(1000L,policy.onSuccess(false));
        assertEquals(1000L,policy.onFailure());
    }
}
