package ccnames;

import ccnames.Layout.Power;
import dan200.computercraft.shared.computer.blocks.BlockComputer;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.peripheral.modem.wired.BlockCable;
import dan200.computercraft.shared.peripheral.modem.wired.BlockWiredModemFull;
import dan200.computercraft.shared.peripheral.modem.wired.TileCable;
import dan200.computercraft.shared.peripheral.modem.wired.TileWiredModemFull;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import java.util.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix4f;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLevelLastEvent;
import net.minecraftforge.client.ClientRegistry;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid=CCNames.ID,value=Dist.CLIENT)
public final class ClientLabels {
    private static final int COMPUTER=0xFF89D6FF,TURTLE=0xFF83F5BC,LINK=0xFFFFD084,UNKNOWN=0xFFB2BDCB;
    private static final KeyMapping KEY=new KeyMapping("key.ccnames.mode",297,"category.ccnames");
    private enum Mode { NEARBY,FOCUS,OFF }
    private static Mode mode=Mode.NEARBY;
    private static ClientLevel world;
    private static CCNames.Snapshot snapshot;
    private static int age,tick;
    private static boolean dirty=true;
    private static final Map<BlockPos,Tag> tags=new LinkedHashMap<>();
    private static final Map<BlockPos,List<Tag>> byModem=new HashMap<>();
    private static List<Tag> visible=List.of();
    private static Matrix4f projection;
    private static Vec3 camera;

