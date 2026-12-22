package net.messer.augment;
import java.util.Locale;
public enum BodySlot {
    R_EYE("Right eye",1.6f), L_EYE("Left eye",1.6f), HEAD("Head",1.6f), R_HAND("Right hand",.8f), L_HAND("Left hand",.8f),
    R_ARM("Right arm",1.15f), L_ARM("Left arm",1.15f), R_LEG("Right leg",.4f), L_LEG("Left leg",.4f), TORSO("Torso",1.15f);
    public final String label;
    /** Blocks above the wearer's feet. */
    public final float height;
    BodySlot(String label,float height) { this.label=label; this.height=height; }
    public String id() { return name().toLowerCase(Locale.ROOT); }
}
