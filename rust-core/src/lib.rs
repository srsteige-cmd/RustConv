uniffi::setup_scaffolding!();

/// Supported unit conversion categories.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, uniffi::Enum)]
pub enum Category {
    Length,
    Mass,
    Temperature,
    Volume,
    Area,
    Speed,
    Time,
    DigitalStorage,
    DataTransfer,
    Energy,
    Pressure,
    Power,
}

/// Controls how converted floating-point numbers are formatted.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, uniffi::Enum)]
pub enum NotationMode {
    /// Smart decimal up to `max_decimals` (trimming trailing zeros), switching to scientific for `< 1e-6` or `>= 1e12`.
    Auto,
    /// Fixed number of decimal places (`max_decimals`), keeping trailing zeros (e.g. `32.00`).
    Fixed,
    /// Always scientific notation with `max_decimals` fractional digits in the mantissa (e.g. `1.6093e3`).
    Scientific,
}

/// User-configurable precision and number-formatting preferences.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct FormatOptions {
    pub notation: NotationMode,
    pub max_decimals: u8,
    pub use_grouping: bool,
}

impl Default for FormatOptions {
    fn default() -> Self {
        Self {
            notation: NotationMode::Auto,
            max_decimals: 6,
            use_grouping: true,
        }
    }
}

/// Metadata for a unit category, including sensible default units for UI initialization.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct CategoryInfo {
    pub category: Category,
    pub name: String,
    pub subtitle: String,
    pub default_from_unit_id: String,
    pub default_to_unit_id: String,
}

/// Public descriptor for a single unit.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct UnitInfo {
    pub id: String,
    pub name: String,
    pub symbol: String,
    pub category: Category,
}

/// Validated metadata for a bookmarked (favorite) conversion pair.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FavoritePairInfo {
    /// Canonical pair key `"from_id:to_id"`.
    pub key: String,
    pub category: Category,
    pub category_name: String,
    pub from_unit: UnitInfo,
    pub to_unit: UnitInfo,
    /// Compact badge label such as `"km ⇄ mi"`.
    pub label: String,
}

/// Full result of converting a value from one unit to another.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ConversionResult {
    pub input_value: f64,
    pub output_value: f64,
    /// Human-friendly display string formatted according to `FormatOptions`.
    pub formatted_output: String,
    /// Plain numeric string (no thousands commas) suitable for clipboard or input fields.
    pub editable_output: String,
    pub from_unit: UnitInfo,
    pub to_unit: UnitInfo,
    /// Readable scale factor or affine formula summary (e.g. "1 km = 0.621371 mi").
    pub formula_summary: String,
}

/// Errors returned by conversion operations.
#[derive(Debug, Clone, PartialEq, Eq, thiserror::Error, uniffi::Error)]
pub enum ConversionError {
    #[error("Unknown unit ID: '{unit_id}'")]
    UnknownUnit { unit_id: String },

    #[error("Cannot convert between incompatible categories: {from_category} and {to_category}")]
    IncompatibleCategories {
        from_category: String,
        to_category: String,
    },

    #[error("Invalid numeric value: {reason}")]
    InvalidNumber { reason: String },
}

#[derive(Clone, Copy)]
enum ConversionRule {
    /// Multiply by `to_base_factor` to reach the category's SI/canonical base unit.
    Linear { to_base_factor: f64 },
    /// Affine temperature scale handled via exact formulas.
    Temperature(TempScale),
}

#[derive(Clone, Copy, PartialEq, Eq)]
enum TempScale {
    Celsius,
    Fahrenheit,
    Kelvin,
    Rankine,
}

struct UnitDef {
    id: &'static str,
    name: &'static str,
    symbol: &'static str,
    category: Category,
    rule: ConversionRule,
}

impl UnitDef {
    fn to_info(&self) -> UnitInfo {
        UnitInfo {
            id: self.id.to_string(),
            name: self.name.to_string(),
            symbol: self.symbol.to_string(),
            category: self.category,
        }
    }
}

const fn linear(
    id: &'static str,
    name: &'static str,
    symbol: &'static str,
    category: Category,
    to_base_factor: f64,
) -> UnitDef {
    UnitDef {
        id,
        name,
        symbol,
        category,
        rule: ConversionRule::Linear { to_base_factor },
    }
}

const fn temp(
    id: &'static str,
    name: &'static str,
    symbol: &'static str,
    scale: TempScale,
) -> UnitDef {
    UnitDef {
        id,
        name,
        symbol,
        category: Category::Temperature,
        rule: ConversionRule::Temperature(scale),
    }
}

