package net.messer.augment.client;

import net.messer.augment.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Mth;
import java.util.*;

public final class ChamberScreen extends AbstractContainerScreen<ChamberMenu> {
    private BodySlot selected=BodySlot.HEAD;
    /** The part the player chose to look at; null is the full body. */
    private BodySlot view;
    private final ChamberModelView model=new ChamberModelView();
    private int page,leftWidth,rows;
    private long openedAt;
    private final List<Button> installButtons=new ArrayList<>(),slotButtons=new ArrayList<>();
    private Button remove,previousPage,nextPage;
    /** The running surgery, or the last one while its arms fold away; otherwise null. */
    private SurgeryScene scene;
    private int clock,lastElapsed;
    private float lastFrame;
    public ChamberScreen(ChamberMenu menu,Inventory inv,Component title){super(menu,inv,title);}
    @Override protected void init(){
        imageWidth=Math.min(620,width-16);imageHeight=Math.min(360,height-16);
        super.init();leftWidth=(int)(imageWidth*.4);rows=Math.max(2,(imageHeight-110)/34);
        if(openedAt==0)openedAt=System.currentTimeMillis();
        widgets();
    }
    private List<ImplantCatalog.Definition> choices(){return ImplantCatalog.ALL.stream().filter(d->d.fits(selected)).toList();}
    private int installed(){return menu.implants.get(selected.ordinal())-1;}
    private void widgets(){
        clearWidgets(); installButtons.clear(); slotButtons.clear();
        int slotY=topPos+imageHeight-124;
        BodySlot[] displayOrder={BodySlot.HEAD,BodySlot.TORSO,BodySlot.R_EYE,BodySlot.L_EYE,BodySlot.R_ARM,BodySlot.L_ARM,BodySlot.R_HAND,BodySlot.L_HAND,BodySlot.R_LEG,BodySlot.L_LEG};
        for(int i=0;i<displayOrder.length;i++){
            var s=displayOrder[i];int x=leftPos+10+(i%2)*(leftWidth-20)/2,y=slotY+(i/2)*19;
            slotButtons.add(addRenderableWidget(Button.builder(Component.literal((s==selected?"> ":"")+s.label),b->{view=view==s?null:s;selected=s;page=0;widgets();}).bounds(x,y,(leftWidth-24)/2,17).build()));
        }
        var list=choices();page=Mth.clamp(page,0,Math.max(0,(list.size()-1)/rows));
        for(int i=0;i<rows && page*rows+i<list.size();i++) {
            var d=list.get(page*rows+i);int index=ImplantCatalog.ALL.indexOf(d);
            var button=addRenderableWidget(Button.builder(Component.literal("Install"),b->{minecraft.gameMode.handleInventoryButtonClick(menu.containerId,selected.ordinal());minecraft.gameMode.handleInventoryButtonClick(menu.containerId,32+index);}).bounds(leftPos+imageWidth-60,topPos+61+i*34,49,18).build());
            installButtons.add(button);
        }
        remove=addRenderableWidget(Button.builder(Component.literal("Remove implant"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,10+selected.ordinal())).bounds(leftPos+leftWidth+10,topPos+imageHeight-47,115,18).build());
        previousPage=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;widgets();}).bounds(leftPos+imageWidth-58,topPos+imageHeight-47,20,18).build());
        nextPage=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;widgets();}).bounds(leftPos+imageWidth-32,topPos+imageHeight-47,20,18).build());
        addRenderableWidget(Button.builder(Component.literal("Finish & exit"),b->onClose()).bounds(leftPos+imageWidth-100,topPos+imageHeight-23,90,17).build());
        updateButtons();
    }
    private Surgery.Op operation(){return Surgery.Op.values()[menu.surgery.get(0)];}
    /** Only Finish & exit stays usable during surgery and while the arms fold away. */
    private void updateButtons(){
        boolean idle=operation()==Surgery.Op.NONE&&scene==null;var list=choices();
        for(var b:slotButtons)b.active=idle;
        for(int i=0;i<installButtons.size();i++){var d=list.get(page*rows+i);installButtons.get(i).active=idle&&installed()<0&&owned(d.id())>0&&canInstall(d);}
        remove.active=idle&&installed()>=0;
        previousPage.active=idle&&page>0;nextPage.active=idle&&(page+1)*rows<list.size();
    }
    private int owned(String id){int n=0;for(var s:minecraft.player.getInventory().items)if(s.is(Augment.IMPLANTS.get(id).get()))n+=s.getCount();return n;}
    private boolean canInstall(ImplantCatalog.Definition d){return ImplantLoadout.canInstall(menu.loadout(),selected,d.id());}
    /** The row under the mouse on this page, its Install button included, or -1. */
    private int hoveredRow(int mx,int my){
        if(mx<leftPos+leftWidth+8 || mx>=leftPos+imageWidth-9 || my<topPos+57)return -1;
        int row=(my-topPos-57)/34;
        return row<rows&&page*rows+row<choices().size()?row:-1;
    }
    /** Aims the model and returns the implants to draw: the worn ones, plus the hovered one. A surgery draws its own. */
    private CompoundTag aim(int mx,int my){
        var worn=new CompoundTag();menu.loadout().forEach((s,id)->worn.putString(s.id(),id));
        int row=hoveredRow(mx,my);
        BodySlot focus=view;String shown=null;
        if(scene!=null){focus=scene.slot();shown=scene.implant();}
        else if(row>=0){focus=selected;shown=choices().get(page*rows+row).id();worn.putString(focus.id(),shown);}
        model.focus(focus,shown!=null&&ImplantModels.onBack(shown,focus.id()),scene);
        return worn;
    }
    @Override protected void containerTick(){super.containerTick();clock++;updateButtons();}
    /** Brings the scene up to this frame. The synced ticks only bound it, because they arrive unevenly and the arms must move smoothly. */
    private void updateScene(){
        float now=clock+minecraft.getTimer().getGameTimeDeltaPartialTick(false),passed=Math.max(0,now-lastFrame);lastFrame=now;
        var op=operation();int elapsed=menu.surgery.get(2);
        // The values of a new surgery arrive one by one; by its first tick all of them are here.
        if(op!=Surgery.Op.NONE&&elapsed>0){
            var slot=BodySlot.values()[menu.surgery.get(1)];int index=menu.surgery.get(3);
            String implant=index>=0&&index<ImplantCatalog.ALL.size()?ImplantCatalog.ALL.get(index).id():null;
            boolean same=scene!=null&&scene.ended()<0&&scene.op()==op&&scene.slot()==slot&&Objects.equals(scene.implant(),implant)&&elapsed>=lastElapsed;
            float ticks=same?Mth.clamp(scene.ticks()+passed,elapsed-1,elapsed+2):elapsed;
            scene=new SurgeryScene(op,slot,implant,Math.min(ticks,Surgery.duration(op)),-1,false,true);lastElapsed=elapsed;
        } else if(scene!=null&&scene.ended()<0){
            // The implants are synced before the surgery, so they already show how it ended.
            boolean done=Objects.equals(menu.loadout().get(scene.slot()),scene.op()==Surgery.Op.INSTALL?scene.implant():null);
            scene=new SurgeryScene(scene.op(),scene.slot(),scene.implant(),done?Surgery.duration(scene.op()):scene.ticks(),0,done,true);
        } else if(scene!=null){
            float ended=scene.ended()+passed;
            scene=ended<Surgery.FOLD_TICKS?new SurgeryScene(scene.op(),scene.slot(),scene.implant(),scene.ticks(),ended,scene.done(),true):null;
        }
    }
    /** Scan line and progress while operating; otherwise the implant count and the preview label. */
    private void panelOverlay(GuiGraphics g,int x1,int y1,int x2,int y2,boolean previewing){
        g.pose().pushPose();g.pose().translate(0,0,300); // over the model
        if(scene==null||scene.ended()>=0){
            String count="BODY / "+countInstalled()+" OF 10";
            g.drawString(font,count,x1+3,y1+3,0xff76aab4,false);
            if(previewing){
                int labelX=x2-3-font.width("PREVIEW"),labelY=labelX<x1+9+font.width(count)?y1+14:y1+3; // a narrow panel puts it below the count
                g.drawString(font,"PREVIEW",labelX,labelY,0xffffc857,false);
            }
        } else {
            var op=scene.op();float ticks=scene.ticks();int lineY=y1+(int)(ticks%20/20*(y2-y1));
            g.fill(x1,Math.max(y1,lineY-6),x2,lineY,0x3364e8d3);g.fill(x1,lineY,x2,lineY+1,0xff64e8d3);
            float done=ticks/Surgery.duration(op);
            status(g,op,(int)(done*100),x1+3,y1+3,x2-x1-6);
            g.fill(x1,y2-2,x1+(int)((x2-x1)*done),y2,0xff64e8d3);
        }
        g.pose().popPose();
    }
    /** "INSTALLING NAME 40%": a long name is cut short, and a very narrow panel moves it to a second line. */
    private void status(GuiGraphics g,Surgery.Op op,int percent,int x,int y,int width){
        int index=menu.surgery.get(3);
        String name=index>=0&&index<ImplantCatalog.ALL.size()?ImplantCatalog.ALL.get(index).name().toUpperCase(Locale.ROOT):"IMPLANT";
        String verb=op==Surgery.Op.INSTALL?"INSTALLING":"REMOVING",amount=" "+percent+"%";
        int room=width-font.width(verb+" "+" 100%"); // sized for 100% so the name does not change as the number grows
        boolean oneLine=font.width(name)<=room || room>=48;
        g.drawString(font,oneLine?verb+" "+shorten(name,room)+amount:verb+amount,x,y,0xff64e8d3,false);
        if(!oneLine)g.drawString(font,shorten(name,width),x,y+11,0xff64e8d3,false);
    }
    private String shorten(String text,int width){
        return font.width(text)<=width?text:font.plainSubstrByWidth(text,width-font.width("...")).stripTrailing()+"...";
    }
    @Override protected void renderBg(GuiGraphics g,float delta,int mx,int my){
        int x=leftPos,y=topPos,w=imageWidth,h=imageHeight;
        g.fill(x-1,y-1,x+w+1,y+h+1,0xff3bdaca);g.fill(x,y,x+w,y+h,0xff09151e);
        g.fill(x+1,y+1,x+w-1,y+29,0xff112833);g.fill(x+leftWidth,y+35,x+leftWidth+1,y+h-28,0xff2b4853);
        g.drawString(font,"AUGMENT / MODIFICATION CHAMBER",x+10,y+11,0xffbdf9ef,false);
        var loadout=menu.loadout();int draw=ImplantLoadout.draw(loadout),supply=ImplantLoadout.supply(loadout);
        String power="POWER "+draw+" / "+supply;int powerColor=draw>supply?0xffff6b6b:draw==supply?0xffffc857:0xff64e8d3,powerX=x+w-10-font.width(power);
        g.drawString(font,power,powerX,y+11,powerColor,false);g.fill(powerX,y+24,x+w-10,y+26,powerColor);
        int panelBottom=y+h-130;
        g.fill(x+10,y+37,x+leftWidth-10,panelBottom,0xff10222c);
        for(int line=y+39;line<panelBottom;line+=10)g.fill(x+11,line,x+leftWidth-11,line+1,0xff15303c);
        float zoom=Mth.clamp((System.currentTimeMillis()-openedAt)/650f,0,1);zoom=zoom*zoom*(3-2*zoom);
        float modelScale=Math.max(18,Math.min(68,(h-185)/2.1f))*(.6f+.4f*zoom);
        updateScene();
        if(minecraft.player!=null)model.render(g,x+10,y+37,x+leftWidth-10,panelBottom,modelScale,mx,my,minecraft.player,aim(mx,my),scene);
        panelOverlay(g,x+10,y+37,x+leftWidth-10,panelBottom,scene==null&&hoveredRow(mx,my)>=0);
        int rx=x+leftWidth+10;
        String current=installed()>=0?ImplantCatalog.ALL.get(installed()).name():"Empty";
        g.drawString(font,font.plainSubstrByWidth(selected.label.toUpperCase(Locale.ROOT)+" / "+current,w-leftWidth-20),rx,y+38,0xff64e8d3,false);
        var list=choices();
        for(int row=0;row<rows && page*rows+row<list.size();row++){
            var d=list.get(page*rows+row);int ry=y+57+row*34;boolean isInstalled=installed()==ImplantCatalog.ALL.indexOf(d);
            g.fill(rx-2,ry,x+w-9,ry+31,isInstalled?0xff153d3e:0xff122631);
            g.renderItem(new ItemStack(Augment.IMPLANTS.get(d.id()).get()),rx+2,ry+6);
            String label=font.plainSubstrByWidth(d.name(),w-leftWidth-91);
            g.drawString(font,label,rx+23,ry+5,0xffe3f2f2,false);
            int owned=owned(d.id());boolean blocked=installed()<0&&owned>0&&!canInstall(d);
            String cost=d.supply()>0?"+"+d.supply()+" supply":d.power()+" power";
            String stock="In inventory: "+owned+"  |  "+cost;
            if(font.width(stock)>w-leftWidth-95)stock="x"+owned+"  |  "+cost; // short form so the Install button never covers the cost
            g.drawString(font,isInstalled?"INSTALLED":stock,rx+23,ry+17,isInstalled?0xff5ff6c8:blocked?0xffff6b6b:0xff80a2af,false);
        }
        if(list.isEmpty())g.drawString(font,"No compatible implants",rx,y+68,0xff8ba8b3,false);
        if(draw>supply){
            var warning=font.split(Component.literal("Over power limit: bonuses paused. Remove implants to install more."),w-118);
            for(int i=0;i<warning.size();i++)g.drawString(font,warning.get(i),x+10,y+h-14-warning.size()*9/2+i*9,powerColor,false);
        } else g.drawString(font,"Hover for implant details.",x+10,y+h-18,0xff73909e,false);
    }
    private int countInstalled(){int n=0;for(int i=0;i<10;i++)if(menu.implants.get(i)>0)n++;return n;}
    @Override protected void renderLabels(GuiGraphics g,int x,int y){}
    @Override public void render(GuiGraphics g,int mx,int my,float delta){
        super.render(g,mx,my,delta);
        int row=hoveredRow(mx,my);
        if(row>=0 && mx<leftPos+imageWidth-64){
            var d=choices().get(page*rows+row);var text=new ArrayList<net.minecraft.util.FormattedCharSequence>();
            text.add(Component.literal(d.name()).withStyle(net.minecraft.ChatFormatting.AQUA).getVisualOrderText());
            for(String line:d.description().split("\n"))if(!line.isBlank())text.addAll(font.split(Component.literal(line),Math.min(230,width-30)));
            for(var line:Augment.powerLines(d))text.addAll(font.split(line,Math.min(230,width-30)));
            g.renderTooltip(font,text,mx,my);
        }
    }
    @Override public boolean isPauseScreen(){return false;}
}
