package net.messer.augment;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ChamberSyncTest {
    private static final RegistryAccess REGISTRIES=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static ChamberEntity idle(){return new ChamberEntity(BlockPos.ZERO,Augment.CHAMBER.get().defaultBlockState());}
    /** @param implant a catalog index, -1 when the implant is unknown */
    private static ChamberEntity operating(int implant){
        var be=idle();be.surgery=new Surgery();be.patient=new UUID(1,2);
        be.surgery.start(Surgery.Op.REMOVE,BodySlot.L_LEG,implant);for(int i=0;i<20;i++)be.surgery.tick();
        return be;
    }
    private static WatchedSurgery received(ChamberEntity be){var w=new WatchedSurgery();ChamberEntity.read(be.getUpdateTag(REGISTRIES).getCompound("surgery"),w);return w;}

    @Test void idleChamberStillSendsItsSurgery(){
        // Clients ignore an empty tag, and would never learn that a surgery ended.
        var tag=idle().getUpdateTag(REGISTRIES);
        assertTrue(tag.contains("surgery"));assertFalse(tag.getCompound("surgery").hasUUID("patient"));assertFalse(received(idle()).active());
    }
    @Test void surgeryIsNeverSaved(){
        assertFalse(operating(7).saveWithFullMetadata(REGISTRIES).contains("surgery"));assertFalse(operating(7).saveWithoutMetadata(REGISTRIES).contains("surgery"));
    }
    @Test void clientReceivesTheRunningSurgery(){
        for(int implant:new int[]{-1,0,ImplantCatalog.ALL.size()-1}){
            var be=operating(implant);var w=received(be);
            assertEquals(Surgery.Op.REMOVE,w.op());assertEquals(BodySlot.L_LEG,w.slot());assertEquals(implant,w.implant());assertEquals(20,w.ticks(0));
            assertEquals(new UUID(1,2),be.getUpdateTag(REGISTRIES).getCompound("surgery").getUUID("patient"));
        }
    }
}
