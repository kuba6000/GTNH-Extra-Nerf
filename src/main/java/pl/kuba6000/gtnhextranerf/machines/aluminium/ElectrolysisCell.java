package pl.kuba6000.gtnhextranerf.machines.aluminium;

import net.minecraft.nbt.NBTTagCompound;

import com.github.bsideup.jabel.Desugar;

/**
 * Persistent contents, heat and reaction of one aluminium electrolysis cell.
 * Solids are measured in dusts, aluminium in litres and temperature in kelvins.
 */
public final class ElectrolysisCell {

    public static final double AMBIENT_TEMPERATURE = 300;
    public static final double MELTING_TEMPERATURE = 1100;
    /** Smallest electrolyte charge that carries the current, and the cryolite needed to start an empty cell */
    public static final int STARTING_CHARGE = 128;
    public static final int CAPACITY = 1024;
    /** Space alumina cannot fill, so a powder-choked cell can always take the cryolite that dissolves it */
    public static final int CRYOLITE_RESERVE = 32;
    public static final int INGOT_LITRES = 144;
    /** Depth at which the metal pool touches the anodes */
    public static final int PRODUCT_CAPACITY = 128 * INGOT_LITRES;
    public static final double BASE_EU_PER_INGOT = 81920;

    private static final int TICKS_PER_MINUTE = 1200;
    private static final double VESSEL_HEAT_CAPACITY = 4096;
    private static final double DUST_HEAT_CAPACITY = 2;
    private static final double INGOTS_PER_CRYOLITE = 0.1;
    private static final double INGOTS_PER_ALUMINA = 0.4;

    // Drawn deeper than to scale so that the smallest working charge reaches the anodes, halfway up the pot
    private static final double WORKING_FILL = 0.53;
    private static final double FULL_BATH_FILL = 0.83;
    private static final double METAL_FILL = 0.12;
    private static final int FILL_STEPS = 128;

    /** Topmost layer as a share of the pot's depth, whether it is bare metal, and its phase. */
    @Desugar
    public record Surface(float fill, boolean metal, boolean molten) {

        public static final Surface EMPTY = new Surface(0, false, false);
    }

    public enum Status {
        NEEDS_CRYOLITE,
        FROZEN,
        SHORT_CIRCUIT,
        READY
    }

    private double alumina;
    private double cryolite;
    private double powder;
    private double aluminium;
    private double temperature = AMBIENT_TEMPERATURE;

    public Status status() {
        if (electrolyte() < STARTING_CHARGE) return Status.NEEDS_CRYOLITE;
        if (!isMolten()) return Status.FROZEN;
        return aluminium >= PRODUCT_CAPACITY ? Status.SHORT_CIRCUIT : Status.READY;
    }

    public boolean isMolten() {
        return temperature >= MELTING_TEMPERATURE;
    }

    /** Returns how many of the offered dusts entered the cell. */
    public int acceptCryolite(int offered) {
        double room = canElectrolyse() ? CAPACITY - contents()
            : Math.min(CAPACITY - contents(), STARTING_CHARGE - electrolyte());
        // An incomplete charge takes the whole dust that completes it
        int accepted = accepted(offered, canElectrolyse() ? Math.floor(room) : Math.ceil(room));
        cryolite += accepted;
        coolWith(accepted);
        return accepted;
    }

    /** Returns how many of the offered dusts entered the cell. Alumina waits for a molten starting charge. */
    public int acceptAlumina(int offered) {
        if (!canElectrolyse()) return 0;
        double room = Math.min(CAPACITY - contents(), CAPACITY - CRYOLITE_RESERVE - alumina - powder);
        int accepted = accepted(offered, Math.floor(room));
        powder += accepted;
        coolWith(accepted);
        return accepted;
    }

    private int accepted(int offered, double room) {
        double limit = Math.min(offered, room);
        if (isMolten()) limit = Math.min(limit, Math.floor(dustsBeforeFreezing()));
        return (int) Math.max(0, limit);
    }

    /** Cold dust the bath can take without solidifying. The rest waits until heating catches up. */
    private double dustsBeforeFreezing() {
        double spare = (temperature - MELTING_TEMPERATURE) / (MELTING_TEMPERATURE - AMBIENT_TEMPERATURE);
        return heatCapacity() * spare / DUST_HEAT_CAPACITY;
    }

    private void coolWith(int dusts) {
        double after = heatCapacity();
        double before = after - DUST_HEAT_CAPACITY * dusts;
        double cooled = AMBIENT_TEMPERATURE + (temperature - AMBIENT_TEMPERATURE) * before / after;
        // Admission leaves a molten bath molten, so rounding must not solidify it
        temperature = isMolten() ? Math.max(MELTING_TEMPERATURE, cooled) : cooled;
    }

    /** Advances heat exchange by one tick. */
    public void heat(double power) {
        double equilibrium = equilibriumTemperature(power);
        double next = temperature + (power - heatLoss()) / heatCapacity();
        // One tick of a very large supply must not carry the temperature past its equilibrium
        temperature = temperature < equilibrium ? Math.min(next, equilibrium) : Math.max(next, equilibrium);
    }

    /** EU/t that holds the current temperature. */
    public double heatLoss() {
        double reference = referenceLoss();
        if (isMolten()) return reference * Math.pow(2, (temperature - 1200) / 100);
        return reference / 2 * (temperature - AMBIENT_TEMPERATURE) / (MELTING_TEMPERATURE - AMBIENT_TEMPERATURE);
    }