static UNITS: &[UnitDef] = &[
    // 1. Length (base: meter)
    linear("nm", "Nanometer", "nm", Category::Length, 1e-9),
    linear("um", "Micrometer", "µm", Category::Length, 1e-6),
    linear("mm", "Millimeter", "mm", Category::Length, 0.001),
    linear("cm", "Centimeter", "cm", Category::Length, 0.01),
    linear("m", "Meter", "m", Category::Length, 1.0),
    linear("km", "Kilometer", "km", Category::Length, 1_000.0),
    linear("in", "Inch", "in", Category::Length, 0.0254),
    linear("ft", "Foot", "ft", Category::Length, 0.3048),
    linear("yd", "Yard", "yd", Category::Length, 0.9144),
    linear("mi", "Mile", "mi", Category::Length, 1_609.344),
    linear("nmi", "Nautical Mile", "nmi", Category::Length, 1_852.0),
    // 2. Mass (base: kilogram)
    linear("ug", "Microgram", "µg", Category::Mass, 1e-9),
    linear("mg", "Milligram", "mg", Category::Mass, 1e-6),
    linear("g", "Gram", "g", Category::Mass, 0.001),
    linear("kg", "Kilogram", "kg", Category::Mass, 1.0),
    linear("t", "Metric Ton", "t", Category::Mass, 1_000.0),
    linear("oz", "Ounce", "oz", Category::Mass, 0.028_349_523_125),
    linear("lb", "Pound", "lb", Category::Mass, 0.453_592_37),
    linear("st", "Stone", "st", Category::Mass, 6.350_293_18),
    linear("us_ton", "US Short Ton", "ton (US)", Category::Mass, 907.184_74),
    // 3. Temperature (affine)
    temp("c", "Celsius", "°C", TempScale::Celsius),
    temp("f", "Fahrenheit", "°F", TempScale::Fahrenheit),
    temp("k", "Kelvin", "K", TempScale::Kelvin),
    temp("r", "Rankine", "°R", TempScale::Rankine),
    // 4. Volume (base: liter)
    linear("ml", "Milliliter", "mL", Category::Volume, 0.001),
    linear("cl", "Centiliter", "cL", Category::Volume, 0.01),
    linear("cm3", "Cubic Centimeter", "cm³", Category::Volume, 0.001),
    linear("l", "Liter", "L", Category::Volume, 1.0),
    linear("m3", "Cubic Meter", "m³", Category::Volume, 1_000.0),
    linear("tsp_us", "US Teaspoon", "tsp", Category::Volume, 0.004_928_921_593_75),
    linear("tbsp_us", "US Tablespoon", "tbsp", Category::Volume, 0.014_786_764_781_25),
    linear("fl_oz_us", "US Fluid Ounce", "fl oz", Category::Volume, 0.029_573_529_562_5),
    linear("cup_us", "US Cup", "cup", Category::Volume, 0.236_588_236_5),
    linear("pt_us", "US Pint", "pt", Category::Volume, 0.473_176_473),
    linear("qt_us", "US Quart", "qt", Category::Volume, 0.946_352_946),
    linear("gal_us", "US Gallon", "gal (US)", Category::Volume, 3.785_411_784),
    linear("gal_imp", "Imperial Gallon", "gal (UK)", Category::Volume, 4.546_09),
    // 5. Area (base: square meter)
    linear("mm2", "Square Millimeter", "mm²", Category::Area, 1e-6),
    linear("cm2", "Square Centimeter", "cm²", Category::Area, 1e-4),
    linear("m2", "Square Meter", "m²", Category::Area, 1.0),
    linear("ha", "Hectare", "ha", Category::Area, 10_000.0),
    linear("km2", "Square Kilometer", "km²", Category::Area, 1_000_000.0),
    linear("in2", "Square Inch", "in²", Category::Area, 0.000_645_16),
    linear("ft2", "Square Foot", "ft²", Category::Area, 0.092_903_04),
    linear("yd2", "Square Yard", "yd²", Category::Area, 0.836_127_36),
    linear("ac", "Acre", "ac", Category::Area, 4_046.856_422_4),
    linear("mi2", "Square Mile", "mi²", Category::Area, 2_589_988.110_336),
    // 6. Speed (base: meter per second)
    linear("mps", "Meter per second", "m/s", Category::Speed, 1.0),
    linear("kmh", "Kilometer per hour", "km/h", Category::Speed, 1.0 / 3.6),
    linear("mph", "Mile per hour", "mph", Category::Speed, 0.447_04),
    linear("fps", "Foot per second", "ft/s", Category::Speed, 0.3048),
    linear("kn", "Knot", "kn", Category::Speed, 1_852.0 / 3_600.0),
    linear("mach", "Mach (sea level)", "Mach", Category::Speed, 340.29),
    // 7. Time (base: second)
    linear("ns", "Nanosecond", "ns", Category::Time, 1e-9),
    linear("us", "Microsecond", "µs", Category::Time, 1e-6),
    linear("ms", "Millisecond", "ms", Category::Time, 0.001),
    linear("s", "Second", "s", Category::Time, 1.0),
    linear("min", "Minute", "min", Category::Time, 60.0),
    linear("h", "Hour", "h", Category::Time, 3_600.0),
    linear("d", "Day", "d", Category::Time, 86_400.0),
    linear("wk", "Week", "wk", Category::Time, 604_800.0),
    linear("mo", "Month (avg)", "mo", Category::Time, 2_629_746.0),
    linear("yr", "Year (avg)", "yr", Category::Time, 31_556_952.0),
    // 8. Digital Storage (base: bit)
    linear("bit", "Bit", "b", Category::DigitalStorage, 1.0),
    linear("B", "Byte", "B", Category::DigitalStorage, 8.0),
    linear("KB", "Kilobyte (SI)", "KB", Category::DigitalStorage, 8_000.0),
    linear("MB", "Megabyte (SI)", "MB", Category::DigitalStorage, 8_000_000.0),
    linear("GB", "Gigabyte (SI)", "GB", Category::DigitalStorage, 8e9),
    linear("TB", "Terabyte (SI)", "TB", Category::DigitalStorage, 8e12),
    linear("PB", "Petabyte (SI)", "PB", Category::DigitalStorage, 8e15),
    linear("KiB", "Kibibyte (IEC)", "KiB", Category::DigitalStorage, 8.0 * 1_024.0),
    linear("MiB", "Mebibyte (IEC)", "MiB", Category::DigitalStorage, 8.0 * 1_048_576.0),
    linear("GiB", "Gibibyte (IEC)", "GiB", Category::DigitalStorage, 8.0 * 1_073_741_824.0),
    linear(
        "TiB",
        "Tebibyte (IEC)",
        "TiB",
        Category::DigitalStorage,
        8.0 * 1_099_511_627_776.0,
    ),
    // 9. Data Transfer (base: bit per second)
    linear("bps", "Bit per second", "bps", Category::DataTransfer, 1.0),
    linear("kbps", "Kilobit per second", "kbps", Category::DataTransfer, 1_000.0),
    linear("mbps", "Megabit per second", "Mbps", Category::DataTransfer, 1_000_000.0),
    linear("gbps", "Gigabit per second", "Gbps", Category::DataTransfer, 1e9),
    linear("Bps", "Byte per second", "B/s", Category::DataTransfer, 8.0),
    linear("KBps", "Kilobyte per second", "KB/s", Category::DataTransfer, 8_000.0),
    linear("MBps", "Megabyte per second", "MB/s", Category::DataTransfer, 8_000_000.0),
    linear("GBps", "Gigabyte per second", "GB/s", Category::DataTransfer, 8e9),
    linear(
        "MiBps",
        "Mebibyte per second",
        "MiB/s",
        Category::DataTransfer,
        8.0 * 1_048_576.0,
    ),
    // 10. Energy (base: joule)
    linear("J", "Joule", "J", Category::Energy, 1.0),
    linear("kJ", "Kilojoule", "kJ", Category::Energy, 1_000.0),
    linear("MJ", "Megajoule", "MJ", Category::Energy, 1_000_000.0),
    linear("cal", "Calorie (cal)", "cal", Category::Energy, 4.184),
    linear("kcal", "Kilocalorie (kcal)", "kcal", Category::Energy, 4_184.0),
    linear("Wh", "Watt-hour", "Wh", Category::Energy, 3_600.0),
    linear("kWh", "Kilowatt-hour", "kWh", Category::Energy, 3_600_000.0),
    linear("eV", "Electronvolt", "eV", Category::Energy, 1.602_176_634e-19),
    linear("btu", "British Thermal Unit", "BTU", Category::Energy, 1_055.055_852_62),
    linear("ft_lbf", "Foot-pound", "ft·lbf", Category::Energy, 1.355_817_948_331_400_4),
    // 11. Pressure (base: pascal)
    linear("Pa", "Pascal", "Pa", Category::Pressure, 1.0),
    linear("hPa", "Hectopascal", "hPa", Category::Pressure, 100.0),
    linear("kPa", "Kilopascal", "kPa", Category::Pressure, 1_000.0),
    linear("MPa", "Megapascal", "MPa", Category::Pressure, 1_000_000.0),
    linear("bar", "Bar", "bar", Category::Pressure, 100_000.0),
    linear("mbar", "Millibar", "mbar", Category::Pressure, 100.0),
    linear("atm", "Standard Atmosphere", "atm", Category::Pressure, 101_325.0),
    linear("psi", "Pound per sq. inch", "psi", Category::Pressure, 6_894.757_293_168),
    linear("torr", "Torr", "Torr", Category::Pressure, 101_325.0 / 760.0),
    linear("mmHg", "Millimeter of mercury", "mmHg", Category::Pressure, 133.322_387_415),
    // 12. Power (base: watt)
    linear("mW", "Milliwatt", "mW", Category::Power, 0.001),
    linear("W", "Watt", "W", Category::Power, 1.0),
    linear("kW", "Kilowatt", "kW", Category::Power, 1_000.0),
    linear("MW", "Megawatt", "MW", Category::Power, 1_000_000.0),
    linear("GW", "Gigawatt", "GW", Category::Power, 1e9),
    linear("hp", "Horsepower (mech)", "hp", Category::Power, 745.699_871_582_270_2),
    linear("hp_m", "Horsepower (metric)", "PS", Category::Power, 735.498_75),
    linear("btu_h", "BTU per hour", "BTU/h", Category::Power, 0.293_071_070_172_222_2),
];

