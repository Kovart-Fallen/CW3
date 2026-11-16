package com.heirs.core.meta;

import com.heirs.core.rng.GameRandom;
import java.util.ArrayList;
import java.util.List;

/**
 * Генерация вариантов наследников (ТЗ, FR-HRS-03): различные пары (класс, способность) и имена.
 *
 * <p>Алгоритм: тасование Фишера–Йейтса списка всех пар и списка имён, затем берутся первые N.
 * Завершение гарантировано (никаких циклов с отбраковкой), результат детерминирован.
 */
public final class HeirGenerator {

    public static final List<String> NAMES = List.of(
            "Эрик", "Мирена", "Торн", "Лидия", "Бранн",
            "Сора", "Кай", "Верена", "Олаф", "Ивара");

    private record Combo(HeroClass heroClass, Ability ability) {
    }

    private static final List<HeirTrait> TRAITS = List.of(
            HeirTrait.NONE,
            HeirTrait.MYOPIA,
            HeirTrait.NIGHT_VISION,
            HeirTrait.GREED);

    /** Сколько всего существует различных пар (класс, способность). */
    public static int totalCombinations() {
        int n = 0;
        for (HeroClass c : HeroClass.values()) {
            n += c.allowedAbilities().size();
        }
        return n;
    }

    /**
     * @param count сколько вариантов предложить; не больше {@link #totalCombinations()} и не больше
     *              числа имён
     * @throws IllegalArgumentException если вариантов запрошено слишком много или меньше одного
     */
    public List<Heir> generate(GameRandom rnd, int count) {
        if (count < 1 || count > totalCombinations() || count > NAMES.size()) {
            throw new IllegalArgumentException("unsupported heir count: " + count);
        }
        List<Combo> combos = new ArrayList<>();
        for (HeroClass c : HeroClass.values()) {
            for (Ability a : c.allowedAbilities()) {
                combos.add(new Combo(c, a));
            }
        }
        List<String> names = new ArrayList<>(NAMES);
        List<HeirTrait> traits = new ArrayList<>(TRAITS);
        shuffle(combos, rnd);
        shuffle(names, rnd);
        shuffle(traits, rnd);

        List<Heir> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Combo combo = combos.get(i);
            result.add(new Heir(
                    names.get(i), combo.heroClass(), combo.ability(), traits.get(i % traits.size())));
        }
        return result;
    }

    private static <T> void shuffle(List<T> items, GameRandom rnd) {
        for (int i = items.size() - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            T tmp = items.get(i);
            items.set(i, items.get(j));
            items.set(j, tmp);
        }
    }
}
