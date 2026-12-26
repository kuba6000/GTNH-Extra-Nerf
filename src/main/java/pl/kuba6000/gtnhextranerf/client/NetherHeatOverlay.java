package pl.kuba6000.gtnhextranerf.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import pl.kuba6000.gtnhextranerf.GTNHExtraNerf;
import pl.kuba6000.gtnhextranerf.nether.HeatLevel;
import pl.kuba6000.gtnhextranerf.nether.NetherHeat;

/** Draws the collected heat beside the hotbar and a fiery glow around the screen from half of the limit. */
public final class NetherHeatOverlay {

    public static final NetherHeatOverlay INSTANCE = new NetherHeatOverlay();

    private static final ResourceLocation BAR = new ResourceLocation(
        GTNHExtraNerf.MODID,
        "textures/gui/nether_heat.png");
    private static final int BAR_TEXTURE_SIZE = 512;
    /** Each row of the texture is a heat stage, each pair of cells a frame of the empty bar and its filling. */
    private static final int CELL_WIDTH = 24;
    private static final int CELL_HEIGHT = 62;
    private static final int FRAMES = 10;
    private static final int FRAME_MILLIS = 110;
    /** The bar gets visibly hotter with every quarter; the row after these is the full, burning bar. */
    private static final int STAGES = 4;
    private static final int FILL_TOP = 22;
    private static final int FILL_HEIGHT = 38;
    /** The glowing surface of the filling, kept in the first rows of its cell. */
    private static final int SURFACE_HEIGHT = 2;
    private static final int HOTBAR_HALF_WIDTH = 91;
    private static final int ARROW_COLOR = 0xFFFF8C28;

    private static final ResourceLocation GLOW = new ResourceLocation(
        GTNHExtraNerf.MODID,
        "textures/misc/overheating.png");
    private static final float GLOW_OPACITY = 0.55f;
    private static final float GLOW_AT_THREE_QUARTERS = 0.15f;
    private static final float GLOW_BEFORE_LIMIT = 0.35f;
    private static final float GLOW_PULSE = 0.15f;
    private static final float GLOW_FADE_MILLIS = 1500;
    private static final int GLOW_PULSE_MILLIS = 2000;

    private static final String ARRIVAL_KEY = "gtnhextranerf.nether_heat.arrival.";
    private static final int ARRIVAL_LINES = 3;
    private static final int ARRIVAL_MILLIS = 7000;
    private static final float ARRIVAL_FADE_MILLIS = 1000;
    private static final int ARRIVAL_COLOR = 0xFFD9B0;

    private int dimension;
    private String arrivalLine;
    private long arrived;

    private float glow;
    private long glowUpdated;

    // Written by the network thread
    private volatile int heat;
    private volatile HeatLevel level = HeatLevel.AMBIENT;

    private NetherHeatOverlay() {}

    public void receive(int heat, HeatLevel level) {
        this.level = level;
        this.heat = heat;
    }

    @SubscribeEvent
    public void render(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.thePlayer.capabilities.isCreativeMode) return;
        drawArrivalLine(minecraft, event.resolution);
        if (level == HeatLevel.SHIELDED) return;
        if (heat == 0 && minecraft.thePlayer.dimension != NetherHeat.NETHER) return;

