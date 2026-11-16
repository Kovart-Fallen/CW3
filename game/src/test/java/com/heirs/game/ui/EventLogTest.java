package com.heirs.game.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.Point;
import com.heirs.core.engine.GameEvent;
import com.heirs.core.item.ItemType;
import com.heirs.core.meta.Ability;
import java.util.List;
import org.junit.jupiter.api.Test;

class EventLogTest {

    @Test
    void keepsOnlyLastFiveMeaningfulEvents() {
        EventLog log = new EventLog();

        log.accept(List.of(
                new GameEvent.Moved(0, new Point(1, 1), new Point(2, 1)),
                new GameEvent.GoldPicked(new Point(2, 1), 5),
                new GameEvent.Attacked(0, 1),
                new GameEvent.Damaged(1, 3, 2),
                new GameEvent.Died(1),
                new GameEvent.LevelUp(0, 2),
                new GameEvent.Descended(1, 2)));

        assertThat(log.lines()).containsExactly(
                "Удар: Герой → Враг #1",
                "Враг #1: урон 3 (HP 2)",
                "Враг #1 погиб",
                "Новый уровень 2",
                "Спуск на этаж 2");
    }

    @Test
    void formatsAbilityHealShieldAndDeathEvents() {
        EventLog log = new EventLog();

        log.accept(List.of(
                new GameEvent.AbilityUsed(0, Ability.FIREBALL),
                new GameEvent.ShieldActivated(0, 10, 5),
                new GameEvent.ShieldAbsorbed(0, 4),
                new GameEvent.Healed(0, 6, 16),
                new GameEvent.Died(0),
                new GameEvent.PlayerDied()));

        assertThat(log.lines()).containsExactly(
                "Способность: Огненный шар",
                "Щит активен (10)",
                "Щит поглотил 4",
                "Лечение +6 (HP 16)",
                "Герой погиб");
    }

    @Test
    void formatsItemEvents() {
        EventLog log = new EventLog();

        log.accept(List.of(
                new GameEvent.ItemPicked(new Point(3, 3), ItemType.HEALING_POTION),
                new GameEvent.ItemUsed(0, ItemType.HEALING_POTION, 15, 29)));

        assertThat(log.lines()).containsExactly(
                "Подобрано: Зелье лечения",
                "Зелье лечения: +15 HP (HP 29)");
    }
}
