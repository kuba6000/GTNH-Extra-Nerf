package pl.kuba6000.gtnhextranerf.machines;

import java.util.List;
import java.util.function.Supplier;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.GenericListSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.TextWidget;

import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;

/** Labels and shutdown diagnostics shared by the panels that draw a persistent bath instead of a terminal. */
abstract class BathGui<T extends MTEMultiBlockBase> extends MTEMultiBlockBaseGui<T> {

    BathGui(T machine) {
        super(machine);
    }

    @Override
    protected ListWidget<IWidget, ?> createTerminalTextWidget(PanelSyncManager sync, ModularPanel parent) {
        return new ListWidget<>().name("bathDiagnostics")
            .fullWidth()
            .child(
                new ParentWidget<>().fullWidth()
                    .coverChildrenHeight(0)
                    .child(createShutdownReasonWidget(sync))
                    .setEnabledIf(widget -> !showsExactStructureError(sync)))
            .child(createStructureErrorWidget(sync));
    }

    private boolean showsExactStructureError(PanelSyncManager sync) {
        List<?> errors = sync.findSyncHandler("structureErrors", GenericListSyncHandler.class)
            .getValue();
        return ShutDownReasonRegistry.STRUCTURE_INCOMPLETE.getKey()
            .equals(
                baseMetaTileEntity.getLastShutDownReason()
                    .getKey())
            && errors.stream()
                .anyMatch(error -> error != StructureErrorRegistry.UNKNOWN_STRUCTURE_ERROR);
    }

    protected final boolean showsDiagnostics() {
        return shouldShutdownReasonBeDisplayed(
            baseMetaTileEntity.getLastShutDownReason()
                .getDisplayString());
    }

    protected static TextWidget<?> label(Supplier<String> value, int x, int y, int width) {
        return IKey.dynamic(value)
            .asWidget()
            .pos(x, y)
            .size(width, 12)
            .textAlign(Alignment.CenterLeft)
            .color(0xFF292C30)
            .shadow(false);
    }
}