        ScaledResolution resolution = event.resolution;
        int left = resolution.getScaledWidth() / 2 + HOTBAR_HALF_WIDTH - 3;
        int top = resolution.getScaledHeight() - CELL_HEIGHT - 1;
        beginBlending();
        drawBar(minecraft, left, top);
        for (int i = 0; i < level.ordinal(); i++) drawArrow(left + CELL_WIDTH - 5, top + CELL_HEIGHT - 5 - i * 4);
        GL11.glPopAttrib();
    }

    /** A passing thought of the player whenever they step into the Nether. */
    private void drawArrivalLine(Minecraft minecraft, ScaledResolution resolution) {
        long now = Minecraft.getSystemTime();
        if (dimension != minecraft.thePlayer.dimension) {
            dimension = minecraft.thePlayer.dimension;
            arrived = now;
            arrivalLine = dimension == NetherHeat.NETHER
                ? EnumChatFormatting.ITALIC + I18n.format(ARRIVAL_KEY + minecraft.theWorld.rand.nextInt(ARRIVAL_LINES))
                : null;
        }
        if (level == HeatLevel.SHIELDED) arrivalLine = null;
        if (arrivalLine == null) return;
        long shown = now - arrived;
        float opacity = Math.min(shown, ARRIVAL_MILLIS - shown) / ARRIVAL_FADE_MILLIS;
        int alpha = (int) (255 * MathHelper.clamp_float(opacity, 0, 1));
        // The font renderer draws nearly transparent text as opaque
        if (alpha < 4) return;
        FontRenderer font = minecraft.fontRenderer;
        beginBlending();
        font.drawStringWithShadow(
            arrivalLine,
            (resolution.getScaledWidth() - font.getStringWidth(arrivalLine)) / 2,
            resolution.getScaledHeight() * 2 / 3,
            alpha << 24 | ARRIVAL_COLOR);
        GL11.glPopAttrib();
    }

    private void drawBar(Minecraft minecraft, int left, int top) {
        int heat = this.heat;
        int filled = (FILL_HEIGHT * heat + NetherHeat.LIMIT - 1) / NetherHeat.LIMIT;
        int fillTop = FILL_TOP + FILL_HEIGHT - filled;
        int u = (int) (Minecraft.getSystemTime() / FRAME_MILLIS % FRAMES) * 2 * CELL_WIDTH;
        int v = heat * STAGES / NetherHeat.LIMIT * CELL_HEIGHT;
        minecraft.getTextureManager()
            .bindTexture(BAR);
        GL11.glColor4f(1, 1, 1, 1);
        drawBarTexture(left, top, u, v, CELL_HEIGHT);
        drawBarTexture(left, top + fillTop, u + CELL_WIDTH, v + fillTop, filled);
        if (filled > 0) {
            // The faint row above the surface would cover the frame of a full bar
            int skipped = filled == FILL_HEIGHT ? 1 : 0;
            drawBarTexture(left, top + fillTop - 1 + skipped, u + CELL_WIDTH, v + skipped, SURFACE_HEIGHT - skipped);
        }
    }

    private static void drawBarTexture(int x, int y, int u, int v, int height) {
        Gui.func_146110_a(x, y, u, v, CELL_WIDTH, height, BAR_TEXTURE_SIZE, BAR_TEXTURE_SIZE);
    }

    /** Every arrow beside the bar stands for one level of nearby lava. */
    private static void drawArrow(int x, int y) {
        for (int column = 0; column < 5; column++) {
            int tip = y + Math.abs(column - 2);
            Gui.drawRect(x + column, tip, x + column + 1, tip + 2, ARROW_COLOR);
        }
    }

    /** Must be followed by {@link GL11#glPopAttrib()}. */
    private static void beginBlending() {
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        // The alpha test would cut off the faint parts of the gradients
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** Drawn before the crosshairs so that the glow stays behind the HUD, even when another mod hides them. */
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public void renderGlow(RenderGameOverlayEvent.Pre event) {
        if (event.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
        long now = Minecraft.getSystemTime();
        float step = (now - glowUpdated) / GLOW_FADE_MILLIS;
        glowUpdated = now;
        if (level == HeatLevel.SHIELDED) {
            glow = 0;
            return;
        }
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        float target = player.dimension == NetherHeat.NETHER && !player.capabilities.isCreativeMode ? glowAt(heat) : 0;
        glow = glow < target ? Math.min(target, glow + step) : Math.max(target, glow - step);
        if (glow == 0) return;

        float pulse = 1
            + GLOW_PULSE * MathHelper.sin((float) (now % GLOW_PULSE_MILLIS * 2 * Math.PI / GLOW_PULSE_MILLIS));
        drawGlow(event.resolution.getScaledWidth(), event.resolution.getScaledHeight(), GLOW_OPACITY * glow * pulse);
    }

    /** Barely visible from half of the limit, stronger from three quarters, then flares up at the limit itself. */
    private static float glowAt(int heat) {
        float filled = (float) heat / NetherHeat.LIMIT;
        if (filled >= 1) return 1;
        if (filled < 0.5f) return 0;
        if (filled < 0.75f) return GLOW_AT_THREE_QUARTERS * (filled - 0.5f) / 0.25f;
        return GLOW_AT_THREE_QUARTERS + (GLOW_BEFORE_LIMIT - GLOW_AT_THREE_QUARTERS) * (filled - 0.75f) / 0.25f;
    }

    private static void drawGlow(int width, int height, float opacity) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(GLOW);
        beginBlending();
        GL11.glColor4f(1, 0.3f, 0.05f, opacity);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(0, height, -90, 0, 1);
        tessellator.addVertexWithUV(width, height, -90, 1, 1);
        tessellator.addVertexWithUV(width, 0, -90, 1, 0);
        tessellator.addVertexWithUV(0, 0, -90, 0, 0);
        tessellator.draw();
        GL11.glPopAttrib();
    }
}
