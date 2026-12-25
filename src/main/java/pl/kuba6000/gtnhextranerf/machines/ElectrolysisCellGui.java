package pl.kuba6000.gtnhextranerf.machines;

import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.viewport.GuiContext;
import com.cleanroommc.modularui.theme.WidgetTheme;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.LongSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;

import pl.kuba6000.gtnhextranerf.machines.aluminium.ElectrolysisCell;

/** Shows what an operator could see or meter outside the cell. Exact composition stays for the player to work out. */
final class ElectrolysisCellGui extends BathGui<MTEElectrolysisCell> {

    private static final int PADDING = 4;
    private static final int DETAILS_HEIGHT = 42;
    private static final int CONTROLS_HEIGHT = 18;
    private static final int PANEL_WIDTH = ElectrolysisCellScene.WIDTH + 2 * PADDING;
    private static final int PANEL_HEIGHT = ElectrolysisCellScene.HEIGHT + DETAILS_HEIGHT
        + CONTROLS_HEIGHT
        + 2 * PADDING;
    private static final int NEI_CENTER_OFFSET = 6;
    private static final int COLUMN = 108;
    private static final int WIDE_COLUMN = 134;
    private static final int COMPOSITION_WIDTH = 140;
    private static final int COMPOSITION_STEP = 5;
    private static final int THIN_POWDER = 64;
    private static final int THICK_POWDER = 256;

    private final IntSyncValue status;
    private final IntSyncValue temperature;
    private final IntSyncValue contents;
    private final IntSyncValue composition;
    private final IntSyncValue powder;
    private final IntSyncValue aluminium;
    private final LongSyncValue heating;
    private final LongSyncValue electrolysis;

    ElectrolysisCellGui(MTEElectrolysisCell machine) {
        super(machine);
        ElectrolysisCell cell = machine.cell();
        status = new IntSyncValue(
            () -> cell.status()
                .ordinal());
        temperature = new IntSyncValue(() -> (int) cell.temperature());
        // The dust that completes a starting charge can overfill the bath by a fraction
        contents = new IntSyncValue(() -> (int) Math.min(ElectrolysisCell.CAPACITY, Math.round(cell.contents())));
        composition = new IntSyncValue(
            () -> (int) Math.round(cell.aluminaFraction() * 100 / COMPOSITION_STEP) * COMPOSITION_STEP);
        powder = new IntSyncValue(() -> powderLevel(cell.powder()));
        aluminium = new IntSyncValue(() -> (int) cell.aluminiumLitres());
        heating = new LongSyncValue(machine::heatingPower);
        electrolysis = new LongSyncValue(machine::electrolysisPower);
    }

    private static int powderLevel(double dusts) {
        if (dusts < 1) return 0;
        if (dusts < THIN_POWDER) return 1;
        return dusts < THICK_POWDER ? 2 : 3;
    }

    @Override
    protected void registerSyncValues(PanelSyncManager sync) {
        super.registerSyncValues(sync);
        sync.syncValue("cellStatus", status);
        sync.syncValue("cellTemperature", temperature);
        sync.syncValue("cellContents", contents);
        sync.syncValue("cellComposition", composition);
        sync.syncValue("cellPowder", powder);
        sync.syncValue("cellAluminium", aluminium);
        sync.syncValue("cellHeating", heating);
        sync.syncValue("cellElectrolysis", electrolysis);
    }

    @Override
    public Flow createMainColumn(ModularPanel panel, PanelSyncManager sync) {
        // Reserve space for the title tab and the NEI search field
        panel.topRel(0.5f, NEI_CENTER_OFFSET, 0.5f);
        return Flow.column()
            .size(PANEL_WIDTH, PANEL_HEIGHT)
            .padding(PADDING)
            .child(createScene())
            .child(createDetails(panel, sync))
            .child(createControls(panel, sync));
    }

    private IWidget createScene() {
        return new IDrawable.DrawableWidget(
            (context, x, y, width, height, theme) -> ElectrolysisCellScene.draw(sceneState(), x, y)).name("cellScene")
                .size(ElectrolysisCellScene.WIDTH, ElectrolysisCellScene.HEIGHT)
                .tooltipAutoUpdate(true)
                .tooltipDynamic(
                    t -> t.add(text("contents", contents.getValue(), ElectrolysisCell.CAPACITY))
                        .newLine()
                        .add(text("powder." + powder.getValue()))
                        .newLine()
                        .add(aluminiumText()));
    }

    private ElectrolysisCellScene.State sceneState() {
        return new ElectrolysisCellScene.State(
            contents.getValue(),
            aluminium.getValue(),
            powder.getValue(),
            temperature.getValue() >= ElectrolysisCell.MELTING_TEMPERATURE,
            heating.getValue() > 0,
            electrolysis.getValue() > 0);
    }

