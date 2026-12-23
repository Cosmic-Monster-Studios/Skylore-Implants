package net.messer.augment;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.sounds.*;
import java.util.*;
public final class ChamberEntity extends BlockEntity {
    private UUID occupant;
    private int elapsed, cooldown;
    private boolean menuOpened;
    public float door,previousDoor;
    /** Server side: the surgery running in here or null, and how the latest one ended. Never saved. */
    Surgery surgery;
    private boolean surgeryDone;
    /** Client side: the same surgery as this client counts it. */
    public final WatchedSurgery watched=new WatchedSurgery();
    /** Whoever the latest surgery is on, and on the client their size when they last stood in here. */
    UUID patient;
    private float patientScale=1;
    /** Client-side chambers at work, or folding their arms, by patient. In single player the server's chambers must stay out. */
    private static final Map<UUID,ChamberEntity> OPERATING=new HashMap<>();
    public ChamberEntity(BlockPos p,BlockState s) {super(Augment.CHAMBER_ENTITY.get(),p,s);}
    public boolean owns(Player p) {return p.getUUID().equals(occupant);}
    public void openMenu(Player p) {
        if(p instanceof ServerPlayer sp && owns(p) && elapsed>=28 && !menuOpened) {
            menuOpened=true; Platform.sync.accept(sp);
            // The robot arms work on someone who stands straight and faces the door.
            sp.connection.teleport(sp.getX(),sp.getY(),sp.getZ(),getBlockState().getValue(ChamberBlock.FACING).toYRot(),0);
            sp.openMenu(new SimpleMenuProvider((id,inv,who)->new ChamberMenu(id,inv,worldPosition),Component.translatable("screen.augment.chamber")));
        }
    }
    public void release() {
        if(level==null||level.isClientSide)return;
        endSurgery(false);
        occupant=null; elapsed=0; menuOpened=false; cooldown=40;
        setClosed(false);
    }
    /** Shows everyone near the surgery that this player's menu runs. */
    public void beginSurgery(ServerPlayer p,Surgery s) {surgery=s; patient=p.getUUID(); surgeryDone=false; sendSurgery();}
    /** Does nothing if none is running. */
    public void endSurgery(boolean done) {
        if(surgery==null)return;
        surgery=null; surgeryDone=done; sendSurgery();
    }
    private void sendSurgery() {level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    /** Client side: the chamber working on this player, or null once it is gone or its arms are folded. */
    public static ChamberEntity operatingOn(UUID player) {return OPERATING.get(player);}
    /** Client side: when the player leaves the level these are in. */
    public static void forgetOperating() {OPERATING.clear();}
    /** Client side: outlasts the patient, so that arms folding after they left do not jump. */
    public float patientScale() {return patientScale;}
    private void measurePatient() {if(level.getPlayerByUUID(patient) instanceof Player p && holds(p))patientScale=p.getScale();}
    /** Whether this player stands where the robot arms work. A dead one falls over, and would take the implant along. */
    public boolean holds(Player p) {return p.isAlive() && p.level()==level && p.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY(),worldPosition.getZ()+.5)<=1;}
    /** Client side: whether this player is in a chamber whose door is not fully open, where the robot arms may be at work on them. */
    public static boolean shutIn(Player p) {
        var state=p.level().getBlockState(p.blockPosition());
        return state.is(Augment.CHAMBER.get()) && p.level().getBlockEntity(p.blockPosition()) instanceof ChamberEntity c && (state.getValue(ChamberBlock.CLOSED) || c.door>0) && c.holds(p);
    }
    private void tickWatched() {
        if(!watched.active())return;
        watched.tick();
        if(watched.active())measurePatient(); else OPERATING.remove(patient,this);
    }
    /**
     * Client side: turns the body of whoever is shut in here to the door. Vanilla lets it stay up to 50 degrees from the head.
     * Players tick before this, so it wins over vanilla, and someone still looking elsewhere is left alone so that the two do not fight.
     */
    private void faceDoor(BlockState state) {
        if(!state.getValue(ChamberBlock.CLOSED))return;
        float door=state.getValue(ChamberBlock.FACING).toYRot();
        for(var p:level.players())
            if(p.blockPosition().equals(worldPosition) && holds(p) && Math.abs(net.minecraft.util.Mth.wrapDegrees(p.getYRot()-door))<=50)p.yBodyRot=net.minecraft.util.Mth.rotLerp(.3f,p.yBodyRot,door);
    }
    @Override public void setRemoved() {
        super.setRemoved();
        if(level!=null && level.isClientSide)OPERATING.remove(patient,this);
    }
    private void setClosed(boolean closed) {
        if(level==null||!level.getBlockState(worldPosition).is(Augment.CHAMBER.get()))return;
        level.setBlock(worldPosition,level.getBlockState(worldPosition).setValue(ChamberBlock.CLOSED,closed),3);
        var top=level.getBlockState(worldPosition.above());
        if(top.is(Augment.CHAMBER.get()))level.setBlock(worldPosition.above(),top.setValue(ChamberBlock.CLOSED,closed),3);
        level.playSound(null,worldPosition,closed?SoundEvents.IRON_DOOR_CLOSE:SoundEvents.IRON_DOOR_OPEN,SoundSource.BLOCKS,.65f,.8f);
        setChanged();
    }
    public static void tick(Level level,BlockPos pos,BlockState state,ChamberEntity be) {
        be.previousDoor=be.door;
        be.door=net.minecraft.util.Mth.clamp(be.door+(state.getValue(ChamberBlock.CLOSED)?1f:-1f)/28f,0,1);
        if(level.isClientSide) {be.tickWatched();be.faceDoor(state);return;}
        if(be.cooldown>0)be.cooldown--;
        if(be.occupant!=null) {
            Player player=level.getPlayerByUUID(be.occupant);
            if(player==null||!player.isAlive()||player.isSpectator()||player.distanceToSqr(pos.getX()+.5,pos.getY(),pos.getZ()+.5)>4 || (be.menuOpened && !(player.containerMenu instanceof ChamberMenu))) {be.release();return;}
            be.elapsed++; be.openMenu(player);
            if(player instanceof ServerPlayer sp && sp.containerMenu instanceof ChamberMenu menu && menu.pos.equals(pos))menu.tickSurgery(sp);
            return;
        }
        // A saved closed state has no persistent lock; recover after restart/chunk load.
        if(state.getValue(ChamberBlock.CLOSED)) {be.setClosed(false);return;}
        if(be.cooldown>0)return;
        var box=new AABB(pos.getX()+.18,pos.getY(),pos.getZ()+.18,pos.getX()+.82,pos.getY()+1.94,pos.getZ()+.82);
        var players=level.getEntitiesOfClass(Player.class,box,p->p.isAlive()&&!p.isSpectator()&&!p.isPassenger());
        if(players.size()!=1)return;
        var p=players.get(0);
        if(Math.abs(p.getX()-pos.getX()-.5)>.15 || Math.abs(p.getZ()-pos.getZ()-.5)>.15 || p.containerMenu!=p.inventoryMenu)return;
        // Do not close on another entity standing in the entrance.
        if(level.getEntities(p,new AABB(pos).expandTowards(0,1,0),e->e instanceof net.minecraft.world.entity.LivingEntity).size()>0)return;
        be.occupant=p.getUUID(); be.elapsed=0; be.menuOpened=false;
        ((ServerPlayer)p).teleportTo(pos.getX()+.5,pos.getY()+.063,pos.getZ()+.5);
        be.setClosed(true);
    }
    @Override protected void saveAdditional(CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries) {super.saveAdditional(tag,registries);}
    /** The surgery is always in it, because clients ignore an empty tag. */
    @Override public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        var tag=saveWithoutMetadata(registries); var s=new CompoundTag();
        boolean running=surgery!=null && surgery.busy();
        s.putByte("op",(byte)(running?surgery.op():Surgery.Op.NONE).ordinal()); s.putByte("slot",(byte)(running?surgery.slot().ordinal():0));
        s.putByte("elapsed",(byte)(running?surgery.elapsed():0)); s.putShort("implant",(short)(running?surgery.implant():0)); s.putBoolean("done",surgeryDone);
        if(running)s.putUUID("patient",patient);
        tag.put("surgery",s); return tag;
    }
    @Override protected void loadAdditional(CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag,registries);
        if(level==null||!level.isClientSide||!tag.contains("surgery"))return;
        var s=tag.getCompound("surgery"); read(s,watched);
        if(!s.hasUUID("patient"))return;
        var next=s.getUUID("patient");
        if(!next.equals(patient)) {OPERATING.remove(patient,this); patient=next; patientScale=1;}
        OPERATING.put(patient,this); measurePatient();
    }
    static void read(CompoundTag s,WatchedSurgery watched) {
        watched.update(Surgery.Op.values()[s.getByte("op")],BodySlot.values()[s.getByte("slot")],s.getShort("implant"),s.getByte("elapsed"),s.getBoolean("done"));
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {return ClientboundBlockEntityDataPacket.create(this);}
}
