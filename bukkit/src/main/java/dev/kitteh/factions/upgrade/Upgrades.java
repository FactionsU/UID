package dev.kitteh.factions.upgrade;

import dev.kitteh.factions.config.file.TranslationsConfig;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@ApiStatus.AvailableSince("4.0.0")
@NullMarked
public final class Upgrades {
    public static final class Variables {
        public static final UpgradeVariable CHANCE = UpgradeVariable.ofPercent("chance", BigDecimal.ZERO, BigDecimal.valueOf(100));

        @ApiStatus.AvailableSince("4.2.0")
        public static final UpgradeVariable COUNT = UpgradeVariable.ofInteger("count", BigDecimal.ONE, BigDecimal.valueOf(Integer.MAX_VALUE));

        public static final UpgradeVariable PERCENT = UpgradeVariable.ofPercent("percent", BigDecimal.valueOf(Integer.MIN_VALUE), BigDecimal.valueOf(Integer.MAX_VALUE));

        public static final UpgradeVariable GROWTH_BOOST = UpgradeVariable.ofInteger("boost", BigDecimal.ONE, BigDecimal.valueOf(100));

        public static final UpgradeVariable DURATION = UpgradeVariable.ofDuration("duration");

        public static final UpgradeVariable COOLDOWN = UpgradeVariable.ofDuration("cooldown");

        public static final UpgradeVariable POSITIVE_INCREASE = UpgradeVariable.ofInteger("increase", BigDecimal.ONE, BigDecimal.valueOf(Integer.MAX_VALUE));
    }

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade ARMOR_DURABILITY = new Upgrade.SimpleImpl("armor_durability", TranslationsConfig.Upgrades::armorDurability, Integer.MAX_VALUE, Set.of(Variables.PERCENT));

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade BEACON_EFFECT_CONTROL = new Upgrade.SimpleImpl("beacon_effect_control", TranslationsConfig.Upgrades::beaconEffectControl, 1, Set.of());

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade CROP_YIELD = new Upgrade.SimpleImpl("crop_yield", TranslationsConfig.Upgrades::cropYield, Integer.MAX_VALUE, Set.of(Variables.CHANCE, Variables.POSITIVE_INCREASE));

    public static final Upgrade DTR_CLAIM_LIMIT = new Upgrade.SimpleImpl("dtr_claim_limit", TranslationsConfig.Upgrades::dtrClaimLimit, Integer.MAX_VALUE, Set.of(Variables.POSITIVE_INCREASE));

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade DTR_LOSS_REDUCTION = new Upgrade.SimpleImpl("dtr_loss_reduction", TranslationsConfig.Upgrades::dtrLossReduction, Integer.MAX_VALUE, Set.of(Variables.PERCENT));

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade DTR_REGEN = new Upgrade.SimpleImpl("dtr_regen", TranslationsConfig.Upgrades::dtrRegen, Integer.MAX_VALUE, Set.of(Variables.PERCENT));

    public static final Upgrade FALL_DAMAGE_REDUCTION = new Upgrade.SimpleImpl("fall_damage_reduction", TranslationsConfig.Upgrades::fallDamage, Integer.MAX_VALUE, Set.of(Variables.PERCENT));

    public static final Upgrade FLIGHT = new Upgrade.ReactiveImpl("flight", TranslationsConfig.Upgrades::flight, 1, Set.of(), Upgrade.Reactor.UPDATE_COMMANDS);

    public static final Upgrade GROWTH = new Upgrade.SimpleImpl("growth", TranslationsConfig.Upgrades::growth, Integer.MAX_VALUE, Set.of(Variables.CHANCE, Variables.GROWTH_BOOST));