impl Category {
    pub fn display_name(&self) -> &'static str {
        match self {
            Category::Length => "Length",
            Category::Mass => "Mass & Weight",
            Category::Temperature => "Temperature",
            Category::Volume => "Volume",
            Category::Area => "Area",
            Category::Speed => "Speed",
            Category::Time => "Time",
            Category::DigitalStorage => "Digital Storage",
            Category::DataTransfer => "Data Transfer",
            Category::Energy => "Energy",
            Category::Pressure => "Pressure",
            Category::Power => "Power",
        }
    }
}

/// Returns default formatting options (`Auto`, 6 decimals, grouping enabled).
#[uniffi::export]
pub fn default_format_options() -> FormatOptions {
    FormatOptions::default()
}

/// Validates and enriches a `"from_id:to_id"` pair (or separate IDs) into a `FavoritePairInfo`.
#[uniffi::export]
pub fn resolve_favorite_pair(from_unit_id: String, to_unit_id: String) -> Option<FavoritePairInfo> {
    let from = lookup_unit(&from_unit_id)?;
    let to = lookup_unit(&to_unit_id)?;
    if from.category != to.category {
        return None;
    }
    Some(FavoritePairInfo {
        key: format!("{}:{}", from.id, to.id),
        category: from.category,
        category_name: from.category.display_name().to_string(),
        from_unit: from.to_info(),
        to_unit: to.to_info(),
        label: format!("{} ⇄ {}", from.symbol, to.symbol),
    })
}

