package net.messer.augment;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.*;
import java.util.*;
public final class ChamberMenu extends AbstractContainerMenu {
    public final BlockPos pos;
    public final ContainerData implants=new SimpleContainerData(10);
    /** Op ordinal, slot ordinal, elapsed ticks and implant catalog index; all 0 while idle, so read the op first. */
    public final ContainerData surgery=new SimpleContainerData(4);
    private final Surgery operation=new Surgery();
    private BodySlot selectedSlot=BodySlot.HEAD;
    public ChamberMenu(int id,Inventory inventory) { this(id,inventory,BlockPos.ZERO); }
    public ChamberMenu(int id,Inventory inventory,BlockPos pos) {
        super(Augment.CHAMBER_MENU.get(),id); this.pos=pos; addDataSlots(implants); addDataSlots(surgery);
        for(int i=0;i<36;i++) addSlot(new Slot(inventory,i,-10000,-10000));
        refresh(inventory.player);
    }
    private void refresh(Player p) {
        if(p.level().isClientSide) return;
        for(var s:BodySlot.values()) implants.set(s.ordinal(),catalogIndex(ImplantData.id(ImplantData.stack(p,s)))+1);
    }
    private static int catalogIndex(String id) {
        for(int i=0;i<ImplantCatalog.ALL.size();i++) if(ImplantCatalog.ALL.get(i).id().equals(id)) return i;
        return -1;
    }
    /** Slot to implant id from the synced data, for the screen. */
    public Map<BodySlot,String> loadout() {
        var out=new EnumMap<BodySlot,String>(BodySlot.class);
        for(var s:BodySlot.values()) { int i=implants.get(s.ordinal())-1; if(i>=0 && i<ImplantCatalog.ALL.size()) out.put(s,ImplantCatalog.ALL.get(i).id()); }
        return out;
    }
    /** Null if it is gone. */
    private ChamberEntity chamber(Player p) { return p.level().getBlockEntity(pos) instanceof ChamberEntity be?be:null; }
    @Override public boolean stillValid(Player p) {
        var be=chamber(p);
        return p.isAlive() && be!=null && be.owns(p) && p.distanceToSqr(pos.getX()+.5,pos.getY(),pos.getZ()+.5)<4;
    }
    @Override public boolean clickMenuButton(Player player,int button) {
        if(!(player instanceof ServerPlayer p)||!stillValid(p)||operation.busy()) return false;
        // Vanilla's button packet carries a signed byte. Keep every action below 128.
        if(button>=0 && button<10) {selectedSlot=BodySlot.values()[button];return true;}
        if(button>=10 && button<20) {
            var s=BodySlot.values()[button-10]; var stack=ImplantData.stack(p,s);
            if(stack.isEmpty()) return false;
            if(!operation.start(Surgery.Op.REMOVE,s,catalogIndex(ImplantData.id(stack)))) return false;
        } else if(button>=32 && button<32+ImplantCatalog.ALL.size()) {
            if(installSource(p,selectedSlot,ImplantCatalog.ALL.get(button-32))<0) return false;
            if(!operation.start(Surgery.Op.INSTALL,selectedSlot,button-32)) return false;
        } else return false;
        chamber(p).beginSurgery(p,operation); // stillValid found it
        sound(p,SoundEvents.PISTON_EXTEND,.4f,1.6f); syncSurgery(); broadcastChanges(); return true;
    }
    /** Inventory index of the item that would be installed, or -1 if fit, occupancy, power or ownership fails. */
    private int installSource(ServerPlayer p,BodySlot s,ImplantCatalog.Definition d) {
        if(!d.fits(s)||!ImplantData.stack(p,s).isEmpty()||!ImplantLoadout.canInstall(ImplantData.loadout(p),s,d.id())) return -1;
        for(int i=0;i<p.getInventory().getContainerSize();i++) if(p.getInventory().getItem(i).is(Augment.IMPLANTS.get(d.id()).get())) return i;
        return -1;
    }
    /** Called by the occupied chamber each server tick. Items move only on the last one. */
    public void tickSurgery(ServerPlayer p) {
        var event=operation.tick();
        if(event==Surgery.Event.SEAT) sound(p,SoundEvents.IRON_TRAPDOOR_CLOSE,.4f,1.4f);
        else if(event==Surgery.Event.PULSE) sound(p,SoundEvents.GRINDSTONE_USE,.25f,1.8f);
        else if(event==Surgery.Event.DONE) {
            boolean done=finish(p);
            if(done) sound(p,SoundEvents.BEACON_POWER_SELECT,.5f,1.5f);
            else sound(p,SoundEvents.PISTON_CONTRACT,.4f,.8f);
            var be=chamber(p);
            if(be!=null) be.endSurgery(done);
            operation.clear();
        }
        syncSurgery();
    }
    /** Checks everything again, against the slot and implant the surgery started with, then moves the item. */
    private boolean finish(ServerPlayer p) {
        if(!stillValid(p)) return false;
        var s=operation.slot();
        if(operation.op()==Surgery.Op.INSTALL) {
            int source=installSource(p,s,ImplantCatalog.ALL.get(operation.implant()));
            if(source<0) return false;
            var owned=p.getInventory().getItem(source);
            if(!ImplantData.store(p,s,owned.copyWithCount(1))) return false;
            owned.shrink(1);
        } else {
            var stack=ImplantData.stack(p,s);
            if(stack.isEmpty()||catalogIndex(ImplantData.id(stack))!=operation.implant()) return false;
            ImplantData.slots(p).remove(s.id());
            // add() discards the stack and reports success for a creative player with no room, so look for room first.
            var inventory=p.getInventory();
            if(inventory.getSlotWithRemainingSpace(stack)<0 && inventory.getFreeSlot()<0 || !inventory.add(stack)) p.drop(stack,false);
        }
        ImplantData.changed(p); p.getInventory().setChanged(); refresh(p); return true;
    }
    private void syncSurgery() {
        surgery.set(0,operation.op().ordinal()); surgery.set(1,operation.busy()?operation.slot().ordinal():0);
        surgery.set(2,operation.elapsed()); surgery.set(3,operation.implant());
    }
    private void sound(Player p,SoundEvent sound,float volume,float pitch) { p.level().playSound(null,pos,sound,SoundSource.BLOCKS,volume,pitch); }
    @Override public void clicked(int slot,int button,ClickType type,Player player) { /* inventory is read-only during surgery */ }
    @Override public ItemStack quickMoveStack(Player p,int index) {return ItemStack.EMPTY;}
    @Override public void removed(Player p) {
        super.removed(p);
        if(p.level().isClientSide) return;
        // Cancel before looking at the chamber: it may already have released a dead or departed player, or be gone.
        if(operation.busy()) { operation.clear(); syncSurgery(); sound(p,SoundEvents.PISTON_CONTRACT,.4f,.8f); }
        var be=chamber(p);
        if(be!=null && be.owns(p)) { be.endSurgery(false); be.release(); }
    }
}