    public static final Upgrade MAX_MEMBERS = new Upgrade.SimpleImpl("max_members", TranslationsConfig.Upgrades::maxMembers, Integer.MAX_VALUE, Set.of(Variables.POSITIVE_INCREASE));

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade MOB_DROP = new Upgrade.SimpleImpl("mob_drop", TranslationsConfig.Upgrades::mobDrop, Integer.MAX_VALUE, Set.of(Variables.CHANCE, Variables.POSITIVE_INCREASE));

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade MOB_EXP = new Upgrade.SimpleImpl("mob_exp", TranslationsConfig.Upgrades::mobExp, Integer.MAX_VALUE, Set.of(Variables.PERCENT));

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade NO_HUNGER = new Upgrade.SimpleImpl("no_hunger", TranslationsConfig.Upgrades::noHunger, 1, Set.of());

    @ApiStatus.AvailableSince("4.7.3")
    public static final Upgrade POWER_BOOST = new Upgrade.SimpleImpl("power_boost", TranslationsConfig.Upgrades::powerBoost, Integer.MAX_VALUE, Set.of(Variables.POSITIVE_INCREASE));

    public static final Upgrade POWER_MAX = new Upgrade.SimpleImpl("power_max", TranslationsConfig.Upgrades::powerMax, Integer.MAX_VALUE, Set.of(Variables.POSITIVE_INCREASE));

    @ApiStatus.AvailableSince("4.7.3")
    public static final Upgrade POWER_MAX_BOOST = new Upgrade.SimpleImpl("power_max_boost", TranslationsConfig.Upgrades::powerMaxBoost, Integer.MAX_VALUE, Set.of(Variables.POSITIVE_INCREASE));

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade POWER_LOSS_REDUCTION = new Upgrade.SimpleImpl("power_loss_reduction", TranslationsConfig.Upgrades::powerLossReduction, Integer.MAX_VALUE, Set.of(Variables.PERCENT));

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade POWER_REGEN = new Upgrade.SimpleImpl("power_regen", TranslationsConfig.Upgrades::powerRegen, Integer.MAX_VALUE, Set.of(Variables.PERCENT));

    public static final Upgrade REDSTONE_PROTECT = new Upgrade.SimpleImpl("redstone_anti_flood", TranslationsConfig.Upgrades::redstoneAntiFlood, 1, Set.of());

    public static final Upgrade SHIELD = new Upgrade.ReactiveImpl("shield", TranslationsConfig.Upgrades::shield, Integer.MAX_VALUE, Set.of(Variables.DURATION, Variables.COOLDOWN), Upgrade.Reactor.UPDATE_COMMANDS);

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade SPAWNER_RATE = new Upgrade.SimpleImpl("spawner_rate", TranslationsConfig.Upgrades::spawnerRate, Integer.MAX_VALUE, Set.of(Variables.PERCENT));

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade TERRITORY_DAMAGE_BOOST = new Upgrade.SimpleImpl("territory_damage_boost", TranslationsConfig.Upgrades::territoryDamageBoost, Integer.MAX_VALUE, Set.of(Variables.PERCENT));

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade TERRITORY_DAMAGE_RESISTANCE = new Upgrade.SimpleImpl("territory_damage_resistance", TranslationsConfig.Upgrades::territoryDamageResistance, Integer.MAX_VALUE, Set.of(Variables.PERCENT));

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade TNT_BANK = new Upgrade.ReactiveImpl("tnt_bank", TranslationsConfig.Upgrades::tntBankCapacity, Integer.MAX_VALUE, Set.of(Variables.COUNT), Upgrade.Reactor.UPDATE_COMMANDS);

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade TNT_BANK_FILL = new Upgrade.SimpleImpl("tnt_bank_fill", TranslationsConfig.Upgrades::tntBankFill, Integer.MAX_VALUE, Set.of(Variables.POSITIVE_INCREASE));

    @ApiStatus.AvailableSince("4.6.0")
    public static final Upgrade VAULTS = new Upgrade.SimpleImpl("vaults", TranslationsConfig.Upgrades::vaults, Integer.MAX_VALUE, Set.of(Variables.POSITIVE_INCREASE));

    @ApiStatus.AvailableSince("4.2.0")
    public static final Upgrade WARPS = new Upgrade.ReactiveImpl("warps", TranslationsConfig.Upgrades::warps, Integer.MAX_VALUE, Set.of(Variables.COUNT), Upgrade.Reactor.UPDATE_COMMANDS);