/// Resolves a list of `"from_id:to_id"` keys into valid `FavoritePairInfo` items, skipping invalid ones.
#[uniffi::export]
pub fn resolve_favorite_keys(keys: Vec<String>) -> Vec<FavoritePairInfo> {
    keys.into_iter()
        .filter_map(|key| {
            let (from_id, to_id) = key.split_once(':')?;
            resolve_favorite_pair(from_id.to_string(), to_id.to_string())
        })
        .collect()
}

/// Returns all 12 supported categories with default "from" and "to" unit IDs.
#[uniffi::export]
pub fn get_categories() -> Vec<CategoryInfo> {
    vec![
        CategoryInfo {
            category: Category::Length,
            name: "Length".into(),
            subtitle: "Meters, kilometers, miles, feet, inches".into(),
            default_from_unit_id: "km".into(),
            default_to_unit_id: "mi".into(),
        },
        CategoryInfo {
            category: Category::Mass,
            name: "Mass & Weight".into(),
            subtitle: "Kilograms, grams, pounds, ounces, tons".into(),
            default_from_unit_id: "kg".into(),
            default_to_unit_id: "lb".into(),
        },
        CategoryInfo {
            category: Category::Temperature,
            name: "Temperature".into(),
            subtitle: "Celsius, Fahrenheit, Kelvin, Rankine".into(),
            default_from_unit_id: "c".into(),
            default_to_unit_id: "f".into(),
        },
        CategoryInfo {
            category: Category::Volume,
            name: "Volume".into(),
            subtitle: "Liters, milliliters, gallons, cups, fl oz".into(),
            default_from_unit_id: "l".into(),
            default_to_unit_id: "gal_us".into(),
        },
        CategoryInfo {
            category: Category::Area,
            name: "Area".into(),
            subtitle: "Square meters, hectares, acres, sq ft".into(),
            default_from_unit_id: "m2".into(),
            default_to_unit_id: "ft2".into(),
        },
        CategoryInfo {
            category: Category::Speed,
            name: "Speed".into(),
            subtitle: "km/h, mph, m/s, knots, Mach".into(),
            default_from_unit_id: "kmh".into(),
            default_to_unit_id: "mph".into(),
        },
        CategoryInfo {
            category: Category::Time,
            name: "Time".into(),
            subtitle: "Seconds, minutes, hours, days, years".into(),
            default_from_unit_id: "h".into(),
            default_to_unit_id: "min".into(),
        },
        CategoryInfo {
            category: Category::DigitalStorage,
            name: "Digital Storage".into(),
            subtitle: "Bytes, bits, GB, GiB, TB, TiB".into(),
            default_from_unit_id: "GB".into(),
            default_to_unit_id: "GiB".into(),
        },
        CategoryInfo {
            category: Category::DataTransfer,
            name: "Data Transfer".into(),
            subtitle: "Mbps, Gbps, MB/s, MiB/s".into(),
            default_from_unit_id: "mbps".into(),
            default_to_unit_id: "MBps".into(),
        },
        CategoryInfo {
            category: Category::Energy,
            name: "Energy".into(),
            subtitle: "Joules, calories, kcal, kWh, BTU".into(),
            default_from_unit_id: "kcal".into(),
            default_to_unit_id: "kJ".into(),
        },
        CategoryInfo {
            category: Category::Pressure,
            name: "Pressure".into(),
            subtitle: "Bar, psi, atm, Pascal, mmHg".into(),
            default_from_unit_id: "bar".into(),
            default_to_unit_id: "psi".into(),
        },
        CategoryInfo {
            category: Category::Power,
            name: "Power".into(),
            subtitle: "Watts, kilowatts, horsepower, BTU/h".into(),
            default_from_unit_id: "kW".into(),
            default_to_unit_id: "hp".into(),
        },
    ]
}

