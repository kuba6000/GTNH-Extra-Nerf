package pl.kuba6000.gtnhextranerf.machines;

import net.minecraft.item.ItemStack;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import pl.kuba6000.gtnhextranerf.audit.AuditManager;
import pl.kuba6000.gtnhextranerf.audit.AuditScope;
import pl.kuba6000.gtnhextranerf.recipes.RecipeModule;
import pl.kuba6000.gtnhextranerf.recipes.RecipeRegistry;

/** Registration and construction recipe of the aluminium electrolysis cell. */
public final class AluminiumElectrolysisCell implements RecipeModule {

    private static final int CONTROLLER_ID = 32426;
    private static final int MV = 2;

    private static ItemStack controller;

    public static void registerMachine() {
        if (GregTechAPI.METATILEENTITIES[CONTROLLER_ID] != null)
            throw new IllegalStateException("Electrolysis cell machine ID is occupied: " + CONTROLLER_ID);
        controller = new MTEElectrolysisCell(
            CONTROLLER_ID,
            "multimachine.gtnhextranerf.electrolysis_cell",
            "Aluminium Electrolysis Cell").getStackForm(1);
    }

    public static ItemStack controller() {
        if (controller == null) throw new IllegalStateException("Electrolysis cell has not been registered");
        return controller.copy();
    }

    @Override
    public void register(RecipeRegistry registry) {
        registry.register(
            AuditScope.ADD_ELECTROLYSIS_CELL_RECIPE,
            recipes -> IronBathFurnace.assemble(
                recipes,
                controller(),
                MV,
                IronBathFurnace.nativeItem(ItemList.Hull_MV),
                IronBathFurnace.part(OrePrefixes.plate, Materials.Steel, 4),
                IronBathFurnace.part(OrePrefixes.cableGt04, Materials.Copper, 2),
                IronBathFurnace.circuit(MV, 2)));
    }

    public static void verify() {
        AuditManager.run(AuditScope.VERIFY_ELECTROLYSIS_CELL, audit -> {
            if (!(GregTechAPI.METATILEENTITIES[CONTROLLER_ID] instanceof MTEElectrolysisCell))
                throw new IllegalStateException("Electrolysis cell controller is missing");
            audit.success();
        });
    }
}
