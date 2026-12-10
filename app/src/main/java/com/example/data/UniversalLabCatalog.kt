package com.example.data

data class ChemicalElementInfo(
    val atomicNumber: Int,
    val symbol: String,
    val name: String,
    val category: String,
    val summary: String,
)

data class HistoricalPracticalEntry(
    val id: String,
    val title: String,
    val pioneerAndYear: String,
    val era: String,
    val discipline: String,
    val targetRoute: String,
    val subTabIndex: Int = 0,
    val presetKey: String = "",
    val equationOrLaw: String,
    val description: String,
    val keywords: String,
)

object UniversalLabCatalog {

    val labDisciplines = listOf(
        "All",
        "Physics",
        "Chemistry",
        "Biology",
        "Mathematics",
        "Computer Science",
        "Astronomy & Space",
        "Earth & Climate",
        "Engineering & Robotics",
        "Languages",
    )

    val historicalEras = listOf(
        "All Eras",
        "Ancient & Classical (3000 BCE-1500 CE)",
        "Scientific Revolution (1500-1799)",
        "19th Century Era (1800-1899)",
        "Modern & Quantum (1900-Present)",
        "Custom University / Research",
    )

    /**
     * Exact ground-state shell electron counts (K, L, M, N, O, P, Q) for Z = 1..118,
     * preserving Aufbau subshell filling order including key d/f anomalies.
     */
    fun electronShellsFor(atomicNumber: Int): List<Int> {
        val z = atomicNumber.coerceIn(1, 118)
        // Explicit shell counts for notable transition/lanthanide/actinide exceptions
        val specialCases = mapOf(
            24 to listOf(2, 8, 13, 1), // Cr
            29 to listOf(2, 8, 18, 1), // Cu
            41 to listOf(2, 8, 18, 12, 1), // Nb
            42 to listOf(2, 8, 18, 13, 1), // Mo
            44 to listOf(2, 8, 18, 15, 1), // Ru
            45 to listOf(2, 8, 18, 16, 1), // Rh
            46 to listOf(2, 8, 18, 18), // Pd
            47 to listOf(2, 8, 18, 18, 1), // Ag
            57 to listOf(2, 8, 18, 18, 9, 2), // La
            58 to listOf(2, 8, 18, 19, 9, 2), // Ce
            64 to listOf(2, 8, 18, 25, 9, 2), // Gd
            78 to listOf(2, 8, 18, 32, 17, 1), // Pt
            79 to listOf(2, 8, 18, 32, 18, 1), // Au
            89 to listOf(2, 8, 18, 32, 18, 9, 2), // Ac
            90 to listOf(2, 8, 18, 32, 18, 10, 2), // Th
            91 to listOf(2, 8, 18, 32, 20, 9, 2), // Pa
            92 to listOf(2, 8, 18, 32, 21, 9, 2), // U
            93 to listOf(2, 8, 18, 32, 22, 9, 2), // Np
            96 to listOf(2, 8, 18, 32, 25, 9, 2), // Cm
        )
        specialCases[z]?.let { return it }

        val shells = IntArray(7)
        // Subshell sequence: (shellIndex0Based, capacity)
        val aufbau = listOf(
            0 to 2, // 1s
            1 to 2, 1 to 6, // 2s, 2p
            2 to 2, 2 to 6, // 3s, 3p
            3 to 2, 2 to 10, 3 to 6, // 4s, 3d, 4p
            4 to 2, 3 to 10, 4 to 6, // 5s, 4d, 5p
            5 to 2, 3 to 14, 4 to 10, 5 to 6, // 6s, 4f, 5d, 6p
            6 to 2, 4 to 14, 5 to 10, 6 to 6, // 7s, 5f, 6d, 7p
        )
        var remaining = z
        for ((shellIdx, cap) in aufbau) {
            if (remaining <= 0) break
            val placed = minOf(remaining, cap)
            shells[shellIdx] += placed
            remaining -= placed
        }
        return shells.toList().dropLastWhile { it == 0 }
    }

    private data class RawElement(val z: Int, val sym: String, val name: String, val cat: String, val note: String)