/// Returns all units belonging to `category`.
#[uniffi::export]
pub fn get_units_for_category(category: Category) -> Vec<UnitInfo> {
    UNITS
        .iter()
        .filter(|u| u.category == category)
        .map(UnitDef::to_info)
        .collect()
}

/// Looks up a single unit by its unique ID.
#[uniffi::export]
pub fn find_unit(unit_id: String) -> Option<UnitInfo> {
    lookup_unit(&unit_id).map(UnitDef::to_info)
}

/// Case-insensitive search across unit names, symbols, IDs, and category names.
#[uniffi::export]
pub fn search_units(query: String) -> Vec<UnitInfo> {
    let q = query.trim().to_lowercase();
    if q.is_empty() {
        return UNITS.iter().map(UnitDef::to_info).collect();
    }
    UNITS
        .iter()
        .filter(|u| {
            u.id.to_lowercase().contains(&q)
                || u.name.to_lowercase().contains(&q)
                || u.symbol.to_lowercase().contains(&q)
                || u.category.display_name().to_lowercase().contains(&q)
        })
        .map(UnitDef::to_info)
        .collect()
}

fn lookup_unit(unit_id: &str) -> Option<&'static UnitDef> {
    UNITS.iter().find(|u| u.id == unit_id)
}

fn convert_temperature(value: f64, from: TempScale, to: TempScale) -> f64 {
    if from == to {
        return value;
    }
    match (from, to) {
        (TempScale::Celsius, TempScale::Fahrenheit) => (value * 9.0 / 5.0) + 32.0,
        (TempScale::Fahrenheit, TempScale::Celsius) => (value - 32.0) * 5.0 / 9.0,
        (TempScale::Celsius, TempScale::Kelvin) => value + 273.15,
        (TempScale::Kelvin, TempScale::Celsius) => value - 273.15,
        (TempScale::Fahrenheit, TempScale::Rankine) => value + 459.67,
        (TempScale::Rankine, TempScale::Fahrenheit) => value - 459.67,
        (TempScale::Kelvin, TempScale::Rankine) => value * 1.8,
        (TempScale::Rankine, TempScale::Kelvin) => value / 1.8,
        (TempScale::Celsius, TempScale::Rankine) => (value + 273.15) * 1.8,
        (TempScale::Rankine, TempScale::Celsius) => (value / 1.8) - 273.15,
        (TempScale::Fahrenheit, TempScale::Kelvin) => ((value - 32.0) * 5.0 / 9.0) + 273.15,
        (TempScale::Kelvin, TempScale::Fahrenheit) => ((value - 273.15) * 9.0 / 5.0) + 32.0,
        _ => value,
    }
}

fn temperature_formula_summary(from: TempScale, to: TempScale) -> String {
    match (from, to) {
        (s1, s2) if s1 == s2 => "Identical temperature scale".into(),
        (TempScale::Celsius, TempScale::Fahrenheit) => "°F = (°C × 9/5) + 32".into(),
        (TempScale::Fahrenheit, TempScale::Celsius) => "°C = (°F − 32) × 5/9".into(),
        (TempScale::Celsius, TempScale::Kelvin) => "K = °C + 273.15".into(),
        (TempScale::Kelvin, TempScale::Celsius) => "°C = K − 273.15".into(),
        (TempScale::Fahrenheit, TempScale::Rankine) => "°R = °F + 459.67".into(),
        (TempScale::Rankine, TempScale::Fahrenheit) => "°F = °R − 459.67".into(),
        (TempScale::Kelvin, TempScale::Rankine) => "°R = K × 1.8".into(),
        (TempScale::Rankine, TempScale::Kelvin) => "K = °R ÷ 1.8".into(),
        (TempScale::Celsius, TempScale::Rankine) => "°R = (°C + 273.15) × 1.8".into(),
        (TempScale::Rankine, TempScale::Celsius) => "°C = (°R ÷ 1.8) − 273.15".into(),
        (TempScale::Fahrenheit, TempScale::Kelvin) => "K = (°F − 32) × 5/9 + 273.15".into(),
        (TempScale::Kelvin, TempScale::Fahrenheit) => "°F = (K − 273.15) × 9/5 + 32".into(),
        _ => String::new(),
    }
}

fn normalize_zero(v: f64) -> f64 {
    if v.abs() < 1e-15 {
        0.0
    } else {
        let rounded = v.round();
        if rounded != 0.0 && ((v - rounded) / rounded).abs() < 1e-12 {
            rounded
        } else {
            v
        }
    }
}

fn normalize_negative_zero_str(s: String) -> String {
    if s.strip_prefix('-').is_some_and(|rest| {
        rest.chars()
            .all(|c| c == '0' || c == '.' || c == ',')
    }) {
        s.trim_start_matches('-').to_string()
    } else {
        s
    }
}

fn trim_trailing_zeros(s: &str) -> String {
    if let Some(dot_idx) = s.find('.') {
        let trimmed = s.trim_end_matches('0');
        if trimmed.len() == dot_idx + 1 {
            trimmed[..dot_idx].to_string()
        } else {
            trimmed.to_string()
        }
    } else {
        s.to_string()
    }
}

