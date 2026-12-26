package pl.kuba6000.gtnhextranerf.nether;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Heats players up while they are in the Nether and cools them down elsewhere. The heat is stored on the player entity,
 * so it survives relogging and starts from zero after death.
 */
public final class NetherHeat {

    public static final int NETHER = -1;
    /** Divisible by eight for Nano armor and by another four for the weakest lava bonus. */
    public static final int AMBIENT_HEAT = 32;
    /** Five minutes of ambient heat. */
    public static final int LIMIT = 300 * AMBIENT_HEAT;
    /** Lost every second outside the Nether, so a full bar cools down in two minutes. */
    public static final int COOLING = LIMIT / 120;

    private static final String HEAT_TAG = "gtnhextranerf.netherHeat";
    /** Heat the current portion can still absorb, even if the player changes armor. */
    private static final String COOLANT_TAG = "gtnhextranerf.netherCoolant";
    private static final int INTERVAL_TICKS = 20;
    private static final float OVERHEATING_DAMAGE = 1;
    /** Special armor ignores the bypass, so a mixin keeps it from absorbing this damage. */
    public static final DamageSource OVERHEATING = new DamageSource("gtnhextranerf.nether_heat")
        .setDamageBypassesArmor();

    private NetherHeat() {}

    public static void register() {
        NetherHeatSync.initialize();
        NetherHeat handler = new NetherHeat();
        FMLCommonHandler.instance()
            .bus()
            .register(handler);
        MinecraftForge.EVENT_BUS.register(handler);
    }

    /** Player ticks follow the client's movement packets, so only the server's own clock keeps exact seconds. */
    @SubscribeEvent
    public void serverTicked(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = MinecraftServer.getServer();
        for (EntityPlayerMP player : server.getConfigurationManager().playerEntityList) {
            // The entity id spreads the players over the second
            if ((server.getTickCounter() + player.getEntityId()) % INTERVAL_TICKS == 0) update(player);
        }
    }

    /** Leaving the End replaces the player entity without a death. */
    @SubscribeEvent
    public void playerCloned(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
        if (event.wasDeath) return;
        NBTTagCompound previous = event.original.getEntityData();
        setHeat(event.entityPlayer, previous.getInteger(HEAT_TAG));
        if (previous.hasKey(COOLANT_TAG)) event.entityPlayer.getEntityData()
            .setInteger(COOLANT_TAG, previous.getInteger(COOLANT_TAG));
    }

    @SubscribeEvent
    public void playerJoined(PlayerEvent.PlayerLoggedInEvent event) {
        sync(event.player);
    }

    @SubscribeEvent
    public void playerRespawned(PlayerEvent.PlayerRespawnEvent event) {
        sync(event.player);
    }

    @SubscribeEvent
    public void dimensionChanged(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event.player);
    }

    private static void sync(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP serverPlayer)) return;
        boolean shielded = player.dimension == NETHER
            && NetherSuit.available(player.inventory.armorInventory) == NetherSuit.QUANTUM;
        NetherHeatSync.send(serverPlayer, heat(player), shielded ? HeatLevel.SHIELDED : HeatLevel.AMBIENT);
    }

    /** Applies one second of heating or cooling. */
    public static void update(EntityPlayerMP player) {
        if (!player.isEntityAlive() || player.capabilities.isCreativeMode) return;
        int previous = heat(player);
        if (player.dimension != NETHER) {
            if (previous == 0) return;
            int heat = Math.max(0, previous - COOLING);
            setHeat(player, heat);
            NetherHeatSync.send(player, heat, HeatLevel.AMBIENT);
            return;
        }

        NetherSuit suit = NetherSuit.activate(player.inventory.armorInventory);
        if (suit == NetherSuit.QUANTUM) {
            NetherHeatSync.send(player, previous, HeatLevel.SHIELDED);
            return;
        }
        HeatLevel level = HeatLevel.at(
            LavaProximity.nearestSquared(
                player.worldObj,
                MathHelper.floor_double(player.posX),
                MathHelper.floor_double(player.posY),
                MathHelper.floor_double(player.posZ)));
        int gain = uncooledHeat(player, suit.ambientHeat) + level.lavaHeat(suit.ambientHeat);
        int heat = Math.min(LIMIT, previous + gain);
        setHeat(player, heat);
        NetherHeatSync.send(player, heat, level);
        if (heat == LIMIT) player.attackEntityFrom(OVERHEATING, OVERHEATING_DAMAGE);
    }

    /** Coolant absorbs ambient heat only. Nearby lava still heats the player. */
    private static int uncooledHeat(EntityPlayer player, int ambientHeat) {
        NBTTagCompound data = player.getEntityData();
        int capacity = data.getInteger(COOLANT_TAG);
        if (capacity < ambientHeat) capacity += Coolant.melt(player.inventory.mainInventory) * AMBIENT_HEAT;
        if (capacity == 0) return ambientHeat;
        if (capacity > ambientHeat) data.setInteger(COOLANT_TAG, capacity - ambientHeat);
        else data.removeTag(COOLANT_TAG);
        return Math.max(0, ambientHeat - capacity);
    }

    public static int heat(EntityPlayer player) {
        return player.getEntityData()
            .getInteger(HEAT_TAG);
    }

    public static void setHeat(EntityPlayer player, int heat) {
        NBTTagCompound data = player.getEntityData();
        if (heat == 0) data.removeTag(HEAT_TAG);
        else data.setInteger(HEAT_TAG, heat);
    }
}
