package net.messer.augment.client;

import net.messer.augment.Augment;
import com.google.gson.*;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** The implant geometry in assets/augment/implant_models, in ModelPart space and measured in blocks. */
final class ImplantModels {
    record Quad(float[][] v,float[] uv,float[] n){}
    record Slot(String part,List<Quad> quads){
        /** The middle of its box. */
        Vector3f center(){
            Vector3f min=new Vector3f(Float.MAX_VALUE),max=new Vector3f(-Float.MAX_VALUE),point=new Vector3f();
            for(var q:quads)for(var v:q.v){point.set(v);min.min(point);max.max(point);}
            return min.add(max).mul(.5f);
        }
    }
    record Model(ResourceLocation texture,ResourceLocation glow,Map<String,Slot> slots){}
    private static final Map<String,Optional<Model>> MODELS=new HashMap<>();

    /** The implant's model, or null if it has none. */
    static Model get(String implantId){return MODELS.computeIfAbsent(implantId,ImplantModels::load).orElse(null);}

    private static Optional<Model> load(String id){
        try(var in=ImplantModels.class.getResourceAsStream("/assets/augment/implant_models/"+id+".json")){
            if(in==null)return Optional.empty();
            var json=JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
            var gson=new Gson();var slots=new HashMap<String,Slot>();
            for(var e:json.getAsJsonObject("slots").entrySet()){
                var o=e.getValue().getAsJsonObject();
                slots.put(e.getKey(),new Slot(o.get("part").getAsString(),List.of(gson.fromJson(o.get("quads"),Quad[].class))));
            }
            var tex=ResourceLocation.fromNamespaceAndPath(Augment.ID,"textures/implant/"+id+".png");
            var glow=json.get("glow").getAsBoolean()?ResourceLocation.fromNamespaceAndPath(Augment.ID,"textures/implant/"+id+"_glow.png"):null;
            return Optional.of(new Model(tex,glow,slots));
        }catch(IOException|RuntimeException e){return Optional.empty();}
    }

    private static Slot slot(String implantId,String slotId){var model=get(implantId);return model==null?null:model.slots.get(slotId);}

    /** Whether this implant sits on the back in this slot; false if there is no model. */
    static boolean onBack(String implantId,String slotId){
        var slot=slot(implantId,slotId);
        if(slot==null)return false;
        float z=0;for(var q:slot.quads)for(var v:q.v)z+=v[2];
        return z/(slot.quads.size()*4)>1.5f/16;
    }

    /** The implant's box on a standing player, in {@link ArmRig}'s chamber space; null if there is no model. */
    static ArmRig.Bounds bounds(String implantId,String slotId){
        var slot=slot(implantId,slotId);
        if(slot==null)return null;
        // Where the part rotates about in the vanilla player model, in pixels.
        float[] pivot=switch(slot.part){
            case "right_arm"->new float[]{-5,2};
            case "left_arm"->new float[]{5,2};
            case "right_leg"->new float[]{-1.9f,12};
            case "left_leg"->new float[]{1.9f,12};
            default->new float[]{0,0};
        };
        Vector3f min=new Vector3f(Float.MAX_VALUE),max=new Vector3f(-Float.MAX_VALUE),point=new Vector3f();
        for(var q:slot.quads)for(var v:q.v){
            // Model space has y down and faces the other way; players are drawn at 15/16 scale, one pixel above the floor.
            point.set(-(v[0]*16+pivot[0])*.9375f,1+(24-(v[1]*16+pivot[1]))*.9375f,v[2]*16*.9375f);
            min.min(point);max.max(point);
        }
        return new ArmRig.Bounds(min,max,onBack(implantId,slotId));
    }
}