fn add_thousands_separators(int_part: &str) -> String {
    let (sign, digits) = if let Some(rest) = int_part.strip_prefix('-') {
        ("-", rest)
    } else {
        ("", int_part)
    };
    let mut out = String::with_capacity(int_part.len() + digits.len() / 3);
    out.push_str(sign);
    for (i, ch) in digits.chars().enumerate() {
        if i > 0 && (digits.len() - i) % 3 == 0 {
            out.push(',');
        }
        out.push(ch)
    }
    out
}

fn apply_grouping(plain: &str) -> String {
    if plain.contains('e') || plain.contains('E') {
        return plain.to_string();
    }
    if let Some((int_part, frac_part)) = plain.split_once('.') {
        format!("{}.{}", add_thousands_separators(int_part), frac_part)
    } else {
        add_thousands_separators(plain)
    }
}

/// Formats a floating-point value using explicit `FormatOptions`.
#[uniffi::export]
pub fn format_with_options(value: f64, options: FormatOptions) -> String {
    if !value.is_finite() {
        return value.to_string();
    }
    let v = normalize_zero(value);
    let decimals = usize::from(options.max_decimals.min(12));

    let plain = match options.notation {
        NotationMode::Auto => {
            if v == 0.0 {
                "0".to_string()
            } else {
                let abs_v = v.abs();
                if !(1e-6..1e12).contains(&abs_v) {
                    let sci_decimals = decimals.max(2);
                    let sci = format!("{v:.sci_decimals$e}");
                    if let Some((mantissa, exp)) = sci.split_once('e') {
                        format!("{}e{}", trim_trailing_zeros(mantissa), exp)
                    } else {
                        sci
                    }
                } else {
                    trim_trailing_zeros(&format!("{v:.decimals$}"))
                }
            }
        }
        NotationMode::Fixed => {
            format!("{v:.decimals$}")
        }
        NotationMode::Scientific => {
            if v == 0.0 {
                if decimals == 0 {
                    "0e0".to_string()
                } else {
                    format!("{:.decimals$}e0", 0.0)
                }
            } else {
                format!("{v:.decimals$e}")
            }
        }
    };

    let clean = normalize_negative_zero_str(plain);
    if options.use_grouping {
        apply_grouping(&clean)
    } else {
        clean
    }
}

/// Formats a floating-point number into a clean plain string without grouping (valid for input).
#[uniffi::export]
pub fn format_editable_value(value: f64) -> String {
    format_with_options(
        value,
        FormatOptions {
            notation: NotationMode::Auto,
            max_decimals: 8,
            use_grouping: false,
        },
    )
}

/// Formats a floating-point number for human display using default options.
#[uniffi::export]
pub fn format_display_value(value: f64) -> String {
    format_with_options(value, FormatOptions::default())
}

/// Converts `value` from `from_unit_id` to `to_unit_id` using default formatting options.
#[uniffi::export]
pub fn convert(
    value: f64,
    from_unit_id: String,
    to_unit_id: String,
) -> Result<ConversionResult, ConversionError> {
    convert_with_options(value, from_unit_id, to_unit_id, FormatOptions::default())
}

/// Converts `value` from `from_unit_id` to `to_unit_id` with custom `FormatOptions`.
#[uniffi::export]
pub fn convert_with_options(
    value: f64,
    from_unit_id: String,
    to_unit_id: String,
    options: FormatOptions,
) -> Result<ConversionResult, ConversionError> {
    if !value.is_finite() {
        return Err(ConversionError::InvalidNumber {
            reason: "Value must be a finite number".into(),
        });
    }

    let from_def = lookup_unit(&from_unit_id).ok_or_else(|| ConversionError::UnknownUnit {
        unit_id: from_unit_id.clone(),
    })?;
    let to_def = lookup_unit(&to_unit_id).ok_or_else(|| ConversionError::UnknownUnit {
        unit_id: to_unit_id.clone(),
    })?;

    if from_def.category != to_def.category {
        return Err(ConversionError::IncompatibleCategories {
            from_category: from_def.category.display_name().into(),
            to_category: to_def.category.display_name().into(),
        });
    }

    let (raw_output, formula_summary) = match (from_def.rule, to_def.rule) {
        (
            ConversionRule::Linear {
                to_base_factor: from_factor,
            },
            ConversionRule::Linear {
                to_base_factor: to_factor,
            },
        ) => {
            let ratio = from_factor / to_factor;
            let result = if from_def.id == to_def.id {
                value
            } else {
                value * ratio
            };
            let summary = format!(
                "1 {} = {} {}",
                from_def.symbol,
                format_with_options(ratio, options),
                to_def.symbol
            );
            (result, summary)
        }
        (ConversionRule::Temperature(from_scale), ConversionRule::Temperature(to_scale)) => {
            let result = convert_temperature(value, from_scale, to_scale);
            let summary = temperature_formula_summary(from_scale, to_scale);
            (result, summary)
        }
        _ => unreachable!("Units within the same category share the same conversion rule variant"),
    };

    let output_value = normalize_zero(raw_output);
    let ungrouped_options = FormatOptions {
        use_grouping: false,
        ..options
    };
    Ok(ConversionResult {
        input_value: value,
        output_value,
        formatted_output: format_with_options(output_value, options),
        editable_output: format_with_options(output_value, ungrouped_options),
        from_unit: from_def.to_info(),
        to_unit: to_def.to_info(),
        formula_summary,
    })
}

