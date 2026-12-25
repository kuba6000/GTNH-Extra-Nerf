package pl.kuba6000.gtnhextranerf.client.render;

import java.util.Arrays;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.Fluid;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Materials;
import pl.kuba6000.gtnhextranerf.machines.BathTank;
import pl.kuba6000.gtnhextranerf.machines.ElectrolysisCellStructure;
import pl.kuba6000.gtnhextranerf.machines.IronBathFurnace;
import pl.kuba6000.gtnhextranerf.machines.IronBathStructure;
import pl.kuba6000.gtnhextranerf.machines.aluminium.ElectrolysisCell;
import pl.kuba6000.gtnhextranerf.machines.ironbath.IronBath;
import pl.kuba6000.gtnhextranerf.machines.ironbath.IronProduct;

/** Draws the exposed surface of a bath using native material textures. */
@SideOnly(Side.CLIENT)
public final class BathSurfaceRenderer {

    private static final Fluid[] IRON_FLUIDS = Arrays.stream(IronProduct.values())
        .map(
            product -> IronBathFurnace.material(product)
                .getMolten(1)
                .getFluid())
        .toArray(Fluid[]::new);
    private static final Fluid ALUMINIUM = Materials.Aluminium.getMolten(1)
        .getFluid();
    // Molten cryolite has no fluid of its own. Both match the controller's artwork
    private static final int MOLTEN_ELECTROLYTE = 0xF08A2E;
    private static final int FROZEN_ELECTROLYTE = 0xA9BCC7;

    private BathSurfaceRenderer() {}

    public static void render(ExtendedFacing facing, IronBath.Surface surface, double x, double y, double z) {
        if (surface.fill() <= 0) return;
        Fluid fluid = IRON_FLUIDS[surface.product()
            .ordinal()];
        int color = fluid.getColor();
        if (!surface.molten() && surface.product() == IronProduct.SLAG) {
            short[] tint = IronBathFurnace.material(surface.product()).mRGBa;
            color = tint[0] << 16 | tint[1] << 8 | tint[2];
        }
        draw(facing, IronBathStructure.TANK, surface.fill(), surface.molten() ? fluid : null, color, x, y, z);
    }

    public static void render(ExtendedFacing facing, ElectrolysisCell.Surface surface, double x, double y, double z) {
        if (surface.fill() <= 0) return;
        int color = surface.metal() ? ALUMINIUM.getColor() : surface.molten() ? MOLTEN_ELECTROLYTE : FROZEN_ELECTROLYTE;
        // Every generated molten fluid shares one greyscale animation
        draw(
            facing,
            ElectrolysisCellStructure.TANK,
            surface.fill(),
            surface.molten() ? ALUMINIUM : null,
            color,
            x,
            y,
            z);
    }

    /** Without a fluid the surface is solid: it uses the static texture and the light around it. */
    private static void draw(ExtendedFacing facing, BathTank tank, float fill, Fluid fluid, int color, double x,
        double y, double z) {
        boolean molten = fluid != null;
        IIcon icon = molten ? fluid.getStillIcon() : null;
        double minU = molten ? icon.getMinU() : 0;
        double maxU = molten ? icon.getMaxU() : 1;
        double minV = molten ? icon.getMinV() : 0;
        double maxV = molten ? icon.getMaxV() : 0.05;
        float lightX = OpenGlHelper.lastBrightnessX;
        float lightY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try {
            Minecraft.getMinecraft().renderEngine
                .bindTexture(molten ? TextureMap.locationBlocksTexture : IronBathFurnace.FROZEN_BATH_TEXTURE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_BLEND);
            if (molten) OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
            Tessellator vertices = Tessellator.instance;
            vertices.startDrawingQuads();
            vertices.setColorOpaque_I(color);
            double[] point = new double[3];
            double[] world = new double[3];
            point[1] = tank.bottomB() - fill * tank.height();
            for (int a = 0; a < tank.width(); a++) for (int c = 0; c < tank.depth(); c++) {
                point[0] = tank.minA() + a;
                point[2] = tank.minC() + c;
                facing.getWorldOffset(point, world);
                vertices.addVertexWithUV(world[0], world[1], world[2], minU, minV);
                point[0]++;
                facing.getWorldOffset(point, world);
                vertices.addVertexWithUV(world[0], world[1], world[2], maxU, minV);
                point[2]++;
                facing.getWorldOffset(point, world);
                vertices.addVertexWithUV(world[0], world[1], world[2], maxU, maxV);
                point[0]--;
                facing.getWorldOffset(point, world);
                vertices.addVertexWithUV(world[0], world[1], world[2], minU, maxV);
            }
            vertices.draw();
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