    private IWidget createDetails(ModularPanel panel, PanelSyncManager sync) {
        ParentWidget<?> readouts = new ParentWidget<>().size(ElectrolysisCellScene.WIDTH, DETAILS_HEIGHT)
            .child(label(() -> text("temperature", temperature.getValue()), 2, 1, COLUMN))
            .child(label(() -> text("bath", contents.getValue(), ElectrolysisCell.CAPACITY), 2, 11, COLUMN))
            .child(label(this::aluminiumText, 2, 21, WIDE_COLUMN))
            .child(label(this::problemText, 2, 31, WIDE_COLUMN))
            .child(label(() -> text("heating", heating.getValue()), COLUMN + 4, 1, WIDE_COLUMN))
            .child(label(() -> text("electrolysis", electrolysis.getValue()), COLUMN + 4, 11, WIDE_COLUMN));
        return new ParentWidget<>().size(ElectrolysisCellScene.WIDTH, DETAILS_HEIGHT)
            .child(readouts.setEnabledIf(widget -> !showsDiagnostics()))
            .child(
                createTerminalTextWidget(sync, panel).pos(2, 0)
                    .size(ElectrolysisCellScene.WIDTH - 24, DETAILS_HEIGHT)
                    .setEnabledIf(widget -> showsDiagnostics()))
            .child(
                new ParentWidget<>().size(18, 22)
                    .right(2)
                    .bottom(0)
                    .child(createMaintIssueHoverableTerminal(sync)));
    }

    private IWidget createControls(ModularPanel panel, PanelSyncManager sync) {
        return new ParentWidget<>().size(ElectrolysisCellScene.WIDTH, CONTROLS_HEIGHT)
            .child(
                new IDrawable.DrawableWidget(this::drawComposition).name("cellComposition")
                    .pos(2, 5)
                    .size(COMPOSITION_WIDTH, 10)
                    .tooltipAutoUpdate(true)
                    .tooltipDynamic(t -> t.add(compositionText())))
            .child(
                label(() -> contents.getValue() == 0 ? "" : composition.getValue() + "%", 4 + COMPOSITION_WIDTH, 4, 28))
            .child(
                Flow.row()
                    .coverChildrenWidth()
                    .fullHeight()
                    .right(0)
                    .child(createPowerPanelButton(sync, panel))
                    .child(createStructureUpdateButton(sync))
                    .child(createPowerSwitchButton().name("cellPowerSwitch")));
    }

    /** Alumina from the left in white, cryolite from the right in teal, with a tick at the even mixture. */
    private void drawComposition(GuiContext context, int x, int y, int width, int height, WidgetTheme theme) {
        GuiDraw.drawRect(x, y, width, height, 0xFF15131C);
        GuiDraw.drawRect(x + 1, y + 1, width - 2, height - 2, 0xFF282633);
        if (contents.getValue() > 0) {
            int alumina = (width - 2) * composition.getValue() / 100;
            bar(x + 1, y + 1, alumina, height - 2, 0xFFFFFFFF, 0xFFCFC9D8, 0xFF9D94AD);
            bar(x + 1 + alumina, y + 1, width - 2 - alumina, height - 2, 0xFFA8E6DF, 0xFF4FB3AE, 0xFF2D7A80);
        }
        GuiDraw.drawRect(x + width / 2, y - 2, 1, height + 4, 0xFF15131C);
    }

    private static void bar(int x, int y, int width, int height, int light, int middle, int dark) {
        if (width <= 0) return;
        GuiDraw.drawRect(x, y, width, height, middle);
        GuiDraw.drawRect(x, y, width, 1, light);
        GuiDraw.drawRect(x, y + height - 2, width, 2, dark);
    }

    private String problemText() {
        return status.getValue() == ElectrolysisCell.Status.READY.ordinal() ? "" : text("status." + status.getValue());
    }

    private String aluminiumText() {
        return text("aluminium", aluminium.getValue(), ElectrolysisCell.PRODUCT_CAPACITY);
    }

    private String compositionText() {
        return contents.getValue() == 0 ? text("status.0")
            : text("composition", composition.getValue(), 100 - composition.getValue());
    }

    @Override
    protected int getBasePanelWidth() {
        return PANEL_WIDTH;
    }

    @Override
    protected int getBasePanelHeight() {
        return PANEL_HEIGHT;
    }

    private static String text(String key, Object... arguments) {
        return StatCollector.translateToLocalFormatted("gtnhextranerf.electrolysis_cell.gui." + key, arguments);
    }
}
