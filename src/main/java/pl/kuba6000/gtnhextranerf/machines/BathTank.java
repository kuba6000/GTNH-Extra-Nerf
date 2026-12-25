package pl.kuba6000.gtnhextranerf.machines;

import net.minecraft.util.AxisAlignedBB;

import com.github.bsideup.jabel.Desugar;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;

/** Inside of a bath in the controller's ABC axes, measured from the centre of the controller block. */
@Desugar
public record BathTank(double minA, double bottomB, double minC, int width, int height, int depth) {

    public AxisAlignedBB bounds(ExtendedFacing facing, int x, int y, int z) {
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        double[] point = new double[3];
        double[] world = new double[3];
        for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) for (int c = 0; c < 2; c++) {
            point[0] = minA + a * width;
            point[1] = bottomB - b * height;
            point[2] = minC + c * depth;
            facing.getWorldOffset(point, world);
            minX = Math.min(minX, world[0]);
            minY = Math.min(minY, world[1]);
            minZ = Math.min(minZ, world[2]);
            maxX = Math.max(maxX, world[0]);
            maxY = Math.max(maxY, world[1]);
            maxZ = Math.max(maxZ, world[2]);
        }
        return AxisAlignedBB.getBoundingBox(
            x + 0.5 + minX,
            y + 0.5 + minY,
            z + 0.5 + minZ,
            x + 0.5 + maxX,
            y + 0.5 + maxY,
            z + 0.5 + maxZ);
    }
}
