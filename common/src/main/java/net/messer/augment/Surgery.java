package net.messer.augment;
/** The timer for one install or removal. It only counts; the caller moves the items. Kept free of Minecraft classes so it can be unit tested. */
public final class Surgery {
    public enum Op { NONE, INSTALL, REMOVE }
    public enum Event { NONE, PULSE, DONE }
    private static final int PULSE_TICKS=8;
    private Op op=Op.NONE;
    private BodySlot slot;
    private int implant,elapsed;
    public static int duration(Op op) { return switch(op) { case NONE -> 0; case INSTALL -> 40; case REMOVE -> 20; }; }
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
        return elapsed%PULSE_TICKS==0 ? Event.PULSE : Event.NONE;
    }
    public void clear() { op=Op.NONE; slot=null; implant=0; elapsed=0; }
    public boolean busy() { return op!=Op.NONE; }
    public Op op() { return op; }
    public BodySlot slot() { return slot; }
    public int implant() { return implant; }
    public int elapsed() { return elapsed; }
}