    public static final Upgrade ZONES = new Upgrade.ReactiveImpl("zones", TranslationsConfig.Upgrades::zones, Integer.MAX_VALUE, Set.of(Variables.POSITIVE_INCREASE), Upgrade.Reactor.UPDATE_COMMANDS);

    static final List<Upgrade> UPGRADES = new ArrayList<>();
    static final List<UpgradeVariable> VARIABLES = new ArrayList<>();

    static {
        for (Field field : Upgrades.class.getFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == Upgrade.class) {
                try {
                    UPGRADES.add((Upgrade) field.get(null));
                } catch (IllegalAccessException e) {
                    throw new RuntimeException(e);
                }
            }
        }
        for (Field field : Upgrades.Variables.class.getFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == UpgradeVariable.class) {
                try {
                    Upgrades.VARIABLES.add((UpgradeVariable) field.get(null));
                } catch (IllegalAccessException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    public static final List<UpgradeSettings> defaults = List.of(
            new UpgradeSettings(
                    Upgrades.ARMOR_DURABILITY,
                    Map.of(Variables.PERCENT, LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(0.15),
                            BigDecimal.valueOf(0.30),
                            BigDecimal.valueOf(0.50)
                    )),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(250000),
                            BigDecimal.valueOf(500000),
                            BigDecimal.valueOf(1000000)
                    )
            ),
            new UpgradeSettings(
                    Upgrades.BEACON_EFFECT_CONTROL,
                    Map.of(),
                    1,
                    0,
                    LeveledValueProvider.LevelMap.of(BigDecimal.valueOf(100000))
            ),
            new UpgradeSettings(
                    Upgrades.CROP_YIELD,
                    Map.of(
                            Variables.CHANCE, LeveledValueProvider.LevelMap.of(
                                    BigDecimal.valueOf(0.05),
                                    BigDecimal.valueOf(0.10),
                                    BigDecimal.valueOf(0.15)
                            ),
                            Variables.POSITIVE_INCREASE, LeveledValueProvider.LevelMap.of(
                                    BigDecimal.TWO,
                                    BigDecimal.TWO,
                                    BigDecimal.TWO
                            )
                    ),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(250000),
                            BigDecimal.valueOf(500000),
                            BigDecimal.valueOf(1000000)
                    )
            ),
            new UpgradeSettings(
                    Upgrades.DTR_CLAIM_LIMIT,
                    Map.of(Variables.POSITIVE_INCREASE, LeveledValueProvider.Equation.of("level * 9")),
                    10,
                    0,
                    LeveledValueProvider.Equation.of("100000 * level ^ 2")
            ),
            new UpgradeSettings(
                    Upgrades.DTR_LOSS_REDUCTION,
                    Map.of(Variables.PERCENT, LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(0.15),
                            BigDecimal.valueOf(0.30),
                            BigDecimal.valueOf(0.50)
                    )),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(200000),
                            BigDecimal.valueOf(500000),
                            BigDecimal.valueOf(1000000)
                    )
            ),
            new UpgradeSettings(
                    Upgrades.DTR_REGEN,
                    Map.of(Variables.PERCENT, LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(0.25),
                            BigDecimal.valueOf(0.50),
                            BigDecimal.valueOf(1)
                    )),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(200000),
                            BigDecimal.valueOf(500000),
                            BigDecimal.valueOf(1000000)
                    )
            ),
            new UpgradeSettings(
                    Upgrades.FALL_DAMAGE_REDUCTION,
                    Map.of(Variables.PERCENT, LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(0.25),
                            BigDecimal.valueOf(0.5),
                            BigDecimal.valueOf(0.75),
                            BigDecimal.valueOf(1)
                    )),
                    4,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(10000),
                            BigDecimal.valueOf(50000),
                            BigDecimal.valueOf(100000),
                            BigDecimal.valueOf(1000000)
                    )
            ),
            new UpgradeSettings(
                    Upgrades.FLIGHT,
                    Map.of(),
                    1,
                    1,
                    LeveledValueProvider.LevelMap.of(BigDecimal.ZERO)
            ),
            new UpgradeSettings(
                    Upgrades.GROWTH,
                    Map.of(
                            Variables.CHANCE, LeveledValueProvider.LevelMap.of(BigDecimal.valueOf(0.1), BigDecimal.valueOf(0.25), BigDecimal.valueOf(0.25)),
                            Variables.GROWTH_BOOST, LeveledValueProvider.LevelMap.of(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.TWO)
                    ),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(BigDecimal.valueOf(2000000), BigDecimal.valueOf(5000000), BigDecimal.valueOf(10000000))
            ),
            new UpgradeSettings(
                    Upgrades.MAX_MEMBERS,
                    Map.of(
                            Variables.POSITIVE_INCREASE, LeveledValueProvider.Equation.of("level * 5")
                    ),
                    4,
                    0,
                    LeveledValueProvider.Equation.of("100000 * (level + 1)")
            ),
            new UpgradeSettings(
                    Upgrades.MOB_DROP,
                    Map.of(
                            Variables.CHANCE, LeveledValueProvider.LevelMap.of(
                                    BigDecimal.valueOf(0.05),
                                    BigDecimal.valueOf(0.10),
                                    BigDecimal.valueOf(0.15)
                            ),
                            Variables.POSITIVE_INCREASE, LeveledValueProvider.LevelMap.of(
                                    BigDecimal.TWO,
                                    BigDecimal.TWO,
                                    BigDecimal.TWO
                            )
                    ),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(250000),
                            BigDecimal.valueOf(500000),
                            BigDecimal.valueOf(1000000)
                    )
            ),
            new UpgradeSettings(
                    Upgrades.MOB_EXP,
                    Map.of(Variables.PERCENT, LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(0.25),
                            BigDecimal.valueOf(0.50),
                            BigDecimal.valueOf(1)
                    )),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(250000),
                            BigDecimal.valueOf(500000),
                            BigDecimal.valueOf(1000000)
                    )
            ),
            new UpgradeSettings(
                    Upgrades.NO_HUNGER,
                    Map.of(),
                    1,
                    0,
                    LeveledValueProvider.LevelMap.of(BigDecimal.valueOf(250000))
            ),
            new UpgradeSettings(
                    Upgrades.POWER_BOOST,
                    Map.of(
                            Variables.POSITIVE_INCREASE, LeveledValueProvider.Equation.of("level * 5")
                    ),
                    5,
                    0,
                    LeveledValueProvider.Equation.of("150000 * (level * level)")
            ),
            new UpgradeSettings(
                    Upgrades.POWER_MAX,
                    Map.of(
                            Variables.POSITIVE_INCREASE, LeveledValueProvider.Equation.of("level * 5")
                    ),
                    10,
                    0,
                    LeveledValueProvider.Equation.of("100000 * (level * level)")
            ),
            new UpgradeSettings(
                    Upgrades.POWER_MAX_BOOST,
                    Map.of(
                            Variables.POSITIVE_INCREASE, LeveledValueProvider.Equation.of("level * 1")
                    ),
                    5,
                    0,
                    LeveledValueProvider.Equation.of("100000 * (level * level)")
            ),
            new UpgradeSettings(
                    Upgrades.POWER_LOSS_REDUCTION,
                    Map.of(Variables.PERCENT, LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(0.15),
                            BigDecimal.valueOf(0.30),
                            BigDecimal.valueOf(0.50)
                    )),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(200000),
                            BigDecimal.valueOf(500000),
                            BigDecimal.valueOf(1000000)
                    )
            ),
            new UpgradeSettings(
                    Upgrades.POWER_REGEN,
                    Map.of(Variables.PERCENT, LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(0.25),
                            BigDecimal.valueOf(0.50),
                            BigDecimal.valueOf(1)
                    )),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(200000),
                            BigDecimal.valueOf(500000),
                            BigDecimal.valueOf(1000000)
                    )
            ),
            new UpgradeSettings(
                    Upgrades.REDSTONE_PROTECT,
                    Map.of(),
                    1,
                    0,
                    LeveledValueProvider.LevelMap.of(BigDecimal.valueOf(10000))
            ),
            new UpgradeSettings(
                    Upgrades.SHIELD,
                    Map.of(
                            Variables.DURATION, LeveledValueProvider.LevelMap.of(
                                    BigDecimal.valueOf(21600),
                                    BigDecimal.valueOf(36000),
                                    BigDecimal.valueOf(36000)
                            ),
                            Variables.COOLDOWN, LeveledValueProvider.LevelMap.of(
                                    BigDecimal.valueOf(172800),
                                    BigDecimal.valueOf(172800),
                                    BigDecimal.valueOf(86400)
                            )
                    ),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(BigDecimal.valueOf(50000), BigDecimal.valueOf(100000), BigDecimal.valueOf(1000000))
            ),
            new UpgradeSettings(
                    Upgrades.SPAWNER_RATE,
                    Map.of(Variables.PERCENT, LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(0.10),
                            BigDecimal.valueOf(0.20),
                            BigDecimal.valueOf(0.30)
                    )),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(250000),
                            BigDecimal.valueOf(500000),
                            BigDecimal.valueOf(1000000)
                    )
            ),
            new UpgradeSettings(
                    Upgrades.TERRITORY_DAMAGE_BOOST,
                    Map.of(Variables.PERCENT, LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(0.05),
                            BigDecimal.valueOf(0.10),
                            BigDecimal.valueOf(0.15)
                    )),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(250000),
                            BigDecimal.valueOf(500000),
                            BigDecimal.valueOf(1000000)
                    )
            ),
            new UpgradeSettings(
                    Upgrades.TERRITORY_DAMAGE_RESISTANCE,
                    Map.of(Variables.PERCENT, LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(0.05),
                            BigDecimal.valueOf(0.10),
                            BigDecimal.valueOf(0.15)
                    )),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(250000),
                            BigDecimal.valueOf(500000),
                            BigDecimal.valueOf(1000000)
                    )
            ),
            new UpgradeSettings(
                    Upgrades.TNT_BANK,
                    Map.of(Variables.COUNT, LeveledValueProvider.LevelMap.of(BigDecimal.valueOf(Integer.MAX_VALUE))),
                    1,
                    0,
                    LeveledValueProvider.LevelMap.of(BigDecimal.valueOf(10000))
            ),
            new UpgradeSettings(
                    Upgrades.TNT_BANK_FILL,
                    Map.of(Variables.POSITIVE_INCREASE, LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(5),
                            BigDecimal.valueOf(10),
                            BigDecimal.valueOf(20)
                    )),
                    3,
                    0,
                    LeveledValueProvider.LevelMap.of(
                            BigDecimal.valueOf(250000),
                            BigDecimal.valueOf(500000),
                            BigDecimal.valueOf(1000000)
                    ),
                    List.of(UpgradePrerequisite.of(Upgrades.TNT_BANK, 1))
            ),
            new UpgradeSettings(
                    Upgrades.VAULTS,
                    Map.of(Variables.POSITIVE_INCREASE, LeveledValueProvider.Equation.of("level")),
                    5,
                    0,
                    LeveledValueProvider.Equation.of("100000 * level")
            ),
            new UpgradeSettings( // If modifying this, also modify the hackily added one to MemoryUniverse
                    Upgrades.WARPS,
                    Map.of(
                            Variables.COUNT, LeveledValueProvider.LevelMap.of(BigDecimal.valueOf(5))
                    ),
                    1,
                    1,
                    LeveledValueProvider.LevelMap.of(BigDecimal.ZERO)
            ),
            new UpgradeSettings(
                    Upgrades.ZONES,
                    Map.of(
                            Variables.POSITIVE_INCREASE, LeveledValueProvider.LevelMap.of(BigDecimal.valueOf(Integer.MAX_VALUE))
                    ),
                    1,
                    0,
                    LeveledValueProvider.LevelMap.of(BigDecimal.valueOf(10000))
            )
    );
}
