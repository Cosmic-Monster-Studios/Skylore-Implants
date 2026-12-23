package net.messer.augment;
/** The timer for one install or removal. It only counts; the caller moves the items. Kept free of Minecraft classes so it can be unit tested. */
public final class Surgery {
    public enum Op { NONE, INSTALL, REMOVE }
    public enum Event { NONE, SEAT, PULSE, DONE }
    /** How long the arms take to fold away after the last tick. */
    public static final int FOLD_TICKS=10;
    private static final int SEAT_TICK=34,PULSE_GAP=6;
    private Op op=Op.NONE;
    private BodySlot slot;
    private int implant,elapsed;
    public static int duration(Op op) { return switch(op) { case NONE -> 0; case INSTALL -> 60; case REMOVE -> 36; }; }
    /** Ticks since the latest spark burst, or -1 before the first. An install welds with four bursts from tick 36, a removal cuts with three from tick 12. */
    public static float sincePulse(Op op,float ticks) {
        int first=op==Op.INSTALL?36:12,bursts=op==Op.INSTALL?4:3;
        if(op==Op.NONE || ticks<first) return -1;
        return ticks-first-PULSE_GAP*Math.min(bursts-1,(int)((ticks-first)/PULSE_GAP));
    }
    /** Refused while another surgery is running, finished or not, until {@link #clear()}. */
    public boolean start(Op op,BodySlot slot,int implantIndex) {
        if(busy() || op==Op.NONE) return false;
        this.op=op; this.slot=slot; implant=implantIndex; elapsed=0;
        return true;
    }
    public Event tick() {
        if(!busy() || elapsed>=duration(op)) return Event.NONE;
        elapsed++;
        if(elapsed==duration(op)) return Event.DONE;
        if(op==Op.INSTALL && elapsed==SEAT_TICK) return Event.SEAT;
        return sincePulse(op,elapsed)==0 ? Event.PULSE : Event.NONE;
    }
    public void clear() { op=Op.NONE; slot=null; implant=0; elapsed=0; }
    public boolean busy() { return op!=Op.NONE; }
    public Op op() { return op; }
    public BodySlot slot() { return slot; }
    public int implant() { return implant; }
    public int elapsed() { return elapsed; }
}
