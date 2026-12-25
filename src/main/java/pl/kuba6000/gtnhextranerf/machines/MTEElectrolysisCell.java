package pl.kuba6000.gtnhextranerf.machines;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.activeCoils;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.objects.ItemData;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.ExoticEnergyInputHelper;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.blocks.BlockCasingsAbstract;
import gregtech.common.data.GTCoilTracker;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.render.IMTERenderer;
import gregtech.common.tileentities.machines.IDualInputHatch;
import gregtech.common.tileentities.machines.IRecipeProcessingAwareHatch;
import io.netty.buffer.ByteBuf;
import pl.kuba6000.gtnhextranerf.client.render.BathSurfaceRenderer;
import pl.kuba6000.gtnhextranerf.machines.aluminium.ElectrolysisCell;
import pl.kuba6000.gtnhextranerf.progression.MachineProgression;

/** Ports and structure around the electrolysis cell. The floor hatches heat it, the anode beam hatches electrolyse. */
@IMetaTileEntity.SkipGenerateDescription
public final class MTEElectrolysisCell extends MTEExtendedPowerMultiBlockBase<MTEElectrolysisCell>
    implements ISurvivalConstructable, ICasingTextureProvider, IMTERenderer {

    private static final String MAIN = "main";
    private static final String LANG = "gtnhextranerf.electrolysis_cell.";
    private static final int PORT_HINT = 1;
    private static final int HEATING_HINT = 2;
    private static final int ELECTROLYSIS_HINT = 3;
    private static final int MV = 2;
    private static final int REFINED_GRAPHITE = 4;
    private static final int CUPRONICKEL = 0;
    /** Bridges the gaps between energy packets, so a weak supply does not resend the coils and texture every tick. */
    private static final int AFTERGLOW_TICKS = 40;
    private static final int BEAM_TEXTURE_INDEX = ((BlockCasingsAbstract) GregTechAPI.sBlockCasings2)
        .getTextureIndex(0);
    private static IStructureDefinition<MTEElectrolysisCell> structure;

    private final ElectrolysisCell cell = new ElectrolysisCell();
    private final List<MTEHatch> heatingHatches = new ArrayList<>();
    private final List<MTEHatch> electrolysisHatches = new ArrayList<>();
    private ElectrolysisCell.Surface surface = ElectrolysisCell.Surface.EMPTY;
    private long heatingPower;
    private long electrolysisPower;
    private long lastPowered = -AFTERGLOW_TICKS;
    private long lastHeated = -AFTERGLOW_TICKS;
    private GTCoilTracker.MultiCoilLease glowingCoils;

    public MTEElectrolysisCell(int id, String name, String regionalName) {
        super(id, name, regionalName);
    }

    public MTEElectrolysisCell(String name) {
        super(name);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new MTEElectrolysisCell(mName);
    }

    @Override
    public IStructureDefinition<MTEElectrolysisCell> getStructureDefinition() {
        if (structure == null) structure = createStructure();
        return structure;
    }

    private static IStructureDefinition<MTEElectrolysisCell> createStructure() {
        IStructureElement<MTEElectrolysisCell> refractory = ofChain(
            ofBlock(IronBathFurnace.casingBlock(), 0),
            ofBlock(IronBathFurnace.casingBlock(), 1));
        return StructureDefinition.<MTEElectrolysisCell>builder()
            .addShape(MAIN, transpose(ElectrolysisCellStructure.shape()))
            .addElement('-', isAir())
            .addElement('F', ofFrame(Materials.Steel))
            .addElement('N', ofBlock(GregTechAPI.sBlockCasings13, REFINED_GRAPHITE))
            // Fixed material because the supplied power alone sets the temperature
            .addElement('K', activeCoils(ofBlock(GregTechAPI.sBlockCasings5, CUPRONICKEL)))
            .addElement('C', refractory)
            .addElement(
                'M',
                buildHatchAdder(MTEElectrolysisCell.class).atLeast(InputBus, OutputHatch, Maintenance)
                    .casingIndex(IronBathFurnace.CASING_TEXTURE_INDEX)
                    .hint(PORT_HINT)
                    .buildAndChain(refractory))
            .addElement(
                'H',
                ofChain(
                    energyPort(
                        machine -> machine.heatingHatches,
                        IronBathFurnace.CASING_TEXTURE_INDEX,
                        HEATING_HINT,
                        "heating_hatch"),
                    refractory))
            .addElement(
                'A',
                ofChain(
                    energyPort(
                        machine -> machine.electrolysisHatches,
                        BEAM_TEXTURE_INDEX,
                        ELECTROLYSIS_HINT,
                        "electrolysis_hatch"),
                    ofBlock(GregTechAPI.sBlockCasings2, 0)))
            .build();
    }

    private static IStructureElement<MTEElectrolysisCell> energyPort(
        Function<MTEElectrolysisCell, List<MTEHatch>> circuit, int texture, int hint, String name) {
        List<Class<? extends IMetaTileEntity>> classes = new ArrayList<>(ExoticEnergyInputHelper.getAllClasses());
        classes.add(MTEHatchEnergy.class);
        return buildHatchAdder(MTEElectrolysisCell.class).hatchClasses(classes)
            .adder((machine, tile, index) -> machine.addEnergyHatch(circuit.apply(machine), tile, index))
            .casingIndex(texture)
            .hint(hint)
            .cacheHint(() -> StatCollector.translateToLocal(LANG + name))
            .description(() -> LANG + name)
            .shouldReject(
                machine -> !circuit.apply(machine)
                    .isEmpty())
            .build();
    }

    private boolean addEnergyHatch(List<MTEHatch> circuit, IGregTechTileEntity tile, short texture) {
        // The inherited lists keep the usual power readouts, while the circuit list decides what the energy does
        if (!addEnergyInputToMachineList(tile, texture) && !addExoticEnergyInputToMachineList(tile, texture))
            return false;
        return circuit.add((MTEHatch) tile.getMetaTileEntity());
    }

    @Override
    public void checkMachine(IGregTechTileEntity tile, ItemStack stack, List<StructureError> errors) {
        heatingHatches.clear();
        electrolysisHatches.clear();
        if (!checkPiece(
            MAIN,
            ElectrolysisCellStructure.OFFSET_X,
            ElectrolysisCellStructure.OFFSET_Y,
            ElectrolysisCellStructure.OFFSET_Z,
            errors)) return;
        checkOneMaintenanceHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputHatch(errors);
        if (heatingHatches.isEmpty()) errors.add(StructureErrors.of(LANG + "error.heating"));
        if (electrolysisHatches.isEmpty()) errors.add(StructureErrors.of(LANG + "error.electrolysis"));
        if (electrolysisHatches.stream()
            .mapToInt(hatch -> GTUtility.getTier(voltage(hatch)))
            .distinct()
            .count() > 1) errors.add(StructureErrors.of(LANG + "error.electrolysis_tier"));
        if (!mDualInputHatches.isEmpty() || mInputBusses.stream()
            .anyMatch(bus -> bus instanceof IDualInputHatch || bus instanceof IRecipeProcessingAwareHatch))
            errors.add(StructureErrors.of(LANG + "error.input"));
    }

    @Override
    public void construct(ItemStack stack, boolean hintsOnly) {
        buildPiece(
            MAIN,
            stack,
            hintsOnly,
            ElectrolysisCellStructure.OFFSET_X,
            ElectrolysisCellStructure.OFFSET_Y,
            ElectrolysisCellStructure.OFFSET_Z);
    }

    @Override
    public int survivalConstruct(ItemStack stack, int budget, ISurvivalBuildEnvironment environment) {
        if (mMachine) return -1;
        return survivalBuildPiece(
            MAIN,
            stack,
            ElectrolysisCellStructure.OFFSET_X,
            ElectrolysisCellStructure.OFFSET_Y,
            ElectrolysisCellStructure.OFFSET_Z,
            budget,
            environment,
            false,
            true);
    }

    @Override
    @NotNull
    public CheckRecipeResult checkProcessing() {
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    @Override
    public boolean shouldDisplayCheckRecipeResult() {
        return false;
    }

    @Override
    public boolean hasRunningText() {
        return false;
    }

    @Override
    public boolean showRecipeTextInGUI() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        super.onPostTick(tile, tick);
        if (!tile.isServerSide()) return;
        // A loaded cell knows neither its structure nor its hatches yet, so the bath waits instead of cooling
        if (!mMachine && getmStartUpCheck() > 0) return;
        // The structure check above can reveal hatches that need a certificate
        if (MachineProgression.isLocked(this)) return;
        heatingPower = 0;
        electrolysisPower = 0;
        double efficiency = 1;
        boolean enabled = mMachine && tile.isAllowedToWork();
        if (enabled) admitInputs();
        if (enabled && hasPower() && doRandomMaintenanceDamage()) {
            mEfficiency = 10000 - (getIdealStatus() - getRepairStatus()) * 1000;
            efficiency = Math.max(1000, mEfficiency) / 10000.0;
            for (MTEHatch hatch : GTUtility.validMTEList(heatingHatches)) heatingPower += drain(hatch, supply(hatch));
            cell.heat(heatingPower * efficiency);
            cell.dissolve();
            for (MTEHatch hatch : GTUtility.validMTEList(electrolysisHatches)) {
                int overclocks = Math.max(0, GTUtility.getTier(voltage(hatch)) - MV);
                electrolysisPower += drain(hatch, cell.electrolyse(supply(hatch), overclocks, efficiency));
            }
        } else {
            cell.heat(0);
            cell.dissolve();
        }
        if (enabled) tapAluminium();
        long power = heatingPower + electrolysisPower;
        lEUt = -(long) (power * efficiency);
        if (power > 0) lastPowered = tick;
        if (heatingPower > 0) lastHeated = tick;
        tile.setActive(enabled && tick - lastPowered < AFTERGLOW_TICKS);
        setCoilsGlowing(enabled && tick - lastHeated < AFTERGLOW_TICKS);
        if (tick % 20 == 0) markDirty();
        if (tick % 5 == 0) updateSurface(tile);
    }

    @Override
    public void onSetActive(boolean active) {
        super.onSetActive(active);
        // A revoked certificate stops the ticks that would otherwise clear the readouts and the coils
        if (active || !MachineProgression.isLocked(this)) return;
        heatingPower = 0;
        electrolysisPower = 0;
        lEUt = 0;
        setCoilsGlowing(false);
    }

    /** The inherited coil handling follows recipe progress, which this machine does not have. */
    private void setCoilsGlowing(boolean glowing) {
        if (glowing == (glowingCoils != null)) return;
        if (glowing) {
            glowingCoils = GTCoilTracker.activate(this, mCoils);
        } else {
            GTCoilTracker.deactivate(glowingCoils);
            glowingCoils = null;
        }
    }

    @Override
    public void clearHatches() {
        super.clearHatches();
        setCoilsGlowing(false);
    }

    private void updateSurface(IGregTechTileEntity tile) {
        ElectrolysisCell.Surface next = mMachine ? cell.surface() : ElectrolysisCell.Surface.EMPTY;
        if (next.equals(surface)) return;
        surface = next;
        tile.issueTileUpdate();
    }

    @Override
    public void writeToStream(ByteBuf buffer) {
        super.writeToStream(buffer);
        buffer.writeFloat(surface.fill());
        buffer.writeBoolean(surface.metal());
        buffer.writeBoolean(surface.molten());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void readFromStream(ByteBuf buffer) {
        super.readFromStream(buffer);
        surface = new ElectrolysisCell.Surface(buffer.readFloat(), buffer.readBoolean(), buffer.readBoolean());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderTESR(double x, double y, double z, float timeSinceLastTick) {
        BathSurfaceRenderer.render(getExtendedFacing(), surface, x, y, z);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        return ElectrolysisCellStructure.TANK.bounds(getExtendedFacing(), x, y, z);
    }

    private boolean hasPower() {
        for (MTEHatch hatch : GTUtility.validMTEList(heatingHatches)) if (supply(hatch) > 0) return true;
        for (MTEHatch hatch : GTUtility.validMTEList(electrolysisHatches)) if (supply(hatch) > 0) return true;
        return false;
    }

    private static long voltage(MTEHatch hatch) {
        return hatch.getBaseMetaTileEntity()
            .getInputVoltage();
    }

    private static long supply(MTEHatch hatch) {
        return Math.min(
            hatch.getBaseMetaTileEntity()
                .getStoredEU(),
            GTUtility.mulSafe(voltage(hatch), hatch.maxWorkingAmperesIn()));
    }

    private static long drain(MTEHatch hatch, long energy) {
        if (energy > 0) hatch.getBaseMetaTileEntity()
            .decreaseStoredEnergyUnits(energy, false);
        return energy;
    }

    private void admitInputs() {
        // Cryolite goes first so the order of slots never decides whether a cold cell can start
        boolean changed = admit(Materials.Cryolite);
        changed |= admit(Materials.Aluminiumoxide);
        if (changed) updateSlots();
    }

    private boolean admit(Materials material) {
        boolean changed = false;
        for (MTEHatchInputBus bus : GTUtility.validMTEList(mInputBusses)) {
            IGregTechTileEntity inventory = bus.getBaseMetaTileEntity();
            for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (stack == null || stack.stackSize <= 0) continue;
                ItemData data = GTOreDictUnificator.getItemData(stack);
                if (data == null || !data.hasValidPrefixMaterialData()
                    || data.mPrefix != OrePrefixes.dust
                    || data.mMaterial.mMaterial != material) continue;
                int accepted = material == Materials.Cryolite ? cell.acceptCryolite(stack.stackSize)
                    : cell.acceptAlumina(stack.stackSize);
                if (accepted <= 0) continue;
                inventory.decrStackSize(slot, accepted);
                inventory.markDirty();
                changed = true;
            }
        }
        return changed;
    }

    private void tapAluminium() {
        int available = cell.tappableLitres();
        if (available == 0) return;
        FluidStack aluminium = Materials.Aluminium.getMolten(available);
        // Whatever the hatches refuse stays in the cell
        addOutputPartial(aluminium, getOutputHatches(new FluidStack[] { aluminium }), true);
        cell.tap(available - aluminium.amount);
    }

    public ElectrolysisCell cell() {
        return cell;
    }

    public long heatingPower() {
        return heatingPower;
    }

    public long electrolysisPower() {
        return electrolysisPower;
    }

    @Override
    @NotNull
    protected MTEMultiBlockBaseGui<?> getGui() {
        return new ElectrolysisCellGui(this);
    }

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        NBTTagCompound state = new NBTTagCompound();
        cell.save(state);
        tag.setTag("ElectrolysisCell", state);
    }

    @Override
    public void setItemNBT(NBTTagCompound tag) {
        // The bath stays in the world, so the dropped controller must not carry it
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        if (tag.hasKey("ElectrolysisCell")) cell.load(tag.getCompoundTag("ElectrolysisCell"));
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(IronBathFurnace.CASING_TEXTURE_INDEX);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity tile, ForgeDirection side, ForgeDirection facing, int color,
        boolean active, boolean redstone) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            Textures.BlockIcons.OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE,
            Textures.BlockIcons.OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_GLOW,
            Textures.BlockIcons.OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_ACTIVE,
            Textures.BlockIcons.OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_ACTIVE_GLOW);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tooltip = new MultiblockTooltipBuilder()
            .addMachineType(StatCollector.translateToLocal(LANG + "tooltip.type"));
        for (int line = 0; line < 5; line++) tooltip.addInfo(StatCollector.translateToLocal(LANG + "tooltip." + line));
        return tooltip
            .beginStructureBlock(
                ElectrolysisCellStructure.WIDTH,
                ElectrolysisCellStructure.HEIGHT,
                ElectrolysisCellStructure.DEPTH,
                false)
            .addController(StatCollector.translateToLocal(LANG + "tooltip.controller"))
            .addOtherStructurePart(
                StatCollector.translateToLocal(LANG + "heating_hatch"),
                StatCollector.translateToLocal(LANG + "tooltip.floor"),
                HEATING_HINT)
            .addOtherStructurePart(
                StatCollector.translateToLocal(LANG + "electrolysis_hatch"),
                StatCollector.translateToLocal(LANG + "tooltip.beam"),
                ELECTROLYSIS_HINT)
            .addInputBus("1+", StatCollector.translateToLocal(LANG + "tooltip.ports"), PORT_HINT)
            .addOutputHatch("1+", StatCollector.translateToLocal(LANG + "tooltip.ports"), PORT_HINT)
            .addMaintenanceHatch("1", StatCollector.translateToLocal(LANG + "tooltip.ports"), PORT_HINT)
            .toolTipFinisher();
    }
}
