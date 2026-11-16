package com.heirs.core.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Point;
import org.junit.jupiter.api.Test;

class EnemyTest {

    @Test
    void atDepth_scalesHpAndAtk_butKeepsDef() {
        Enemy enemy = Enemy.atDepth(7, EnemyType.SKELETON, new Point(3, 4), 2);

        assertThat(enemy.id()).isEqualTo(7);
        assertThat(enemy.type()).isEqualTo(EnemyType.SKELETON);
        assertThat(enemy.position()).isEqualTo(new Point(3, 4));
        assertThat(enemy.maxHp()).isEqualTo(13);
        assertThat(enemy.hp()).isEqualTo(13);
        assertThat(enemy.atk()).isEqualTo(4);
        assertThat(enemy.def()).isEqualTo(1);
        assertThat(enemy.isAlive()).isTrue();
    }

    @Test
    void atDepth_firstFloor_usesBaseStats() {
        Enemy enemy = Enemy.atDepth(1, EnemyType.GOBLIN, new Point(3, 4), 1);

        assertThat(enemy.maxHp()).isEqualTo(9);
        assertThat(enemy.atk()).isEqualTo(5);
    }

    @Test
    void damage_bringsHpToZero_andKills() {
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(1, 1));

        enemy.damage(5);
        assertThat(enemy.hp()).isEqualTo(1);
        assertThat(enemy.isAlive()).isTrue();

        enemy.damage(1);
        assertThat(enemy.hp()).isZero();
        assertThat(enemy.isAlive()).isFalse();
    }

    @Test
    void damage_aboveHp_isClamped() {
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(1, 1));

        enemy.damage(100);

        assertThat(enemy.hp()).isZero();
    }

    @Test
    void negativeDamage_isRejected() {
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(1, 1));

        assertThatThrownBy(() -> enemy.damage(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void moveTo_updatesPosition_andRejectsNull() {
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(1, 1));

        enemy.moveTo(new Point(2, 2));

        assertThat(enemy.position()).isEqualTo(new Point(2, 2));
        assertThatThrownBy(() -> enemy.moveTo(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void constructor_rejectsInvalidIdentityAndStats() {
        assertThatThrownBy(() -> new Enemy(0, EnemyType.RAT, new Point(1, 1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Enemy(-1, EnemyType.RAT, new Point(1, 1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Enemy(1, null, new Point(1, 1)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Enemy(1, EnemyType.RAT, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Enemy(1, EnemyType.RAT, new Point(1, 1), 0, 0, 1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Enemy(1, EnemyType.RAT, new Point(1, 1), 6, 7, 1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Enemy(1, EnemyType.RAT, new Point(1, 1), 6, -1, 1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Enemy(1, EnemyType.RAT, new Point(1, 1), 6, 6, -1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Enemy(1, EnemyType.RAT, new Point(1, 1), 6, 6, 1, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void explicitStats_allowWoundedAndZeroHpEnemiesForRestoreAndInvariantTests() {
        Enemy wounded = new Enemy(1, EnemyType.RAT, new Point(1, 1), 6, 2, 3, 0);
        Enemy dead = new Enemy(2, EnemyType.RAT, new Point(2, 1), 6, 0, 3, 0);

        assertThat(wounded.hp()).isEqualTo(2);
        assertThat(wounded.isAlive()).isTrue();
        assertThat(dead.isAlive()).isFalse();
    }
}
