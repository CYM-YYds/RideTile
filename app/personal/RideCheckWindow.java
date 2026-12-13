package local.scantimer;

/** An explicit busy response yields no observation. A miss or error invalidates the previous match. */
final class RideCheckWindow {
    static final int WINDOW_MS=5500;
    static final int FIRST_CHECK_MS=250;
    static final int STABLE_MS=220;
    private static final int[] BUSY_DELAYS={85,145,110,195,135,210};
    private long first=-1;
    private int misses;

    void reset(){first=-1;misses=0;}

    boolean observe(boolean matched,long now){
        misses=0;
        if(!matched){reset();return false;}
        if(first<0 || now-first>850){first=now;return false;}
        return now-first>=STABLE_MS;
    }

    int nextDelay(boolean busy,boolean matched,long elapsed){
        if(matched)return STABLE_MS;
        // A busy rejection never ran a selector. A genuine miss leaves time for the ad rule.
        if(elapsed<850)return busy?155:270;
        if(!busy)return 320;
        // Vary the intervals so polling does not synchronize with automatic matching.
        return BUSY_DELAYS[misses++ % BUSY_DELAYS.length];
    }
}
