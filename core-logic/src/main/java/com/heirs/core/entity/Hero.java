package com.heirs.core.entity;

import com.heirs.core.dungeon.Point;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeirTrait;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.UpgradeType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Герой текущего забега. Характеристики складываются из класса, улучшений мета-прогресса
 * и бонусов уровней (ТЗ, раздел 6.5): конструктор из {@link Heir} даёт базовые значения класса,
 * {@link #fromMeta} добавляет купленные улучшения, {@link #gainXp(int)} — бонусы уровней забега.
 *
 * <p>Идентификатор героя всегда {@value #ID}; идентификаторы врагов начинаются с 1,
 * поэтому порядок ходов врагов по возрастанию id отделяет их от героя.
 */
public final class Hero {

    /** Фиксированный идентификатор героя в состоянии забега. */
    public static final int ID = 0;

    /** Барьер SHIELD поглощает не больше 10 урона (ТЗ, 6.3). */
    public static final int SHIELD_ABSORPTION = 10;

    /** Барьер SHIELD действует 5 ходов (ТЗ, 6.3). */
    public static final int SHIELD_TURNS = 5;

    private final String name;
    private final HeroClass heroClass;
    private final Ability ability;
    private final HeirTrait trait;

    private Point position;
    private int hp;
    private int maxHp;
    private int atk;
    private int def;
    private int level;
    private int xp;
    private int abilityCooldown;
    private int shieldAbsorb;
    private int shieldTurns;

    /** Создаёт героя с базовыми характеристиками класса (ТЗ, раздел 6.2). */
    public Hero(Heir heir, Point position) {
        this(
                heir.name(),
                heir.heroClass(),
                heir.ability(),
                position,
                heir.heroClass().baseHp(),
                heir.heroClass().baseHp(),
                heir.heroClass().baseAtk(),
                heir.heroClass().baseDef(),
                1,
                0,
                0,
                heir.trait());
    }

    /**
     * Создаёт героя с характеристиками класса и купленными улучшениями мета-прогресса
     * (ТЗ, раздел 6.5). Бонусы уровней забега начисляются позже через {@link #gainXp(int)}.
     */
    public static Hero fromMeta(Heir heir, Point position, MetaProgress meta) {
        Objects.requireNonNull(heir, "heir");
        Objects.requireNonNull(meta, "meta");
        int maxHp = heir.heroClass().baseHp()
                + meta.level(UpgradeType.HP) * UpgradeType.HP.effectPerLevel();
        int atk = heir.heroClass().baseAtk()
                + meta.level(UpgradeType.ATK) * UpgradeType.ATK.effectPerLevel();
        int def = heir.heroClass().baseDef()
                + meta.level(UpgradeType.DEF) * UpgradeType.DEF.effectPerLevel();
        return new Hero(
                heir.name(),
                heir.heroClass(),
                heir.ability(),
                position,
                maxHp,
                maxHp,
                atk,
                def,
                1,
                0,
                0,
                heir.trait());
    }

    /**
     * Создаёт героя с полным набором характеристик. Используется при восстановлении состояния
     * и при применении улучшений; значения проверяются на допустимость.
     */
    public Hero(
            String name,
            HeroClass heroClass,
            Ability ability,
            Point position,
            int maxHp,
            int hp,
            int atk,
            int def,
            int level,
            int xp,
            int abilityCooldown) {
        this(
                name,
                heroClass,
                ability,
                position,
                maxHp,
                hp,
                atk,
                def,
                level,
                xp,
                abilityCooldown,
                HeirTrait.NONE);
    }

    /** Полный конструктор с чертой наследника. */
    public Hero(
            String name,
            HeroClass heroClass,
            Ability ability,
            Point position,
            int maxHp,
            int hp,
            int atk,
            int def,
            int level,
            int xp,
            int abilityCooldown,
            HeirTrait trait) {
        this.name = Objects.requireNonNull(name, "name");
        this.heroClass = Objects.requireNonNull(heroClass, "heroClass");
        this.ability = Objects.requireNonNull(ability, "ability");
        this.trait = Objects.requireNonNull(trait, "trait");
        this.position = Objects.requireNonNull(position, "position");
        if (!heroClass.allowedAbilities().contains(ability)) {
            throw new IllegalArgumentException(ability + " is not allowed for " + heroClass);
        }
        if (maxHp < 1) {
            throw new IllegalArgumentException("maxHp must be >= 1: " + maxHp);
        }
        if (hp < 0 || hp > maxHp) {
            throw new IllegalArgumentException("hp must be in [0, maxHp]: " + hp + " / " + maxHp);
        }
        if (atk < 0 || def < 0) {
            throw new IllegalArgumentException("atk and def must be >= 0");
        }
        if (level < 1) {
            throw new IllegalArgumentException("level must be >= 1: " + level);
        }
        if (xp < 0) {
            throw new IllegalArgumentException("xp must be >= 0: " + xp);
        }
        if (abilityCooldown < 0 || abilityCooldown > ability.cooldown()) {
            throw new IllegalArgumentException(
                    "abilityCooldown must be in [0, " + ability.cooldown() + "]: " + abilityCooldown);
        }
        this.maxHp = maxHp;
        this.hp = hp;
        this.atk = atk;
        this.def = def;
        this.level = level;
        this.xp = xp;
        this.abilityCooldown = abilityCooldown;
    }

    public int id() {
        return ID;
    }

    public String name() {
        return name;
    }

    public HeroClass heroClass() {
        return heroClass;
    }

    public Ability ability() {
        return ability;
    }

    public HeirTrait trait() {
        return trait;
    }

    public Point position() {
        return position;
    }

    public void moveTo(Point position) {
        this.position = Objects.requireNonNull(position, "position");
    }

    public int hp() {
        return hp;
    }

    public int maxHp() {
        return maxHp;
    }

    public int atk() {
        return atk;
    }

    public int def() {
        return def;
    }

    public int level() {
        return level;
    }

    public int xp() {
        return xp;
    }

    public int abilityCooldown() {
        return abilityCooldown;
    }

    /** Остаток поглощения барьера SHIELD (0..10). */
    public int shieldAbsorb() {
        return shieldAbsorb;
    }

    /** Сколько ходов ещё действует барьер SHIELD (0..5). */
    public int shieldTurns() {
        return shieldTurns;
    }

    public boolean isAlive() {
        return hp > 0;
    }

    /** Наносит урон; HP не опускается ниже 0 (ТЗ, раздел 6.1). */
    public void damage(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("damage must be >= 0: " + amount);
        }
        hp = Math.max(0, hp - amount);
    }

    /** Восстанавливает HP; значение не поднимается выше максимума (ТЗ, раздел 6.1). */
    public void heal(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("heal must be >= 0: " + amount);
        }
        hp = Math.min(maxHp, hp + amount);
    }

    /** Запускает перезарядку способности: счётчик становится равным N (ТЗ, раздел 6.3). */
    public void startCooldown() {
        abilityCooldown = ability.cooldown();
    }

    /** Уменьшает перезарядку на 1 в конце хода игрока; ниже нуля не опускается. */
    public void tickCooldown() {
        if (abilityCooldown > 0) {
            abilityCooldown--;
        }
    }

    /** Активирует барьер SHIELD: 10 поглощения на 5 ходов (ТЗ, 6.3). */
    public void activateShield() {
        shieldAbsorb = SHIELD_ABSORPTION;
        shieldTurns = SHIELD_TURNS;
    }

    /**
     * Поглощает часть урона барьером. Возвращает поглощённую величину; остаток урона
     * применяет вызывающий. Когда запас исчерпан, барьер сразу заканчивается.
     */
    public int absorbWithShield(int damage) {
        if (damage < 0) {
            throw new IllegalArgumentException("damage must be >= 0: " + damage);
        }
        if (shieldTurns <= 0 || shieldAbsorb <= 0) {
            return 0;
        }
        int absorbed = Math.min(damage, shieldAbsorb);
        shieldAbsorb -= absorbed;
        if (shieldAbsorb == 0) {
            shieldTurns = 0;
        }
        return absorbed;
    }

    /** Уменьшает срок барьера на 1 в конце хода; при нуле поглощение сбрасывается. */
    public void tickShield() {
        if (shieldTurns > 0) {
            shieldTurns--;
            if (shieldTurns == 0) {
                shieldAbsorb = 0;
            }
        }
    }

    /** Сколько опыта нужно для перехода с уровня {@code level} на следующий (ТЗ, 6.6). */
    public static int xpToNext(int level) {
        if (level < 1) {
            throw new IllegalArgumentException("level must be >= 1: " + level);
        }
        return 10 * level;
    }

    /** Порог следующего уровня для текущего уровня героя. */
    public int xpToNext() {
        return xpToNext(level);
    }

    /**
     * Суммарный опыт, заработанный за забег: сумма порогов пройденных уровней плюс текущий
     * остаток. Уровень 1 и XP 0 дают 0; после 25 XP на втором уровне — 25.
     */
    public int totalXp() {
        return 5 * level * (level - 1) + xp;
    }

    /**
     * Начисляет опыт и повышает уровень столько раз, сколько позволяет сумма (ТЗ, 6.6).
     * Излишек переносится на следующий уровень. За новый уровень: {@code maxHP += 5},
     * {@code HP += 5} (не выше максимума), {@code ATK += 1}; на чётном уровне ещё {@code DEF += 1}.
     *
     * @return новые уровни в порядке повышения; пустой список, если уровня не хватило
     */
    public List<Integer> gainXp(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("xp amount must be >= 0: " + amount);
        }
        List<Integer> newLevels = new ArrayList<>();
        long total = (long) xp + amount;
        while (total >= xpToNext(level)) {
            total -= xpToNext(level);
            level++;
            maxHp += 5;
            hp = Math.min(maxHp, hp + 5);
            atk += 1;
            if (level % 2 == 0) {
                def += 1;
            }
            newLevels.add(level);
        }
        xp = (int) total;
        return List.copyOf(newLevels);
    }
}
