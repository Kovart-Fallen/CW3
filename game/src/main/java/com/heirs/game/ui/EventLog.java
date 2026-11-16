package com.heirs.game.ui;

import com.heirs.core.engine.GameEvent;
import com.heirs.core.entity.Hero;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Журнал последних пяти значимых событий для HUD (FR-UI-03). */
public final class EventLog {

    private static final int LIMIT = 5;

    private final Deque<String> lines = new ArrayDeque<>(LIMIT);

    public void accept(List<GameEvent> events) {
        for (GameEvent event : events) {
            String line = describe(event);
            if (line != null) {
                lines.addLast(line);
                while (lines.size() > LIMIT) {
                    lines.removeFirst();
                }
            }
        }
    }

    public List<String> lines() {
        return List.copyOf(new ArrayList<>(lines));
    }

    private static String describe(GameEvent event) {
        if (event instanceof GameEvent.AbilityUsed used) {
            return "Способность: " + Labels.ability(used.ability());
        }
        if (event instanceof GameEvent.Attacked attacked) {
            return "Удар: " + name(attacked.attackerId()) + " → " + name(attacked.targetId());
        }
        if (event instanceof GameEvent.Damaged damaged) {
            return name(damaged.entityId()) + ": урон " + damaged.amount()
                    + " (HP " + damaged.remainingHp() + ")";
        }
        if (event instanceof GameEvent.Died died) {
            return died.entityId() == Hero.ID ? "Герой погиб" : "Враг #" + died.entityId() + " погиб";
        }
        if (event instanceof GameEvent.GoldPicked gold) {
            return "Золото +" + gold.amount();
        }
        if (event instanceof GameEvent.Descended descended) {
            return "Спуск на этаж " + descended.toDepth();
        }
        if (event instanceof GameEvent.LevelUp levelUp) {
            return "Новый уровень " + levelUp.newLevel();
        }
        if (event instanceof GameEvent.ShieldActivated shield) {
            return "Щит активен (" + shield.absorption() + ")";
        }
        if (event instanceof GameEvent.ShieldAbsorbed shield) {
            return "Щит поглотил " + shield.amount();
        }
        if (event instanceof GameEvent.Healed healed) {
            return "Лечение +" + healed.amount() + " (HP " + healed.remainingHp() + ")";
        }
        if (event instanceof GameEvent.ItemPicked picked) {
            return "Подобрано: " + Labels.item(picked.item());
        }
        if (event instanceof GameEvent.ItemUsed used) {
            return Labels.item(used.item()) + ": +" + used.healed()
                    + " HP (HP " + used.remainingHp() + ")";
        }
        return null;
    }

    private static String name(int entityId) {
        return entityId == Hero.ID ? "Герой" : "Враг #" + entityId;
    }
}
