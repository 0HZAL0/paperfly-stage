package cn.paperfly.workbench;

final class StandaloneWatchPolicy {
    private static final long DETACHED_DELAY_MS=1000L;
    private static final long ATTACHED_DELAY_MS=5000L;
    private static final long MAX_FAILURE_DELAY_MS=30000L;
    private static final long FAILURE_LOG_INTERVAL_MS=30000L;
    private static final int MAX_FAILURES=6;
    private int failures;
    private boolean failureLogStarted;
    private long lastFailureLogMs;

    long onSuccess(boolean attached){
        failures=0;
        failureLogStarted=false;
        return attached?ATTACHED_DELAY_MS:DETACHED_DELAY_MS;
    }

    long onFailure(){
        failures=Math.min(failures+1,MAX_FAILURES);
        return Math.min(MAX_FAILURE_DELAY_MS,DETACHED_DELAY_MS<<(failures-1));
    }

    boolean shouldLogFailure(long nowMs){
        if(failureLogStarted&&nowMs-lastFailureLogMs<FAILURE_LOG_INTERVAL_MS)return false;
        failureLogStarted=true;
        lastFailureLogMs=nowMs;
        return true;
    }
}