    private val rawElements = listOf(
        RawElement(1, "H", "Hydrogen", "Reactive Nonmetal", "1s1 • Stellar fusion fuel & protic acid ion"),
        RawElement(2, "He", "Helium", "Noble Gas", "1s2 • Cryogenic superfluid & inert alpha nucleus"),
        RawElement(3, "Li", "Lithium", "Alkali Metal", "2,1 • Lightest metal & Li-ion electrochemistry"),
        RawElement(4, "Be", "Beryllium", "Alkaline Earth", "2,2 • X-ray transparent window & aerospace alloy"),
        RawElement(5, "B", "Boron", "Metalloid", "2,3 • Electron-deficient semiconductor & borosilicate"),
        RawElement(6, "C", "Carbon", "Reactive Nonmetal", "2,4 • Organic tetravalent backbone, graphene & diamond"),
        RawElement(7, "N", "Nitrogen", "Reactive Nonmetal", "2,5 • Triple-bonded N2, Haber ammonia & DNA bases"),
        RawElement(8, "O", "Oxygen", "Reactive Nonmetal", "2,6 • Paramagnetic O2 oxidizer & Lavoisier combustion"),
        RawElement(9, "F", "Fluorine", "Halogen", "2,7 • Highest Pauling electronegativity (3.98)"),
        RawElement(10, "Ne", "Neon", "Noble Gas", "2,8 • Closed octet discharge tube emitter"),
        RawElement(11, "Na", "Sodium", "Alkali Metal", "2,8,1 • Vigorous reducing metal & action potentials"),
        RawElement(12, "Mg", "Magnesium", "Alkaline Earth", "2,8,2 • Chlorophyll core & Grignard organometallics"),
        RawElement(13, "Al", "Aluminium", "Post-Transition", "2,8,3 • Amphoteric oxide & Hall-Heroult smelting"),
        RawElement(14, "Si", "Silicon", "Metalloid", "2,8,4 • CMOS transistor wafer & silicate minerals"),
        RawElement(15, "P", "Phosphorus", "Reactive Nonmetal", "2,8,5 • ATP energy bonds & white/red allotropes"),
        RawElement(16, "S", "Sulfur", "Reactive Nonmetal", "2,8,6 • Contact process H2SO4 & disulfide bridges"),
        RawElement(17, "Cl", "Chlorine", "Halogen", "2,8,7 • Strong oxidizer & PVC/NaCl electrochemistry"),
        RawElement(18, "Ar", "Argon", "Noble Gas", "2,8,8 • Third-most abundant gas in Earth atmosphere"),
        RawElement(19, "K", "Potassium", "Alkali Metal", "2,8,8,1 • Violet flame test & cellular K+ pump"),
        RawElement(20, "Ca", "Calcium", "Alkaline Earth", "2,8,8,2 • Biomineralization & limewater CO2 test"),
        RawElement(21, "Sc", "Scandium", "Transition Metal", "3d1 • Lightweight aerospace Al-Sc alloys"),
        RawElement(22, "Ti", "Titanium", "Transition Metal", "3d2 • Biocompatible surgical & aerospace oxide"),
        RawElement(23, "V", "Vanadium", "Transition Metal", "3d3 • Multi-oxidation color states & redox flow cells"),
        RawElement(24, "Cr", "Chromium", "Transition Metal", "3d5 4s1 • Stainless passivation & dichromate redox"),
        RawElement(25, "Mn", "Manganese", "Transition Metal", "3d5 4s2 • KMnO4 titration & photosystem II water splitting"),
        RawElement(26, "Fe", "Iron", "Transition Metal", "3d6 • Ferromagnetism, hemoglobin & Haber catalyst"),
        RawElement(27, "Co", "Cobalt", "Transition Metal", "3d7 • Vitamin B12 core & coordination complexes"),
        RawElement(28, "Ni", "Nickel", "Transition Metal", "3d8 • Sabatier hydrogenation catalyst & superalloys"),
        RawElement(29, "Cu", "Copper", "Transition Metal", "3d10 4s1 • High conductivity, Daniell cell & Fehling test"),
        RawElement(30, "Zn", "Zinc", "Transition Metal", "3d10 4s2 • Galvanization, voltaic pile & carbonic anhydrase"),
        RawElement(31, "Ga", "Gallium", "Post-Transition", "Mendeleev's Eka-Aluminium; melts at 29.8 C"),
        RawElement(32, "Ge", "Germanium", "Metalloid", "Mendeleev's Eka-Silicon; first transistor crystal"),
        RawElement(33, "As", "Arsenic", "Metalloid", "n-type GaAs optoelectronics & Marsh test"),
        RawElement(34, "Se", "Selenium", "Reactive Nonmetal", "Photoconductivity in light meters & selenoproteins"),
        RawElement(35, "Br", "Bromine", "Halogen", "Only liquid nonmetal; alkene unsaturation water test"),
        RawElement(36, "Kr", "Krypton", "Noble Gas", "High-intensity flashlamps & atomic meter standard history"),
        RawElement(37, "Rb", "Rubidium", "Alkali Metal", "Bose-Einstein condensate & atomic clock spectroscopy"),
        RawElement(38, "Sr", "Strontium", "Alkaline Earth", "Crimson pyrotechnic flame & optical lattice clocks"),
        RawElement(39, "Y", "Yttrium", "Transition Metal", "YBCO high-Tc superconductors & YAG lasers"),
        RawElement(40, "Zr", "Zirconium", "Transition Metal", "Low neutron capture nuclear cladding & zirconia"),
        RawElement(41, "Nb", "Niobium", "Transition Metal", "Superconducting MRI & particle accelerator cavities"),
        RawElement(42, "Mo", "Molybdenum", "Transition Metal", "Nitrogenase biological N2 fixation & hydrodesulfurization"),
        RawElement(43, "Tc", "Technetium", "Transition Metal", "First synthetic element; Tc-99m SPECT imaging"),
        RawElement(44, "Ru", "Ruthenium", "Transition Metal", "Grubbs metathesis catalysis & solar dye sensitizers"),
        RawElement(45, "Rh", "Rhodium", "Transition Metal", "Wilkinson hydrogenation & three-way catalytic converters"),
        RawElement(46, "Pd", "Palladium", "Transition Metal", "Suzuki/Heck C-C cross-coupling & hydrogen storage"),
        RawElement(47, "Ag", "Silver", "Transition Metal", "Highest electrical conductivity & Tollens mirror test"),
        RawElement(48, "Cd", "Cadmium", "Transition Metal", "CdSe quantum dots & control rods"),
        RawElement(49, "In", "Indium", "Post-Transition", "ITO transparent touchscreens & cryogenic seals"),
        RawElement(50, "Sn", "Tin", "Post-Transition", "Bronze alloy history, solder & organotin chemistry"),
        RawElement(51, "Sb", "Antimony", "Metalloid", "Flame-retardant oxides & thermoelectric alloys"),
        RawElement(52, "Te", "Tellurium", "Metalloid", "CdTe solar photovoltaics & phase-change memory"),
        RawElement(53, "I", "Iodine", "Halogen", "Sublimation violet vapor, starch indicator & thyroid hormone"),
        RawElement(54, "Xe", "Xenon", "Noble Gas", "First noble gas compound (XePtF6) & Hall-effect ion thrusters"),
        RawElement(55, "Cs", "Cesium", "Alkali Metal", "SI second definition via 9.19 GHz hyperfine transition"),
        RawElement(56, "Ba", "Barium", "Alkaline Earth", "Apple-green flame, BaSO4 contrast & Meissner YBCO"),
        RawElement(57, "La", "Lanthanum", "Lanthanide", "High-refractive optical glass & NiMH electrodes"),
        RawElement(58, "Ce", "Cerium", "Lanthanide", "Fenton-like redox ceria catalysts & ferrocerium flints"),
        RawElement(59, "Pr", "Praseodymium", "Lanthanide", "Didymium glassblower safety goggles & strong magnets"),
        RawElement(60, "Nd", "Neodymium", "Lanthanide", "Nd2Fe14B strongest permanent magnets & Nd:YAG laser"),
        RawElement(61, "Pm", "Promethium", "Lanthanide", "Radioactive rare earth used in beta nuclear micro-batteries"),
        RawElement(62, "Sm", "Samarium", "Lanthanide", "SmCo5 high-temperature magnets & neutron capture"),
        RawElement(63, "Eu", "Europium", "Lanthanide", "Red/blue OLED & banknote anti-counterfeit phosphors"),
        RawElement(64, "Gd", "Gadolinium", "Lanthanide", "7 unpaired f-electrons; MRI contrast & magnetic cooling"),
        RawElement(65, "Tb", "Terbium", "Lanthanide", "Green solid-state phosphors & magnetostrictive Terfenol-D"),
        RawElement(66, "Dy", "Dysprosium", "Lanthanide", "Preserves coercivity in EV traction motor magnets"),
        RawElement(67, "Ho", "Holmium", "Lanthanide", "Highest magnetic moment of naturally occurring elements"),
        RawElement(68, "Er", "Erbium", "Lanthanide", "EDFA optical fiber amplifiers powering internet backbones"),
        RawElement(69, "Tm", "Thulium", "Lanthanide", "Portable X-ray source & thulium fiber surgical lasers"),
        RawElement(70, "Yb", "Ytterbium", "Lanthanide", "Optical atomic clocks & high-power fiber lasers"),
        RawElement(71, "Lu", "Lutetium", "Lanthanide", "PET scanner LYSO scintillators & petroleum cracking"),
        RawElement(72, "Hf", "Hafnium", "Transition Metal", "High-k HfO2 gate dielectric in modern CPUs"),
        RawElement(73, "Ta", "Tantalum", "Transition Metal", "Micro-capacitors & ultra-corrosion-resistant vessels"),
        RawElement(74, "W", "Tungsten", "Transition Metal", "Highest metal melting point (3422 C) & X-ray anodes"),
        RawElement(75, "Re", "Rhenium", "Transition Metal", "Single-crystal jet turbine blades & reforming catalysts"),
        RawElement(76, "Os", "Osmium", "Transition Metal", "Densest naturally occurring element & OsO4 dihydroxylation"),
        RawElement(77, "Ir", "Iridium", "Transition Metal", "K-Pg asteroid clay marker & OLED triplet emitters"),
        RawElement(78, "Pt", "Platinum", "Transition Metal", "Standard Hydrogen Electrode (SHE) & fuel cell catalysis"),
        RawElement(79, "Au", "Gold", "Transition Metal", "Rutherford gold foil alpha scattering & relativistic color"),
        RawElement(80, "Hg", "Mercury", "Transition Metal", "Torricelli barometer, liquid metal & polarography"),
        RawElement(81, "Tl", "Thallium", "Post-Transition", "Infrared optics & myocardial perfusion scintigraphy"),
        RawElement(82, "Pb", "Lead", "Post-Transition", "Radiogenic dating endpoint, radiation shield & lead-acid cell"),
        RawElement(83, "Bi", "Bismuth", "Post-Transition", "Strong diamagnetism & spiral iridescent hopper crystals"),
        RawElement(84, "Po", "Polonium", "Post-Transition", "Discovered by Marie & Pierre Curie (1898); alpha source"),
        RawElement(85, "At", "Astatine", "Halogen", "Rarest naturally occurring Earth element; alpha therapy"),
        RawElement(86, "Rn", "Radon", "Noble Gas", "Dense radioactive noble gas from radium decay"),
        RawElement(87, "Fr", "Francium", "Alkali Metal", "Heaviest natural alkali metal; relativistic spectroscopy"),
        RawElement(88, "Ra", "Radium", "Alkaline Earth", "Curie radioluminescence & foundational nuclear physics"),
        RawElement(89, "Ac", "Actinium", "Actinide", "Targeted alpha radiotherapy & actinide series prototype"),
        RawElement(90, "Th", "Thorium", "Actinide", "Fertile nuclear fuel abundant in Indian monazite sands"),
        RawElement(91, "Pa", "Protactinium", "Actinide", "Deep-ocean sedimentation chronometer"),
        RawElement(92, "U", "Uranium", "Actinide", "Meitner-Hahn nuclear fission discovery & Becquerel rays"),
        RawElement(93, "Np", "Neptunium", "Actinide", "First synthetic transuranium actinide (1940)"),
        RawElement(94, "Pu", "Plutonium", "Actinide", "Pu-238 RTG power for Voyager, Curiosity & Perseverance"),
        RawElement(95, "Am", "Americium", "Actinide", "Ionization smoke detectors & neutron spectroscopy"),
        RawElement(96, "Cm", "Curium", "Actinide", "Alpha Particle X-Ray Spectrometer on Mars rovers"),
        RawElement(97, "Bk", "Berkelium", "Actinide", "Target actinide for superheavy tennessine synthesis"),
        RawElement(98, "Cf", "Californium", "Actinide", "Cf-252 intense spontaneous fission neutron starter"),
        RawElement(99, "Es", "Einsteinium", "Actinide", "Synthesized in 1952 thermonuclear debris analysis"),
        RawElement(100, "Fm", "Fermium", "Actinide", "Last element reachable by neutron capture alone"),
        RawElement(101, "Md", "Mendelevium", "Actinide", "Atom-at-a-time recoil chemistry honoring Mendeleev"),
        RawElement(102, "No", "Nobelium", "Actinide", "Heavy-ion fusion actinide with stable +2 oxidation state"),
        RawElement(103, "Lr", "Lawrencium", "Actinide", "Relativistic p1/2 valence orbital anomaly"),
        RawElement(104, "Rf", "Rutherfordium", "Transition Metal", "First transactinide superheavy element (Group 4)"),
        RawElement(105, "Db", "Dubnium", "Transition Metal", "Group 5 superheavy gas-phase halide chemistry"),
        RawElement(106, "Sg", "Seaborgium", "Transition Metal", "Forms volatile Sg(CO)6 carbonyl complex"),
        RawElement(107, "Bh", "Bohrium", "Transition Metal", "Group 7 superheavy oxychloride BhO3Cl studies"),
        RawElement(108, "Hs", "Hassium", "Transition Metal", "Volatile HsO4 tetroxide matching osmium chemistry"),
        RawElement(109, "Mt", "Meitnerium", "Unknown/Superheavy", "Honors Lise Meitner, pioneer of nuclear fission"),
        RawElement(110, "Ds", "Darmstadtium", "Unknown/Superheavy", "Heavy-ion cold fusion synthesis at GSI"),
        RawElement(111, "Rg", "Roentgenium", "Unknown/Superheavy", "Relativistic 6d-7s shift predicts noble reactivity"),
        RawElement(112, "Cn", "Copernicium", "Unknown/Superheavy", "Behaves like a volatile closed-shell metal/gas"),
        RawElement(113, "Nh", "Nihonium", "Unknown/Superheavy", "Cold-fusion Bi+Zn synthesis (RIKEN)"),
        RawElement(114, "Fl", "Flerovium", "Unknown/Superheavy", "Spin-orbit stabilization near Island of Stability"),
        RawElement(115, "Mc", "Moscovium", "Unknown/Superheavy", "48Ca + 243Am hot-fusion nuclear structure probe"),
        RawElement(116, "Lv", "Livermorium", "Unknown/Superheavy", "48Ca + 248Cm chalcogen superheavy analog"),
        RawElement(117, "Ts", "Tennessine", "Unknown/Superheavy", "Relativistic metalloid character in Group 17"),
        RawElement(118, "Og", "Oganesson", "Unknown/Superheavy", "Heaviest IUPAC element; diffuse relativistic electron cloud"),
    )