/// Parses a user-entered numeric string and converts it with default formatting options.
#[uniffi::export]
pub fn parse_and_convert(
    input: String,
    from_unit_id: String,
    to_unit_id: String,
) -> Result<ConversionResult, ConversionError> {
    parse_and_convert_with_options(input, from_unit_id, to_unit_id, FormatOptions::default())
}

/// Parses a user-entered numeric string (ignoring spaces and commas) and converts it using `options`.
#[uniffi::export]
pub fn parse_and_convert_with_options(
    input: String,
    from_unit_id: String,
    to_unit_id: String,
    options: FormatOptions,
) -> Result<ConversionResult, ConversionError> {
    let cleaned: String = input
        .trim()
        .chars()
        .filter(|c| !c.is_whitespace() && *c != ',' && *c != '_')
        .collect();

    if cleaned.is_empty() {
        return Err(ConversionError::InvalidNumber {
            reason: "Enter a number to convert".into(),
        });
    }

    let parsed = cleaned
        .parse::<f64>()
        .map_err(|_| ConversionError::InvalidNumber {
            reason: format!("'{input}' is not a valid number"),
        })?;

    convert_with_options(parsed, from_unit_id, to_unit_id, options)
}

/// Converts `value` from `from_unit_id` into every unit in the same category using default formatting.
#[uniffi::export]
pub fn convert_all_in_category(
    value: f64,
    from_unit_id: String,
) -> Result<Vec<ConversionResult>, ConversionError> {
    convert_all_in_category_with_options(value, from_unit_id, FormatOptions::default())
}

