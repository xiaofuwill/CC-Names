package ccnames;

import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ComputerState;
import dan200.computercraft.shared.peripheral.modem.wired.BlockCable;
import dan200.computercraft.shared.peripheral.modem.wired.BlockWiredModemFull;
import dan200.computercraft.shared.peripheral.modem.wired.CableModemVariant;
import dan200.computercraft.shared.peripheral.modem.wired.TileCable;
import dan200.computercraft.shared.peripheral.modem.wired.TileWiredModemFull;
import dan200.computercraft.shared.peripheral.modem.wired.WiredModemPeripheral;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod(CCNames.ID)
public final class CCNames {
    static final String ID = "ccnames";
    static final int RANGE = 20, MAX_LINKS = 512, MAX_TURTLES = 512, MAX_NAME = 128;
    private static final String PROTOCOL = "1";
    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(ID, "nearby"), () -> PROTOCOL,
        PROTOCOL::equals, PROTOCOL::equals);
    static BiConsumer<Snapshot, Connection> receive = (packet, connection) -> {};
    private final Map<ServerPlayer, Snapshot> previous = new WeakHashMap<>();

    public CCNames() {
        CHANNEL.messageBuilder(Snapshot.class, 0, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(Snapshot::write).decoder(Snapshot::read)
            .consumer((packet, context) -> {
                var ctx = context.get();
                ctx.enqueueWork(() -> receive.accept(packet, ctx.getNetworkManager()));
                ctx.setPacketHandled(true);
            }).add();
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerTick);
    }

    record Link(BlockPos modem, Direction side, String name) {
        BlockPos device() { return modem.relative(side); }
    }
    record TurtlePower(int id, boolean on) {}
    record Snapshot(ResourceLocation dimension, List<Link> links, Map<BlockPos,TurtlePower> turtles) {
        Snapshot(ResourceLocation dimension, List<Link> links) { this(dimension,links,Map.of()); }
        void write(FriendlyByteBuf buf) {
            buf.writeResourceLocation(dimension).writeVarInt(links.size());
            for (Link link : links) {
                buf.writeBlockPos(link.modem).writeByte(link.side.ordinal());
                buf.writeUtf(link.name, MAX_NAME);
            }
            if (turtles.isEmpty()) return;
            buf.writeVarInt(turtles.size());
            turtles.forEach((pos, power) -> buf.writeBlockPos(pos).writeVarInt(power.id).writeBoolean(power.on));
        }
        static Snapshot read(FriendlyByteBuf buf) {
            var dimension = buf.readResourceLocation();
            int size = buf.readVarInt();
            if (size < 0 || size > MAX_LINKS) throw new IllegalArgumentException("Invalid CC link count");
            var result = new ArrayList<Link>(size);
            var directions = Direction.values();
            for (int i = 0; i < size; i++) {
                BlockPos modem = buf.readBlockPos();
                int face = buf.readUnsignedByte();
                if (face >= directions.length) throw new IllegalArgumentException("Invalid CC modem face");
                result.add(new Link(modem, directions[face], buf.readUtf(MAX_NAME)));
            }
            int count = buf.isReadable() ? buf.readVarInt() : 0;
            if (count < 0 || count > MAX_TURTLES) throw new IllegalArgumentException("Invalid turtle count");
            Map<BlockPos,TurtlePower> turtles = new HashMap<>();
            for (int i = 0; i < count; i++) {
                var pos = buf.readBlockPos();
                var power = new TurtlePower(buf.readVarInt(), buf.readBoolean());
                if (turtles.put(pos,power) != null) throw new IllegalArgumentException("Duplicate turtle position");
            }
            return new Snapshot(dimension,List.copyOf(result),Map.copyOf(turtles));
        }
    }

    static void nearby(ChunkSource chunks, BlockPos center, java.util.function.Consumer<BlockEntity> visit) {
        int x=center.getX(), y=center.getY(), z=center.getZ();
        for (int i=(x-RANGE)>>4; i<=(x+RANGE)>>4; i++) {
            for (int j=(z-RANGE)>>4; j<=(z+RANGE)>>4; j++) {
                LevelChunk chunk=chunks.getChunkNow(i,j);
                if(chunk==null) continue;
                for(var be:chunk.getBlockEntities().values()) {
                    if(be.isRemoved()) continue;
                    BlockPos p=be.getBlockPos();
                    int dy=p.getY()-y;
                    if(Math.abs(dy)>RANGE) continue;
                    int dx=p.getX()-x, dz=p.getZ()-z;
                    if(dx*dx+dy*dy+dz*dz<=RANGE*RANGE) visit.accept(be);
                }
            }
        }
    }

    static Direction activeFace(TileCable cable) {
        CableModemVariant variant=cable.getBlockState().getValue(BlockCable.MODEM);
        return variant.name().endsWith("Peripheral") ? variant.getFacing() : null;
    }
    static boolean active(TileWiredModemFull modem) {
        return modem.getBlockState().getValue(BlockWiredModemFull.PERIPHERAL_ON);
    }
    private static void add(List<Link> links, BlockPos pos, Direction face, WiredModemPeripheral modem) {
        if(modem==null || links.size()>=MAX_LINKS) return;
        Object[] value=modem.getNameLocal();
        if(value!=null && value.length>0 && value[0] instanceof String name && !name.isBlank() && name.length()<=MAX_NAME)
            links.add(new Link(pos,face,name));
    }
    static void collect(BlockEntity be,List<Link> links) {
        if(be instanceof TileCable cable) {
            var face=activeFace(cable);
            if(face!=null) cable.getCapability(dan200.computercraft.shared.Capabilities.CAPABILITY_PERIPHERAL, face)
                .resolve().filter(WiredModemPeripheral.class::isInstance).map(WiredModemPeripheral.class::cast)
                .ifPresent(modem -> add(links,be.getBlockPos(),face,modem));
        } else if(be instanceof TileWiredModemFull full && active(full)) {
            for(Direction face:Direction.values()) full.getCapability(dan200.computercraft.shared.Capabilities.CAPABILITY_PERIPHERAL, face)
                .resolve().filter(WiredModemPeripheral.class::isInstance).map(WiredModemPeripheral.class::cast)
                .ifPresent(modem -> add(links,be.getBlockPos(),face,modem));
        }
    }
    private void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
            || player.tickCount%10!=0 || player.connection==null) return;
        Connection connection=player.connection.connection;
        if(!connection.isMemoryConnection() && !CHANNEL.isRemotePresent(connection)) return;
        var level=(net.minecraft.server.level.ServerLevel)player.level;
        var links=new ArrayList<Link>();
        var turtles=new HashMap<BlockPos,TurtlePower>();
        nearby(level.getChunkSource(),player.blockPosition(),be -> {
            if(be instanceof TileTurtle turtle) {
                if(turtles.size()>=MAX_TURTLES) return;
                var live=turtle.getServerComputer();
                turtles.put(turtle.getBlockPos(),new TurtlePower(turtle.getComputerID(),live!=null && live.isOn()));
            } else collect(be,links);
        });
        var packet=new Snapshot(level.dimension().location(),List.copyOf(links),Map.copyOf(turtles));
        if(!packet.equals(previous.put(player,packet)) || player.tickCount%60==0)
            CHANNEL.sendTo(packet,connection,NetworkDirection.PLAY_TO_CLIENT);
    }
}