    @Mod.EventBusSubscriber(modid=CCNames.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> ClientRegistry.registerKeyBinding(KEY));
            CCNames.receive=ClientLabels::accept;
        }
    }
    private static void reset(ClientLevel level) {
        world=level;snapshot=null;projection=null;dirty=true;tags.clear();byModem.clear();visible=List.of();
    }
    private static void accept(CCNames.Snapshot packet,Connection connection) {
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null||mc.getConnection()==null||mc.getConnection().getConnection()!=connection||
            !mc.level.dimension().location().equals(packet.dimension()))return;
        if(world!=mc.level)reset(mc.level);
        snapshot=packet;age=0;dirty=true;
    }
    private static String tr(String key){return new TranslatableComponent("ccnames."+key).getString();}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.level!=world)reset(mc.level);
        if(world==null||mc.player==null)return;
        while(KEY.consumeClick()) {
            mode=Mode.values()[(mode.ordinal()+1)%Mode.values().length];
            mc.player.displayClientMessage(new TranslatableComponent("ccnames."+mode.name().toLowerCase(Locale.ROOT)),true);dirty=true;
        }
        if(mc.isPaused())return;
        if(snapshot!=null&&++age>100){snapshot=null;dirty=true;}
        if(mode!=Mode.OFF&&(++tick%5==0||dirty)){refresh(mc);dirty=false;}
    }
    private record Line(String brief,String full,int color,Power power) {
        Line(String brief,String full,int color){this(brief,full,color,Power.NONE);}
        int width(String text){return Minecraft.getInstance().font.width(text)+12+power.gap();}
    }
    private static final class Tag {
        final BlockPos pos;final List<Line> lines=new ArrayList<>();final List<BlockPos> modems=new ArrayList<>();
        Tag(BlockPos pos){this.pos=pos;}
        void link(BlockPos modem,String name) {
            if(!modems.contains(modem)){modems.add(modem);byModem.computeIfAbsent(modem,k->new ArrayList<>()).add(this);}
            if(name==null)lines.add(new Line(tr("connected"),tr("unavailable"),UNKNOWN));
            else lines.add(new Line(Layout.shortName(name),name,LINK));
        }
    }
    private static Tag tag(BlockPos pos){return tags.computeIfAbsent(pos,Tag::new);}
    private static void refresh(Minecraft mc) {
        tags.clear();byModem.clear();Map<BlockPos,List<CCNames.Link>> names=new HashMap<>();
        if(snapshot!=null)for(var link:snapshot.links())names.computeIfAbsent(link.modem(),k->new ArrayList<>()).add(link);
        CCNames.nearby(world.getChunkSource(),mc.player.blockPosition(),be->{
            BlockPos pos=be.getBlockPos();
            if(be instanceof TileComputerBase computer) {
                boolean turtle=computer instanceof TileTurtle;int id=computer.getComputerID();
                String text=tr(turtle?"turtle":"computer")+" "+(id<0?tr("unassigned"):"#"+id);
                Power power=turtle?Power.turtle(id,snapshot==null?null:snapshot.turtles().get(pos)):
                    Power.computer(computer.getBlockState().getValue(BlockComputer.STATE));
                tag(pos).lines.add(0,new Line(text,text,turtle?TURTLE:COMPUTER,power));
            } else if(be instanceof TileCable cable) {
                var face=CCNames.activeFace(cable);if(face==null)return;
                BlockPos target=pos.relative(face);if(!world.hasChunkAt(target))return;
                String name=null;for(var link:names.getOrDefault(pos,List.of()))if(link.side()==face)name=link.name();
                tag(target).link(pos,name);
            } else if(be instanceof TileWiredModemFull full&&CCNames.active(full)) {
                var links=names.get(pos);if(links==null)tag(pos).link(pos,null);
                else for(var link:links)if(world.hasChunkAt(link.device()))tag(link.device()).link(pos,link.name());
            }
        });
        if(mode==Mode.FOCUS){visible=List.of();return;}
        Vec3 eye=mc.gameRenderer.getMainCamera().getPosition();
        var ordered=new ArrayList<>(tags.values());ordered.sort(Comparator.comparingDouble(t->eye.distanceToSqr(Vec3.atCenterOf(t.pos))));
        var result=new ArrayList<Tag>();
        for(Tag t:ordered)if(clear(mc,eye,t.pos,t)||t.modems.stream().anyMatch(p->clear(mc,eye,p,t)))result.add(t);
        visible=result;
    }
    private static boolean clear(Minecraft mc,Vec3 eye,BlockPos end,Tag t) {
        var hit=world.clip(new ClipContext(eye,Vec3.atCenterOf(end),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player));
        return hit.getType()==HitResult.Type.MISS||hit.getBlockPos().equals(t.pos)||t.modems.contains(hit.getBlockPos());
    }
    @SubscribeEvent public static void view(RenderLevelLastEvent event) {
        if(mode!=Mode.NEARBY)return;
        Minecraft mc=Minecraft.getInstance();camera=mc.gameRenderer.getMainCamera().getPosition();
        projection=new Matrix4f(event.getProjectionMatrix());projection.multiply(event.getPoseStack().last().pose());
    }
    @SubscribeEvent public static void render(RenderGameOverlayEvent.Post event) {
        Minecraft mc=Minecraft.getInstance();
        if(event.getType()!=RenderGameOverlayEvent.ElementType.ALL||mode==Mode.OFF||world==null||world!=mc.level||mc.player==null||
            mc.options.hideGui||mc.screen!=null||tags.isEmpty())return;
        PoseStack pose=event.getMatrixStack();int w=event.getWindow().getGuiScaledWidth(),h=event.getWindow().getGuiScaledHeight();
        var focus=new LinkedHashSet<Tag>();
        if(mc.hitResult instanceof BlockHitResult hit&&hit.getType()==HitResult.Type.BLOCK) {
            BlockPos pos=hit.getBlockPos();if(tags.containsKey(pos))focus.add(tags.get(pos));focus.addAll(byModem.getOrDefault(pos,List.of()));
        }
        List<Layout.Box> busy=new ArrayList<>();busy.add(new Layout.Box(w/2-6,h/2-6,w/2+6,h/2+6));
        if(!focus.isEmpty()) {
            List<Line> lines=new ArrayList<>();for(var t:focus)lines.addAll(t.lines);int y=h/2+14;
            for(var line:lines){if(y+13>h-30)break;int width=line.width(line.full);var box=new Layout.Box((w-width)/2,y,(w-width)/2+width,y+13);draw(pose,box,line.full,line);busy.add(box);y+=14;}
        }
        if(mode!=Mode.NEARBY||projection==null)return;
        for(var t:visible) {
            if(focus.contains(t))continue;
            Vec3 p=Vec3.atCenterOf(t.pos).subtract(camera);
            var xy=Layout.project(projection,p.x,p.y,p.z,w,h);if(xy==null)continue;
            int width=0;for(var line:t.lines)width=Math.max(width,line.width(line.brief));
            var box=Layout.place(xy,width,t.lines.size()*13,w,h,busy);boolean compact=box==null;
            if(compact){width=0;for(var line:t.lines)width=Math.max(width,line.width(Layout.numberOnly(line.brief)));box=Layout.place(xy,width,t.lines.size()*13,w,h,busy);if(box==null)continue;}
            busy.add(box);int y=box.top();
            for(var line:t.lines){draw(pose,new Layout.Box(box.left(),y,box.right(),y+13),compact?Layout.numberOnly(line.brief):line.brief,line);y+=13;}
            int anchor=Math.max(box.top(),Math.min(box.bottom(),xy.y()));
            if(Math.abs(anchor-xy.y())>=3&&(Math.abs(xy.x()-w/2)>6||Math.abs(xy.y()-h/2)>24)) {
                int color=t.lines.get(0).color;fill(pose,xy.x(),Math.min(anchor,xy.y()),xy.x()+1,Math.max(anchor,xy.y()),0x99000000|(color&0xffffff));fill(pose,xy.x()-1,xy.y()-1,xy.x()+2,xy.y()+2,color);
            }
        }
    }
    private static void draw(PoseStack pose,Layout.Box box,String text,Line line) {
        int x=box.left(),y=box.top(),color=line.color;fill(pose,x,y,box.right(),box.bottom(),0xDD0B1420);fill(pose,x,y,x+2,box.bottom(),color);
        if(line.power!=Power.NONE){fill(pose,x+6,y+2,x+15,y+11,line.power.color);fill(pose,x+8,y+4,x+13,y+9,0xFF0B1420);}
        Minecraft.getInstance().font.draw(pose,text,x+6+line.power.gap(),y+2,color);
    }
    private static void fill(PoseStack pose,int left,int top,int right,int bottom,int color){GuiComponent.fill(pose,left,top,right,bottom,color);}
}