    val allElements: List<ChemicalElementInfo> = rawElements.map { r ->
        val shells = electronShellsFor(r.z).joinToString("-")
        ChemicalElementInfo(
            atomicNumber = r.z,
            symbol = r.sym,
            name = "${r.name} (${r.sym})",
            category = r.cat,
            summary = "Shells $shells • ${r.cat} • ${r.note}",
        )
    }

    val historicalArchive: List<HistoricalPracticalEntry> = listOf(
        // Ancient & Classical
        HistoricalPracticalEntry(
            id = "hist_archimedes",
            title = "Archimedes' Buoyancy & Crown Density",
            pioneerAndYear = "Archimedes of Syracuse (~240 BCE)",
            era = "Ancient & Classical (3000 BCE-1500 CE)",
            discipline = "Physics",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Archimedes Buoyancy",
            equationOrLaw = "F_b = rho_fluid * V_submerged * g",
            description = "Measure water displacement to determine specific gravity and purity of irregular solids.",
            keywords = "archimedes buoyancy fluid water displacement density ancient physics hydrostatics",
        ),
        HistoricalPracticalEntry(
            id = "hist_eratosthenes",
            title = "Eratosthenes Earth Circumference Shadow Lab",
            pioneerAndYear = "Eratosthenes of Cyrene (~240 BCE)",
            era = "Ancient & Classical (3000 BCE-1500 CE)",
            discipline = "Astronomy & Space",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Eratosthenes Shadow Earth Radius",
            equationOrLaw = "C = (360 deg / theta_shadow) * distance_Syene_Alexandria",
            description = "Compute planetary circumference from solar zenith angles at solstice.",
            keywords = "eratosthenes earth circumference astronomy shadow geometry sun radius",
        ),
        HistoricalPracticalEntry(
            id = "hist_alhazen",
            title = "Ibn al-Haytham (Alhazen) Camera Obscura & Rays",
            pioneerAndYear = "Ibn al-Haytham (1021 CE)",
            era = "Ancient & Classical (3000 BCE-1500 CE)",
            discipline = "Physics",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Prism Optics Refraction",
            equationOrLaw = "Rectilinear light propagation & inverted pinhole projection",
            description = "Demonstrate straight-line ray geometry, inverted pinhole images, and optical empirical method.",
            keywords = "alhazen optics pinhole camera obscura light ray rectilinear ancient",
        ),
        HistoricalPracticalEntry(
            id = "hist_jabir",
            title = "Jabir ibn Hayyan Alembic Distillation & Crystallization",
            pioneerAndYear = "Jabir ibn Hayyan (~800 CE)",
            era = "Ancient & Classical (3000 BCE-1500 CE)",
            discipline = "Chemistry",
            targetRoute = "science_lab",
            subTabIndex = 1,
            presetKey = "8",
            equationOrLaw = "Phase separation via boiling-point differential & crystal purification",
            description = "Early experimental alchemy foundations: fractional distillation, calcination, and mineral acids.",
            keywords = "jabir distillation crystallization alchemy chemistry boiling separation",
        ),
        HistoricalPracticalEntry(
            id = "hist_euclid",
            title = "Euclid's Elements & Compass-Straightedge Proofs",
            pioneerAndYear = "Euclid & Aryabhata (~300 BCE - 499 CE)",
            era = "Ancient & Classical (3000 BCE-1500 CE)",
            discipline = "Mathematics",
            targetRoute = "math_lab",
            subTabIndex = 2,
            presetKey = "Algebra",
            equationOrLaw = "a^2 + b^2 = c^2; sin(theta) chord tables; infinite primes",
            description = "Construct perpendicular bisectors, prove infinitely many primes, and compute classical sine chords.",
            keywords = "euclid aryabhata geometry primes sine chord proof classical mathematics",
        ),
        // Scientific Revolution (1500-1799)
        HistoricalPracticalEntry(
            id = "hist_galileo_pendulum",
            title = "Galileo's Pendulum Isochronism & Inclined Plane",
            pioneerAndYear = "Galileo Galilei (1581-1609)",
            era = "Scientific Revolution (1500-1799)",
            discipline = "Physics",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Simple Pendulum (Galileo SHM)",
            equationOrLaw = "T = 2*pi * sqrt(L / g) • x = 0.5 * a * t^2",
            description = "Verify period independence from bob mass and uniform gravitational acceleration.",
            keywords = "galileo pendulum period inclined plane gravity acceleration shm oscillation",
        ),
        HistoricalPracticalEntry(
            id = "hist_torricelli",
            title = "Torricelli Mercury Barometer & Atmospheric Pressure",
            pioneerAndYear = "Evangelista Torricelli (1643)",
            era = "Scientific Revolution (1500-1799)",
            discipline = "Physics",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Boyle's Ideal Gas Piston (P*V = nRT)",
            equationOrLaw = "P_atm = rho_Hg * g * h (approx. 760 mmHg = 101.325 kPa)",
            description = "Measure atmospheric column weight and sustained Torricellian vacuum.",
            keywords = "torricelli barometer mercury atmospheric pressure vacuum physics",
        ),
        HistoricalPracticalEntry(
            id = "hist_boyle",
            title = "Boyle's Law J-Tube Compressibility (PV = Constant)",
            pioneerAndYear = "Robert Boyle (1662)",
            era = "Scientific Revolution (1500-1799)",
            discipline = "Chemistry",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Boyle's Ideal Gas Piston (P*V = nRT)",
            equationOrLaw = "P1 * V1 = P2 * V2 (at constant T and n)",
            description = "Observe inverse pressure-volume curves for confined isothermal gases.",
            keywords = "boyle gas law pressure volume piston thermodynamics chemistry physics",
        ),
        HistoricalPracticalEntry(
            id = "hist_hooke",
            title = "Robert Hooke's Micrographia Cell Discovery (1665)",
            pioneerAndYear = "Robert Hooke & Antonie van Leeuwenhoek (1665-1676)",
            era = "Scientific Revolution (1500-1799)",
            discipline = "Biology",
            targetRoute = "science_lab",
            subTabIndex = 2,
            presetKey = "Eukaryotic Cell Structure",
            equationOrLaw = "First optical resolution of plant cell walls & single-cell animalcules",
            description = "Examine cork cell walls and single-celled microorganisms using compound lenses.",
            keywords = "hooke leeuwenhoek cell microscope micrographia biology cork discovery",
        ),
        HistoricalPracticalEntry(
            id = "hist_newton_prism",
            title = "Newton's Prism White-Light Spectrum Experimentum Crucis",
            pioneerAndYear = "Isaac Newton (1666)",
            era = "Scientific Revolution (1500-1799)",
            discipline = "Physics",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Prism Optics Refraction",
            equationOrLaw = "n(lambda) dispersion separates composite sunlight into monochromatic bands",
            description = "Disperse white sunlight through glass prisms and recombine spectral colors.",
            keywords = "newton prism spectrum dispersion optics rainbow refraction light",
        ),
        HistoricalPracticalEntry(
            id = "hist_lavoisier",
            title = "Lavoisier Conservation of Mass & Oxygen Combustion",
            pioneerAndYear = "Antoine & Marie-Anne Lavoisier (1774-1789)",
            era = "Scientific Revolution (1500-1799)",
            discipline = "Chemistry",
            targetRoute = "science_lab",
            subTabIndex = 1,
            presetKey = "8",
            equationOrLaw = "2 HgO (s) -> 2 Hg (l) + O2 (g) • Sum(m_reactants) = Sum(m_products)",
            description = "Disprove phlogiston theory via sealed-bell-jar mass balance and oxygen quantification.",
            keywords = "lavoisier oxygen conservation mass combustion stoichiometry chemistry",
        ),
        HistoricalPracticalEntry(
            id = "hist_volta",
            title = "Voltaic Pile Electrochemical Battery",
            pioneerAndYear = "Alessandro Volta (1800)",
            era = "Scientific Revolution (1500-1799)",
            discipline = "Chemistry",
            targetRoute = "science_lab",
            subTabIndex = 1,
            presetKey = "30",
            equationOrLaw = "Zn + Cu2+ -> Zn2+ + Cu (Continuous Galvanic EMF)",
            description = "Stack zinc-copper discs with brine electrolyte to generate continuous electric current.",
            keywords = "volta battery pile electrochemistry galvanic zinc copper current",
        ),
        // 19th Century Era (1800-1899)
        HistoricalPracticalEntry(
            id = "hist_young_slits",
            title = "Thomas Young's Double-Slit Wave Interference",
            pioneerAndYear = "Thomas Young (1801)",
            era = "19th Century Era (1800-1899)",
            discipline = "Physics",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Young's Double-Slit Interference",
            equationOrLaw = "d * sin(theta) = m * lambda • Fringe spacing y = m*lambda*D/d",
            description = "Demonstrate constructive and destructive wave interference fringes of coherent light.",
            keywords = "young double slit interference wave optics fringe wavelength diffraction",
        ),
        HistoricalPracticalEntry(
            id = "hist_faraday",
            title = "Faraday Electromagnetic Induction & Electrolysis Laws",
            pioneerAndYear = "Michael Faraday (1831-1834)",
            era = "19th Century Era (1800-1899)",
            discipline = "Physics",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Ohm's Law Circuit",
            equationOrLaw = "EMF = -N * dPhi_B/dt • m = (Q / F) * (M / z)",
            description = "Induce current from changing magnetic flux and measure Faraday electrochemical equivalents.",
            keywords = "faraday induction magnetic flux coil emf electrolysis laws",
        ),
        HistoricalPracticalEntry(
            id = "hist_pasteur",
            title = "Pasteur's Swan-Neck Flask Germ Theory Proof",
            pioneerAndYear = "Louis Pasteur (1859)",
            era = "19th Century Era (1800-1899)",
            discipline = "Biology",
            targetRoute = "science_lab",
            subTabIndex = 2,
            presetKey = "Pasteur Swan-Neck Germ Theory Practical",
            equationOrLaw = "Sterilized broth remains microbe-free until exposed to airborne spores",
            description = "Refute spontaneous generation with boiled nutrient broth in S-curved flasks.",
            keywords = "pasteur swan neck flask germ theory sterilization microbiology biology",
        ),
        HistoricalPracticalEntry(
            id = "hist_mendel",
            title = "Gregor Mendel Pea Hybridization & Punnett Ratios",
            pioneerAndYear = "Gregor Mendel (1865)",
            era = "19th Century Era (1800-1899)",
            discipline = "Biology",
            targetRoute = "science_lab",
            subTabIndex = 2,
            presetKey = "Mendel Pea Genetics & Punnett Ratio Lab",
            equationOrLaw = "Monohybrid F2 = 3:1 • Dihybrid F2 = 9:3:3:1",
            description = "Analyze dominant/recessive inheritance and independent assortment across thousands of crosses.",
            keywords = "mendel genetics pea punnett square segregation assortment biology",
        ),
        HistoricalPracticalEntry(
            id = "hist_mendeleev",
            title = "Mendeleev Periodic Law & Eka-Element Predictions",
            pioneerAndYear = "Dmitri Mendeleev (1869)",
            era = "19th Century Era (1800-1899)",
            discipline = "Chemistry",
            targetRoute = "science_lab",
            subTabIndex = 1,
            presetKey = "31",
            equationOrLaw = "Chemical properties vary periodically with atomic number Z (1..118)",
            description = "Explore full 118-element shell periodicity, Gallium/Germanium gaps, and valence trends.",
            keywords = "mendeleev periodic table 118 elements shells trends chemistry",
        ),
        HistoricalPracticalEntry(
            id = "hist_michelson_morley",
            title = "Michelson-Morley Luminiferous Aether Interferometer",
            pioneerAndYear = "Albert Michelson & Edward Morley (1887)",
            era = "19th Century Era (1800-1899)",
            discipline = "Physics",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Young's Double-Slit Interference",
            equationOrLaw = "Null fringe shift proves speed of light c is invariant across inertial frames",
            description = "Split light along orthogonal arms on mercury-floated sandstone to test constancy of c.",
            keywords = "michelson morley interferometer speed of light relativity aether",
        ),
        HistoricalPracticalEntry(
            id = "hist_curie",
            title = "Marie & Pierre Curie Radiometric Mineral Isolation",
            pioneerAndYear = "Marie & Pierre Curie (1898)",
            era = "19th Century Era (1800-1899)",
            discipline = "Chemistry",
            targetRoute = "science_lab",
            subTabIndex = 1,
            presetKey = "88",
            equationOrLaw = "N(t) = N0 * e^(-lambda * t) • t_1/2 = ln(2)/lambda",
            description = "Trace pitchblende fractionation, electrometer ionization measurement, Po-84 & Ra-88.",
            keywords = "curie radium polonium radioactivity half life nuclear pitchblende",
        ),
        HistoricalPracticalEntry(
            id = "hist_thomson",
            title = "J.J. Thomson Cathode Ray e/m Electron Discovery",
            pioneerAndYear = "J.J. Thomson (1897)",
            era = "19th Century Era (1800-1899)",
            discipline = "Physics",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Ohm's Law Circuit",
            equationOrLaw = "e / m = E / (B^2 * r) = 1.7588 x 10^11 C/kg",
            description = "Balance crossed electric and magnetic deflection fields to prove subatomic electrons.",
            keywords = "thomson cathode ray electron charge mass ratio atomic physics",
        ),
        // Modern & Quantum (1900-Present)
        HistoricalPracticalEntry(
            id = "hist_photoelectric",
            title = "Einstein & Lenard Photoelectric Effect Threshold Lab",
            pioneerAndYear = "Albert Einstein & Philipp Lenard (1905)",
            era = "Modern & Quantum (1900-Present)",
            discipline = "Physics",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Young's Double-Slit Interference",
            equationOrLaw = "K_max = h * nu - phi (Planck constant h = 6.626e-34 J*s)",
            description = "Measure stopping potential vs light frequency proving quantized photon packets.",
            keywords = "einstein photoelectric effect photon planck work function quantum",
        ),
        HistoricalPracticalEntry(
            id = "hist_rutherford",
            title = "Rutherford-Geiger-Marsden Gold Foil Alpha Scattering",
            pioneerAndYear = "Ernest Rutherford, Geiger & Marsden (1909)",
            era = "Modern & Quantum (1900-Present)",
            discipline = "Physics",
            targetRoute = "science_lab",
            subTabIndex = 1,
            presetKey = "79",
            equationOrLaw = "Large-angle Coulomb scattering proves dense positively charged nucleus",
            description = "Analyze alpha particle backscattering angles on thin 79-Au gold foil.",
            keywords = "rutherford gold foil alpha scattering nucleus atomic model chemistry physics",
        ),
        HistoricalPracticalEntry(
            id = "hist_haber",
            title = "Haber-Bosch High-Pressure Catalytic Ammonia Synthesis",
            pioneerAndYear = "Fritz Haber & Carl Bosch (1909-1913)",
            era = "Modern & Quantum (1900-Present)",
            discipline = "Chemistry",
            targetRoute = "science_lab",
            subTabIndex = 1,
            presetKey = "7",
            equationOrLaw = "N2 (g) + 3H2 (g) <-> 2NH3 (g)  (Delta H = -92.4 kJ/mol)",
            description = "Optimize Le Chatelier pressure/temperature balance over promoted iron catalysts.",
            keywords = "haber bosch ammonia nitrogen catalyst equilibrium chemistry",
        ),
        HistoricalPracticalEntry(
            id = "hist_franklin_dna",
            title = "Rosalind Franklin Photo 51 X-Ray DNA Diffraction",
            pioneerAndYear = "Rosalind Franklin, Watson & Crick (1953)",
            era = "Modern & Quantum (1900-Present)",
            discipline = "Biology",
            targetRoute = "science_lab",
            subTabIndex = 2,
            presetKey = "Molecular Genetics & DNA Replication",
            equationOrLaw = "Helical cross-pattern spacing: 3.4 A base rise, 34 A pitch (10 bp/turn)",
            description = "Interpret X-ray fiber diffraction symmetry revealing antiparallel double helix DNA.",
            keywords = "rosalind franklin photo 51 dna helix diffraction genetics molecular biology",
        ),
        HistoricalPracticalEntry(
            id = "hist_miller_urey",
            title = "Miller-Urey Prebiotic Spark Discharge Amino Acid Lab",
            pioneerAndYear = "Stanley Miller & Harold Urey (1953)",
            era = "Modern & Quantum (1900-Present)",
            discipline = "Biology",
            targetRoute = "science_lab",
            subTabIndex = 2,
            presetKey = "Miller-Urey Prebiotic Synthesis Lab",
            equationOrLaw = "CH4 + NH3 + H2 + H2O + spark -> Glycine, Alanine & organic monomers",
            description = "Simulate early Earth atmospheric lightning reactions producing abiotic amino acids.",
            keywords = "miller urey abiogenesis origin of life amino acid spark biology chemistry",
        ),
        HistoricalPracticalEntry(
            id = "hist_pcr",
            title = "Kary Mullis PCR Thermal Cycling & DNA Amplification",
            pioneerAndYear = "Kary Mullis (1983)",
            era = "Modern & Quantum (1900-Present)",
            discipline = "Biology",
            targetRoute = "science_lab",
            subTabIndex = 2,
            presetKey = "PCR & CRISPR-Cas9 Biotechnology Lab",
            equationOrLaw = "N_copies = N0 * 2^n cycles (95 C Denature -> 55 C Anneal -> 72 C Extend)",
            description = "Exponentially amplify target DNA segments using thermostable Taq polymerase.",
            keywords = "pcr polymerase chain reaction dna amplification taq biotech crispr",
        ),
        HistoricalPracticalEntry(
            id = "hist_ligo",
            title = "LIGO Laser Interferometer Gravitational Wave Detection",
            pioneerAndYear = "LIGO Scientific Collaboration (2015)",
            era = "Modern & Quantum (1900-Present)",
            discipline = "Astronomy & Space",
            targetRoute = "science_lab",
            subTabIndex = 0,
            presetKey = "Young's Double-Slit Interference",
            equationOrLaw = "Strain h = Delta_L / L ~ 10^-21 across 4 km Fabry-Perot arms",
            description = "Detect spacetime ripples from binary black-hole coalescence via laser phase shift.",
            keywords = "ligo gravitational waves einstein black hole astronomy interferometer",
        ),
        HistoricalPracticalEntry(
            id = "hist_fourier",
            title = "Fourier Harmonic Series & Wave Synthesis Lab",
            pioneerAndYear = "Joseph Fourier (1822)",
            era = "19th Century Era (1800-1899)",
            discipline = "Mathematics",
            targetRoute = "math_lab",
            subTabIndex = 0,
            presetKey = "Fourier Square Wave",
            equationOrLaw = "f(x) = (4/pi) * sum(sin((2k-1)*x) / (2k-1))",
            description = "Synthesize sharp square waves and complex signals out of pure sine harmonics.",
            keywords = "fourier series wave harmonic signal math synthesis calculus",
        ),
        HistoricalPracticalEntry(
            id = "hist_logistic_chaos",
            title = "May-Feigenbaum Logistic Chaos & Bifurcation Curve",
            pioneerAndYear = "Robert May & Mitchell Feigenbaum (1976)",
            era = "Modern & Quantum (1900-Present)",
            discipline = "Mathematics",
            targetRoute = "math_lab",
            subTabIndex = 0,
            presetKey = "Logistic Growth & Chaos",
            equationOrLaw = "f(x) = r * x * (1 - x) • Feigenbaum delta = 4.669...",
            description = "Explore nonlinear population dynamics, period doubling, and deterministic chaos.",
            keywords = "chaos logistic map feigenbaum population nonlinear math",
        ),
        HistoricalPracticalEntry(
            id = "hist_gauss",
            title = "Gauss Normal Bell Distribution & Monte Carlo Pi",
            pioneerAndYear = "Carl Friedrich Gauss & Stanislaw Ulam (1809 / 1946)",
            era = "Modern & Quantum (1900-Present)",
            discipline = "Mathematics",
            targetRoute = "math_lab",
            subTabIndex = 0,
            presetKey = "Gaussian Bell Curve",
            equationOrLaw = "f(x) = a * exp(-((x - b)^2) / (2 * c^2)) • Pi ~ 4 * N_inside / N_total",
            description = "Visualize bell curves, standard deviation spread, and randomized Monte Carlo Pi convergence.",
            keywords = "gauss normal distribution bell curve monte carlo pi probability statistics",
        ),
        HistoricalPracticalEntry(
            id = "hist_turing",
            title = "Alan Turing Universal Machine & Halting Problem Lab",
            pioneerAndYear = "Alan Turing (1936)",
            era = "Modern & Quantum (1900-Present)",
            discipline = "Computer Science",
            targetRoute = "coding_tutor",
            subTabIndex = 0,
            presetKey = "Python",
            equationOrLaw = "Any computable algorithm reduces to finite state tape transitions",
            description = "Simulate state-machine algorithms, complexity bounds, and computability limits.",
            keywords = "turing machine computation algorithms computer science python automata",
        ),
    )

