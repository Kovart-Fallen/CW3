package com.heirs.core.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Point;
import org.junit.jupiter.api.Test;

class EnemyTypeTest {

    @Test
    void baseStats_matchSpecification() {
        assertThat(EnemyType.RAT.threatCost()).isEqualTo(1);
        assertThat(EnemyType.RAT.baseHp()).isEqualTo(6);
        assertThat(EnemyType.RAT.baseAtk()).isEqualTo(3);
        assertThat(EnemyType.RAT.baseDef()).isZero();
        assertThat(EnemyType.RAT.aggroRange()).isEqualTo(8);
        assertThat(EnemyType.RAT.baseGold()).isEqualTo(3);
        assertThat(EnemyType.RAT.baseXp()).isEqualTo(4);
        assertThat(EnemyType.RAT.minDepth()).isEqualTo(1);

        assertThat(EnemyType.SKELETON.threatCost()).isEqualTo(2);
        assertThat(EnemyType.SKELETON.baseHp()).isEqualTo(12);
        assertThat(EnemyType.SKELETON.baseAtk()).isEqualTo(4);
        assertThat(EnemyType.SKELETON.baseDef()).isEqualTo(1);
        assertThat(EnemyType.SKELETON.aggroRange()).isEqualTo(6);
        assertThat(EnemyType.SKELETON.baseGold()).isEqualTo(6);
        assertThat(EnemyType.SKELETON.baseXp()).isEqualTo(8);
        assertThat(EnemyType.SKELETON.minDepth()).isEqualTo(2);

        assertThat(EnemyType.GOBLIN.threatCost()).isEqualTo(3);
        assertThat(EnemyType.GOBLIN.baseHp()).isEqualTo(9);
        assertThat(EnemyType.GOBLIN.baseAtk()).isEqualTo(5);
        assertThat(EnemyType.GOBLIN.baseDef()).isZero();
        assertThat(EnemyType.GOBLIN.aggroRange()).isEqualTo(7);
        assertThat(EnemyType.GOBLIN.baseGold()).isEqualTo(10);
        assertThat(EnemyType.GOBLIN.baseXp()).isEqualTo(12);
        assertThat(EnemyType.GOBLIN.minDepth()).isEqualTo(3);
    }

    @Test
    void hpAndAtk_scaleByFifteenPercentPerDepth_withFloor() {
        assertThat(EnemyType.RAT.hpAtDepth(1)).isEqualTo(6);
        assertThat(EnemyType.RAT.hpAtDepth(2)).isEqualTo(6);   // 6.9
        assertThat(EnemyType.RAT.hpAtDepth(3)).isEqualTo(7);   // 7.8
        assertThat(EnemyType.RAT.atkAtDepth(2)).isEqualTo(3);  // 3.45

        assertThat(EnemyType.SKELETON.hpAtDepth(2)).isEqualTo(13); // 13.8
        assertThat(EnemyType.SKELETON.atkAtDepth(2)).isEqualTo(4); // 4.6
        assertThat(EnemyType.GOBLIN.hpAtDepth(3)).isEqualTo(11);   // 11.7
        assertThat(EnemyType.GOBLIN.atkAtDepth(3)).isEqualTo(6);   // 6.5
    }

    @Test
    void defDoesNotScale() {
        Enemy skeleton = Enemy.atDepth(1, EnemyType.SKELETON, new Point(2, 2), 10);
        assertThat(skeleton.def()).isEqualTo(1);
    }

    @Test
    void goldReward_roundsToNearestInteger() {
        assertThat(EnemyType.RAT.goldAtDepth(1)).isEqualTo(3);
        assertThat(EnemyType.RAT.goldAtDepth(6)).isEqualTo(5);  // 4.5 -> 5
        assertThat(EnemyType.GOBLIN.goldAtDepth(2)).isEqualTo(11); // 11.0
        assertThat(EnemyType.GOBLIN.goldAtDepth(3)).isEqualTo(12); // 12.0
    }

    @Test
    void availability_dependsOnMinimumDepth() {
        assertThat(EnemyType.RAT.isAvailableAt(1)).isTrue();
        assertThat(EnemyType.SKELETON.isAvailableAt(1)).isFalse();
        assertThat(EnemyType.SKELETON.isAvailableAt(2)).isTrue();
        assertThat(EnemyType.GOBLIN.isAvailableAt(2)).isFalse();
        assertThat(EnemyType.GOBLIN.isAvailableAt(3)).isTrue();
    }

    @Test
    void threatBudget_isFourPlusTwoPerDepth() {
        assertThat(EnemyType.threatBudget(1)).isEqualTo(6);
        assertThat(EnemyType.threatBudget(5)).isEqualTo(14);
        assertThatThrownBy(() -> EnemyType.threatBudget(0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void scaling_rejectsDepthBelowOne() {
        assertThatThrownBy(() -> EnemyType.RAT.hpAtDepth(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> EnemyType.RAT.atkAtDepth(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> EnemyType.RAT.goldAtDepth(0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void enemyWithBaseStats_usesProvidedType() {
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(2, 2));
        assertThat(enemy.type()).isEqualTo(EnemyType.RAT);
        assertThat(enemy.maxHp()).isEqualTo(6);
        assertThat(enemy.atk()).isEqualTo(3);
        assertThat(enemy.def()).isZero();
    }
}