/// Converts `value` from `from_unit_id` into every unit in the same category using `options`.
#[uniffi::export]
pub fn convert_all_in_category_with_options(
    value: f64,
    from_unit_id: String,
    options: FormatOptions,
) -> Result<Vec<ConversionResult>, ConversionError> {
    let from_def = lookup_unit(&from_unit_id).ok_or_else(|| ConversionError::UnknownUnit {
        unit_id: from_unit_id.clone(),
    })?;

    UNITS
        .iter()
        .filter(|u| u.category == from_def.category)
        .map(|target| convert_with_options(value, from_unit_id.clone(), target.id.to_string(), options))
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    fn assert_approx(actual: f64, expected: f64, tol: f64) {
        let diff = (actual - expected).abs();
        assert!(
            diff <= tol,
            "expected {expected}, got {actual} (diff {diff} > {tol})"
        );
    }

    #[test]
    fn all_twelve_categories_have_valid_defaults_and_units() {
        let categories = get_categories();
        assert_eq!(categories.len(), 12);

        for cat in categories {
            let units = get_units_for_category(cat.category);
            assert!(
                units.len() >= 4,
                "category {:?} should have at least 4 units",
                cat.category
            );
            let res = convert(
                1.0,
                cat.default_from_unit_id.clone(),
                cat.default_to_unit_id.clone(),
            )
            .expect("default conversion should succeed");
            assert!(res.output_value.is_finite());
        }
    }

    #[test]
    fn length_and_mass_conversions_are_exact() {
        let r = convert(1.0, "mi".into(), "m".into()).unwrap();
        assert_approx(r.output_value, 1609.344, 1e-9);
        assert_eq!(r.formatted_output, "1,609.344");
        assert_eq!(r.editable_output, "1609.344");

        let inch_to_cm = convert(12.0, "in".into(), "cm".into()).unwrap();
        assert_approx(inch_to_cm.output_value, 30.48, 1e-9);

        let lb_to_kg = convert(10.0, "lb".into(), "kg".into()).unwrap();
        assert_approx(lb_to_kg.output_value, 4.5359237, 1e-9);
    }

    #[test]
    fn custom_precision_and_notation_modes() {
        let fixed_2 = FormatOptions {
            notation: NotationMode::Fixed,
            max_decimals: 2,
            use_grouping: true,
        };
        let r_fixed = convert_with_options(1.0, "km".into(), "mi".into(), fixed_2).unwrap();
        assert_eq!(r_fixed.formatted_output, "0.62");

        let fixed_trailing = convert_with_options(0.0, "c".into(), "f".into(), fixed_2).unwrap();
        assert_eq!(fixed_trailing.formatted_output, "32.00");

        let no_group = FormatOptions {
            notation: NotationMode::Fixed,
            max_decimals: 1,
            use_grouping: false,
        };
        let r_ungrouped = convert_with_options(1.0, "mi".into(), "m".into(), no_group).unwrap();
        assert_eq!(r_ungrouped.formatted_output, "1609.3");

        let sci_3 = FormatOptions {
            notation: NotationMode::Scientific,
            max_decimals: 3,
            use_grouping: true,
        };
        let r_sci = convert_with_options(1.0, "mi".into(), "m".into(), sci_3).unwrap();
        assert_eq!(r_sci.formatted_output, "1.609e3");
    }

    #[test]
    fn favorite_pairs_resolution() {
        let valid = resolve_favorite_pair("km".into(), "mi".into()).expect("valid pair");
        assert_eq!(valid.key, "km:mi");
        assert_eq!(valid.category, Category::Length);
        assert_eq!(valid.label, "km ⇄ mi");

        // Incompatible categories or unknown units return None
        assert!(resolve_favorite_pair("km".into(), "kg".into()).is_none());
        assert!(resolve_favorite_pair("nope".into(), "mi".into()).is_none());

        let batch = resolve_favorite_keys(vec![
            "c:f".into(),
            "invalid".into(),
            "GB:GiB".into(),
            "km:kg".into(),
        ]);
        assert_eq!(batch.len(), 2);
        assert_eq!(batch[0].label, "°C ⇄ °F");
        assert_eq!(batch[1].label, "GB ⇄ GiB");
    }

    #[test]
    fn temperature_affine_landmarks() {
        assert_approx(
            convert(0.0, "c".into(), "f".into()).unwrap().output_value,
            32.0,
            1e-12,
        );
        assert_approx(
            convert(100.0, "c".into(), "f".into()).unwrap().output_value,
            212.0,
            1e-12,
        );
        assert_approx(
            convert(-40.0, "c".into(), "f".into()).unwrap().output_value,
            -40.0,
            1e-12,
        );
        assert_approx(
            convert(0.0, "k".into(), "c".into()).unwrap().output_value,
            -273.15,
            1e-12,
        );
        assert_approx(
            convert(491.67, "r".into(), "f".into()).unwrap().output_value,
            32.0,
            1e-9,
        );
    }

    #[test]
    fn digital_storage_si_vs_iec() {
        let gib_to_mib = convert(1.0, "GiB".into(), "MiB".into()).unwrap();
        assert_eq!(gib_to_mib.output_value, 1024.0);
        assert_eq!(gib_to_mib.formatted_output, "1,024");

        let gb_to_mb = convert(1.0, "GB".into(), "MB".into()).unwrap();
        assert_eq!(gb_to_mb.output_value, 1000.0);

        let byte_to_bit = convert(1.0, "B".into(), "bit".into()).unwrap();
        assert_eq!(byte_to_bit.output_value, 8.0);
    }

    #[test]
    fn remaining_categories_spot_checks() {
        assert_approx(
            convert(1.0, "gal_us".into(), "l".into()).unwrap().output_value,
            3.785_411_784,
            1e-9,
        );
        assert_approx(
            convert(2.5, "ha".into(), "m2".into()).unwrap().output_value,
            25_000.0,
            1e-9,
        );
        assert_approx(
            convert(36.0, "kmh".into(), "mps".into()).unwrap().output_value,
            10.0,
            1e-9,
        );
        assert_approx(
            convert(1.0, "wk".into(), "h".into()).unwrap().output_value,
            168.0,
            1e-9,
        );
        assert_approx(
            convert(100.0, "mbps".into(), "MBps".into()).unwrap().output_value,
            12.5,
            1e-9,
        );
        assert_approx(
            convert(1.0, "kWh".into(), "kJ".into()).unwrap().output_value,
            3_600.0,
            1e-9,
        );
        assert_approx(
            convert(1.0, "atm".into(), "kPa".into()).unwrap().output_value,
            101.325,
            1e-9,
        );
        assert_approx(
            convert(1.0, "kW".into(), "hp".into()).unwrap().output_value,
            1.341_022_09,
            1e-6,
        );
    }

    #[test]
    fn round_trip_linear_and_temperature_units() {
        for cat in get_categories() {
            let units = get_units_for_category(cat.category);
            let first = &units[0].id;
            for u in &units {
                let forward = convert(42.5, first.clone(), u.id.clone()).unwrap();
                let back = convert(forward.output_value, u.id.clone(), first.clone()).unwrap();
                assert_approx(back.output_value, 42.5, 1e-6);
            }
        }
    }

    #[test]
    fn parse_and_error_handling() {
        let parsed = parse_and_convert("1,000.5".into(), "m".into(), "km".into()).unwrap();
        assert_approx(parsed.output_value, 1.0005, 1e-9);

        assert!(matches!(
            convert(1.0, "km".into(), "kg".into()),
            Err(ConversionError::IncompatibleCategories { .. })
        ));
        assert!(matches!(
            convert(1.0, "unknown".into(), "m".into()),
            Err(ConversionError::UnknownUnit { .. })
        ));
        assert!(matches!(
            convert(f64::NAN, "m".into(), "km".into()),
            Err(ConversionError::InvalidNumber { .. })
        ));
        assert!(matches!(
            parse_and_convert("abc".into(), "m".into(), "km".into()),
            Err(ConversionError::InvalidNumber { .. })
        ));
    }
}