    fun buildDynamicPractical(query: String, preferredDiscipline: String = "Physics"): HistoricalPracticalEntry {
        val clean = query.trim().ifBlank { "Custom Scientific Investigation" }
        val inferredDiscipline = when {
            preferredDiscipline != "All" -> preferredDiscipline
            clean.contains("chem", true) || clean.contains("acid", true) || clean.contains("mol", true) || clean.contains("titrat", true) -> "Chemistry"
            clean.contains("bio", true) || clean.contains("cell", true) || clean.contains("gene", true) || clean.contains("dna", true) || clean.contains("enzyme", true) -> "Biology"
            clean.contains("math", true) || clean.contains("calc", true) || clean.contains("matrix", true) || clean.contains("prime", true) || clean.contains("integral", true) -> "Mathematics"
            clean.contains("code", true) || clean.contains("algo", true) || clean.contains("python", true) || clean.contains("java", true) -> "Computer Science"
            else -> "Physics"
        }
        val (route, subIdx) = when (inferredDiscipline) {
            "Chemistry" -> "science_lab" to 1
            "Biology" -> "science_lab" to 2
            "Mathematics" -> "math_lab" to 2
            "Computer Science" -> "coding_tutor" to 0
            "Languages" -> "language_centre" to 0
            else -> "science_lab" to 0
        }
        return HistoricalPracticalEntry(
            id = "unlimited_${clean.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(36)}",
            title = clean,
            pioneerAndYear = "Unlimited AI Experiment Generator",
            era = "Custom University / Research",
            discipline = inferredDiscipline,
            targetRoute = route,
            subTabIndex = subIdx,
            presetKey = "CUSTOM:$clean",
            equationOrLaw = "Interactive AI Virtual Workbench (Laws, Equations, Observation Table & Viva)",
            description = "Run full historical & quantitative experiment simulation for \"$clean\".",
            keywords = clean.lowercase(),
        )
    }
}
