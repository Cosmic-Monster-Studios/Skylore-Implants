package net.messer.augment;
/** A chamber's surgery as a client counts it between the server's messages, then its arms folding away. Kept free of Minecraft classes so it can be unit tested. */
public final class WatchedSurgery {
    private Surgery.Op op=Surgery.Op.NONE;
    private BodySlot slot;
    private int implant,ticks,ended=-1;
    private boolean ending,done;
    /**
     * A message from the server. It repeats whenever the chamber's block changes, so the same surgery only has its count
     * corrected and an end counts once. With {@code op} NONE nothing runs, and {@code done} tells how the last surgery ended.
     */
    public void update(Surgery.Op op,BodySlot slot,int implant,int elapsed,boolean done) {
        if(op!=Surgery.Op.NONE) {
            this.op=op; this.slot=slot; this.implant=implant; ticks=elapsed; ended=-1; ending=false; this.done=false;
        } else if(active() && ended<0 && !ending) { ending=true; this.done=done; } // from the next tick, so no frame steps back
    }
    public void tick() {
        if(!active()) return;
        if(ended>=0) { if(++ended>=Surgery.FOLD_TICKS) op=Surgery.Op.NONE; return; }
        int last=Surgery.duration(op);
        ticks=ending&&done?last:Math.min(ticks+1,last);
        if(ending) ended=0;
    }
    /** Running or folding. */
    public boolean active() { return op!=Surgery.Op.NONE; }
    public Surgery.Op op() { return op; }
    public BodySlot slot() { return slot; }
    public int implant() { return implant; }
    /** Held at the last tick until the server says how it ended, and at the moment of the end after that. */
    public float ticks(float partial) { return ended>=0?ticks:Math.min(ticks+partial,Surgery.duration(op)); }
    /** Ticks since the end, or -1 while running. */
    public float ended(float partial) { return ended>=0?ended+partial:-1; }
    public boolean done() { return done; }
}
