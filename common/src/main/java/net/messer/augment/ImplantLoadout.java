package net.messer.augment;
import java.util.*;
import java.util.function.ToIntFunction;
/** Power and bonus arithmetic on installed implant IDs. Kept free of Minecraft classes so it can be unit tested. */
public final class ImplantLoadout {
    public static final int BASE_SUPPLY=12;
    private ImplantLoadout() {}
    public static int draw(Map<BodySlot,String> worn) { return sum(worn,ImplantCatalog.Definition::power); }
    public static int supply(Map<BodySlot,String> worn) { return BASE_SUPPLY+sum(worn,ImplantCatalog.Definition::supply); }
    public static boolean stable(Map<BodySlot,String> worn) { return draw(worn)<=supply(worn); }
    /** Power only: fit, occupancy and ownership are the caller's checks. Implants that draw nothing always pass. */
    public static boolean canInstall(Map<BodySlot,String> worn,BodySlot slot,String id) {
        var after=new EnumMap<BodySlot,String>(BodySlot.class); after.putAll(worn); after.put(slot,id);
        var d=ImplantCatalog.find(id);
        return d!=null && d.power()==0 || stable(after);
    }
    /** The same implant on both sides of one body part, while power holds. */
    public static boolean pair(Map<BodySlot,String> worn,String id) {
        return stable(worn) && (both(worn,id,BodySlot.R_EYE,BodySlot.L_EYE) || both(worn,id,BodySlot.R_HAND,BodySlot.L_HAND)
            || both(worn,id,BodySlot.R_ARM,BodySlot.L_ARM) || both(worn,id,BodySlot.R_LEG,BodySlot.L_LEG));
    }
    public static boolean complete(Map<BodySlot,String> worn,ImplantSet set) {
        return stable(worn) && set.needs.stream().allMatch(any->worn.values().stream().anyMatch(any::contains));
    }
    private static boolean both(Map<BodySlot,String> worn,String id,BodySlot right,BodySlot left) { return id.equals(worn.get(right)) && id.equals(worn.get(left)); }
    private static int sum(Map<BodySlot,String> worn,ToIntFunction<ImplantCatalog.Definition> value) {
        return worn.values().stream().map(ImplantCatalog::find).filter(Objects::nonNull).mapToInt(value).sum();
    }
}