    double equilibriumTemperature(double power) {
        double ratio = power / referenceLoss();
        if (ratio >= 0.5) return 1200 + 100 * Math.log(ratio) / Math.log(2);
        return AMBIENT_TEMPERATURE + 2 * ratio * (MELTING_TEMPERATURE - AMBIENT_TEMPERATURE);
    }

    private double referenceLoss() {
        return 256 + contents() / 2;
    }

    private double heatCapacity() {
        return VESSEL_HEAT_CAPACITY + DUST_HEAT_CAPACITY * contents();
    }

    /** Dissolves settled alumina for one tick. */
    public void dissolve() {
        if (!isMolten()) return;
        double dissolved = Math.min(powder, cryolite / 2 * (temperature - 1000) / 200 / TICKS_PER_MINUTE);
        powder -= dissolved;
        alumina += dissolved;
    }

    /**
     * Turns electrolyte into aluminium with all the supplied energy, or as much as the contents and the room for metal
     * allow. Once the metal pool touches the anodes it short-circuits them and the supplied energy is wasted.
     *
     * @param overclocks voltage tiers above MV, each doubling the energy per ingot
     * @param efficiency share of the energy that does useful work
     * @return EU consumed
     */
    public long electrolyse(long energy, int overclocks, double efficiency) {
        if (energy <= 0) return 0;
        Status status = status();
        if (status == Status.SHORT_CIRCUIT) return energy;
        if (status != Status.READY) return 0;
        double share = aluminaFraction();
        double aluminaDraw = aluminaDraw(share);
        double yield = INGOTS_PER_CRYOLITE + (INGOTS_PER_ALUMINA - INGOTS_PER_CRYOLITE) * aluminaDraw;
        double cost = energyPerIngot(share, overclocks) / efficiency;
        double ingots = energy / cost;
        double limit = (PRODUCT_CAPACITY - aluminium) / INGOT_LITRES;
        if (alumina > 0) limit = Math.min(limit, alumina / aluminaDraw * yield);
        if (cryolite > 0) limit = Math.min(limit, cryolite / (1 - aluminaDraw) * yield);
        boolean limited = ingots > limit;
        if (limited) ingots = limit;
        double consumed = ingots / yield;
        alumina = Math.max(0, alumina - consumed * aluminaDraw);
        cryolite = Math.max(0, cryolite - consumed * (1 - aluminaDraw));
        aluminium = Math.min(PRODUCT_CAPACITY, aluminium + ingots * INGOT_LITRES);
        return limited ? Math.min(energy, (long) Math.ceil(limit * cost)) : energy;
    }

    /** Share of the consumed electrolyte that is alumina. The scarcer ingredient is consumed slightly slower. */
    static double aluminaDraw(double share) {
        return share + 0.3 * share * (1 - share) * (2 * share - 1);
    }

    static double energyPerIngot(double share, int overclocks) {
        double excess = Math.max(0, share - 0.5);
        return BASE_EU_PER_INGOT * (1 + share + 16 * excess * excess * excess) * Math.pow(2, overclocks);
    }

    private boolean canElectrolyse() {
        return isMolten() && electrolyte() >= STARTING_CHARGE;
    }

    /** Rounded to fixed steps, so a running cell does not change its appearance every tick. */
    public Surface surface() {
        double contents = contents();
        double bath = contents < STARTING_CHARGE ? WORKING_FILL * contents / STARTING_CHARGE
            : WORKING_FILL
                + (FULL_BATH_FILL - WORKING_FILL) * (contents - STARTING_CHARGE) / (CAPACITY - STARTING_CHARGE);
        double fill = bath + METAL_FILL * aluminium / PRODUCT_CAPACITY;
        float rounded = (float) Math.ceil(fill * FILL_STEPS) / FILL_STEPS;
        return rounded == 0 ? Surface.EMPTY : new Surface(rounded, contents < 1 && aluminium > 0, isMolten());
    }

    /** Whole litres of aluminium that can flow out. A frozen cell holds its metal. */
    public int tappableLitres() {
        return isMolten() ? (int) aluminium : 0;
    }

    public void tap(int litres) {
        if (litres < 0 || litres > tappableLitres())
            throw new IllegalArgumentException("Cannot tap " + litres + " L of aluminium");
        aluminium -= litres;
    }

    public double aluminaFraction() {
        return electrolyte() > 0 ? alumina / electrolyte() : 0;
    }

    /** Dissolved alumina and cryolite. */
    public double electrolyte() {
        return alumina + cryolite;
    }

    public double contents() {
        return electrolyte() + powder;
    }

    public double alumina() {
        return alumina;
    }

    public double cryolite() {
        return cryolite;
    }

    /** Alumina lying undissolved on the bottom. */
    public double powder() {
        return powder;
    }

    public double aluminiumLitres() {
        return aluminium;
    }

    public double temperature() {
        return temperature;
    }

    public void save(NBTTagCompound tag) {
        tag.setDouble("Alumina", alumina);
        tag.setDouble("Cryolite", cryolite);
        tag.setDouble("Powder", powder);
        tag.setDouble("Aluminium", aluminium);
        tag.setDouble("Temperature", temperature);
    }

    public void load(NBTTagCompound tag) {
        alumina = amount(tag, "Alumina", CAPACITY);
        cryolite = amount(tag, "Cryolite", CAPACITY);
        powder = amount(tag, "Powder", CAPACITY);
        aluminium = amount(tag, "Aluminium", PRODUCT_CAPACITY);
        temperature = Math.max(AMBIENT_TEMPERATURE, amount(tag, "Temperature", Double.MAX_VALUE));
    }

    private static double amount(NBTTagCompound tag, String key, double maximum) {
        double value = tag.getDouble(key);
        return value > 0 ? Math.min(value, maximum) : 0;
    }
}
