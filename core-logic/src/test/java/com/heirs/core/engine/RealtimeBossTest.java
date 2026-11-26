package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.Point;
import com.heirs.core.entity.BossType;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.Hero;
import com.heirs.core.meta.BalanceConfig;
import java.util.List;
import org.junit.jupiter.api.Test;

class RealtimeBossTest {

    private static final BalanceConfig FIXED = new BalanceConfig(1.0, 3, 0.0, 2, 0);

    private static RunState state(Hero hero, Enemy boss) {
        return TestStates.state(
                TestStates.level(1, hero.position(), TestStates.STAIRS),
                hero, List.of(boss), List.of());
    }

    @Test
    void boneWarden_firesFiveBoneProjectiles() {
        Hero hero = TestStates.hero(new Point(2, 2), 100, 100, 0, 0);
        Enemy boss = Enemy.boss(1, BossType.BONE_WARDEN, new Point(5, 2), 5);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, boss), FIXED);

        dungeon.update(0.05f, 0f, 0f);

        assertThat(dungeon.projectiles()).hasSize(5)
                .allMatch(projectile -> projectile.type() == ProjectileType.BONE
                        && projectile.ownerId() == boss.id());
    }

    @Test
    void plagueBrute_lungesAndSmashesHero() {
        Hero hero = TestStates.hero(new Point(2, 2), 100, 100, 0, 0);
        Enemy boss = Enemy.boss(1, BossType.PLAGUE_BRUTE, new Point(3, 2), 5);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, boss), FIXED);

        dungeon.update(0.05f, 0f, 0f);

        assertThat(hero.hp()).isLessThan(100);
        assertThat(dungeon.enemyX(boss)).isLessThan(3.5f);
    }

    @Test
    void abyssSorcerer_firesMagicFan() {
        Hero hero = TestStates.hero(new Point(2, 2), 100, 100, 0, 0);
        Enemy boss = Enemy.boss(1, BossType.ABYSS_SORCERER, new Point(5, 2), 5);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, boss), FIXED);

        dungeon.update(0.05f, 0f, 0f);

        assertThat(dungeon.projectiles()).hasSize(3)
                .allMatch(projectile -> projectile.type() == ProjectileType.MAGIC_BOLT);
    }

    @Test
    void bossAttackRangeAndCooldownAreExposed() {
        Hero hero = TestStates.hero(new Point(2, 2), 100, 100, 0, 0);
        Enemy boss = Enemy.boss(1, BossType.ABYSS_SORCERER, new Point(6, 2), 5);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, boss), FIXED);

        assertThat(dungeon.enemyAttackRange(boss))
                .isEqualTo(BossType.ABYSS_SORCERER.attackRange());
    }

    @Test
    void bossRewardsMoreXpThanNormalEnemy() {
        Enemy boss = Enemy.boss(1, BossType.BONE_WARDEN, new Point(5, 2), 5);
        Enemy normal = Enemy.atDepth(2, com.heirs.core.entity.EnemyType.SKELETON,
                new Point(6, 2), 5);

        assertThat(boss.isBoss()).isTrue();
        assertThat(boss.xpReward()).isGreaterThan(normal.xpReward());
    }
}
