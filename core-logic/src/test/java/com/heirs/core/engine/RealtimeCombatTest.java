package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.heirs.core.dungeon.Point;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.Hero;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.HeirTrait;
import com.heirs.core.meta.HeroClass;
import java.util.List;
import org.junit.jupiter.api.Test;

class RealtimeCombatTest {

    private static final BalanceConfig FIXED = new BalanceConfig(1.0, 3, 0.0, 2, 0);

    private static RunState state(Hero hero, List<Enemy> enemies) {
        return TestStates.state(
                TestStates.level(1, hero.position(), TestStates.STAIRS), hero, enemies, List.of());
    }

    private static Hero hero(HeroClass heroClass, int atk, Point position) {
        Ability ability = heroClass == HeroClass.MAGE ? Ability.FIREBALL : Ability.DASH;
        return new Hero(
                "Тест", heroClass, ability, position,
                100, 100, atk, 0, 1, 0, 0, HeirTrait.NONE);
    }

    @Test
    void warriorAttack_hitsDiagonalEnemy_bySpriteEdge() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(3, 3), 100, 100, 3, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of(enemy)), FIXED);

        assertThat(dungeon.attack(1f, 1f)).isTrue();

        assertThat(enemy.hp())
                .as("центр врага дальше HERO_ATTACK_RANGE, но край спрайта — в досягаемости")
                .isLessThan(100);
    }

    @Test
    void ratAttacksHero_bySpriteEdge_atDiagonalContact() {
        Hero hero = TestStates.hero(new Point(2, 2), 100, 100, 0, 0);
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(3, 3), 100, 100, 4, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of(rat)), FIXED);

        dungeon.update(0.02f, 0f, 0f);

        assertThat(hero.hp())
                .as("диагональ 1,41 клетки: центр вне радиуса, край хитбокса — в радиусе атаки")
                .isLessThan(100);
    }

    @Test
    void hitbox_coversSpriteBody_andEndsAtItsEdge() {
        assertThat(RealtimeDungeon.distanceToHitbox(0f, 0f, 0f, 0f)).isZero();
        assertThat(RealtimeDungeon.distanceToHitbox(0.49f, 0.49f, 0f, 0f)).isZero();
        assertThat(RealtimeDungeon.distanceToHitbox(0.5f, 0f, 0f, 0f)).isZero();
        assertThat(RealtimeDungeon.distanceToHitbox(0.62f, 0f, 0f, 0f))
                .isCloseTo(0.12f, within(1e-4f));
        assertThat(RealtimeDungeon.distanceToHitbox(0.6f, 0.6f, 0f, 0f))
                .isCloseTo(0.1414f, within(1e-3f));

        assertThat(RealtimeDungeon.hitsHitbox(0.61f, 0f, 0.12f, 0f, 0f)).isTrue();
        assertThat(RealtimeDungeon.hitsHitbox(0.63f, 0f, 0.12f, 0f, 0f)).isFalse();
    }

    @Test
    void splashReachesSpriteEdge_whenCenterIsOutsideRadius() {
        assertThat(RealtimeDungeon.distanceToHitbox(1.5f, 0f, 0f, 0f))
                .isCloseTo(1f, within(1e-4f));
        assertThat(RealtimeDungeon.hitsHitbox(0f, 0f, 1.2f, 1.5f, 0f)).isTrue();
        assertThat(RealtimeDungeon.hitsHitbox(0f, 0f, 0.9f, 1.5f, 0f)).isFalse();
    }

    @Test
    void arrowGrazingSpriteEdge_hitsEnemy_withoutCenterHit() {
        Hero hero = hero(HeroClass.ARCHER, 6, new Point(2, 2));
        Enemy skeleton = new Enemy(1, EnemyType.SKELETON, new Point(5, 2), 100, 100, 0, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of(skeleton)), FIXED);

        // Луч проходит по верхней кромке хитбокса (y≈3,0), на 0,49 клетки от центра.
        assertThat(dungeon.attack(3f, 0.5f)).isTrue();
        for (int i = 0; i < 30 && !dungeon.projectiles().isEmpty(); i++) {
            dungeon.update(0.05f, 0f, 0f);
        }

        assertThat(skeleton.hp())
                .as("прежняя проверка по радиусу 0,28 промахнулась бы")
                .isLessThan(100);
    }

    @Test
    void mageSplash_damagesEnemy_whenOnlySpriteEdgeIsInRadius() {
        Hero hero = hero(HeroClass.MAGE, 7, new Point(2, 2));
        Enemy grazed = new Enemy(1, EnemyType.SKELETON, new Point(5, 2), 100, 100, 0, 0);
        Enemy nearby = new Enemy(2, EnemyType.SKELETON, new Point(6, 3), 100, 100, 0, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of(grazed, nearby)), FIXED);

        assertThat(dungeon.attack(3f, 0.5f)).isTrue();
        for (int i = 0; i < 30 && !dungeon.projectiles().isEmpty(); i++) {
            dungeon.update(0.05f, 0f, 0f);
        }

        assertThat(grazed.hp()).isLessThan(100);
        assertThat(nearby.hp())
                .as("центр дальше MAGE_AOE_RADIUS, но край спрайта попадает во взрыв")
                .isLessThan(100);
    }

    @Test
    void warriorAttack_hitsOnlyEnemiesInAimCone() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        Enemy inFront = new Enemy(1, EnemyType.RAT, new Point(3, 2), 100, 100, 3, 0);
        Enemy behind = new Enemy(2, EnemyType.RAT, new Point(1, 2), 100, 100, 3, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of(inFront, behind)), FIXED);

        assertThat(dungeon.attack(1f, 0f)).isTrue();

        assertThat(inFront.hp()).isLessThan(100);
        assertThat(behind.hp()).isEqualTo(100);
        assertThat(dungeon.heroAttackTimer()).isGreaterThan(0f);
        assertThat(dungeon.attackCooldown()).isGreaterThan(0f);
        assertThat(dungeon.drainEvents()).anyMatch(event ->
                event instanceof GameEvent.Attacked attacked && attacked.targetId() == 1);
        assertThat(dungeon.attack(1f, 0f)).as("повторная атака на кулдауне").isFalse();
    }

    @Test
    void warriorAttack_respectsCooldownAndFacing() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of()), FIXED);

        assertThat(dungeon.attack(-1f, 0f)).isTrue();
        assertThat(dungeon.heroFacingLeft()).isTrue();

        for (int i = 0; i < 6; i++) {
            dungeon.update(0.1f, 0f, 0f);
        }
        assertThat(dungeon.attack(1f, 0f)).isTrue();
        assertThat(dungeon.heroFacingLeft()).isFalse();
    }

    @Test
    void archerAttack_firesArrowAndDamagesEnemy() {
        Hero hero = hero(HeroClass.ARCHER, 6, new Point(2, 2));
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(7, 2), 100, 100, 3, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of(enemy)), FIXED);

        assertThat(dungeon.attack(1f, 0f)).isTrue();
        assertThat(dungeon.projectiles()).hasSize(1);
        assertThat(dungeon.projectiles().get(0).type()).isEqualTo(ProjectileType.ARROW);
        assertThat(dungeon.projectiles().get(0).ownerId()).isEqualTo(Hero.ID);

        for (int i = 0; i < 30 && !dungeon.projectiles().isEmpty(); i++) {
            dungeon.update(0.05f, 0f, 0f);
        }

        assertThat(enemy.hp()).isLessThan(100);
        assertThat(enemy.isAlive()).isTrue();
    }

    @Test
    void mageAttack_explodesAndDamagesNearbyEnemies() {
        Hero hero = hero(HeroClass.MAGE, 7, new Point(2, 2));
        Enemy first = new Enemy(1, EnemyType.RAT, new Point(5, 2), 100, 100, 3, 0);
        Enemy second = new Enemy(2, EnemyType.RAT, new Point(4, 2), 100, 100, 3, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of(first, second)), FIXED);

        assertThat(dungeon.attack(1f, 0f)).isTrue();
        assertThat(dungeon.projectiles().get(0).type()).isEqualTo(ProjectileType.MAGIC_BOLT);

        for (int i = 0; i < 30 && !dungeon.projectiles().isEmpty(); i++) {
            dungeon.update(0.05f, 0f, 0f);
        }

        assertThat(first.hp()).isLessThan(100);
        assertThat(second.hp()).isLessThan(100);
    }

    @Test
    void skeletonAttack_firesBoneProjectileFromRange() {
        Hero hero = TestStates.hero(new Point(2, 2), 100, 100, 0, 0);
        Enemy skeleton = new Enemy(1, EnemyType.SKELETON, new Point(6, 2), 100, 100, 4, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of(skeleton)), FIXED);

        dungeon.update(0.1f, 0f, 0f);

        assertThat(dungeon.projectiles()).anyMatch(projectile ->
                projectile.type() == ProjectileType.BONE
                        && projectile.ownerId() == skeleton.id());
        assertThat(dungeon.enemyAttackTimer(skeleton)).isGreaterThan(0f);

        for (int i = 0; i < 25; i++) {
            dungeon.update(0.05f, 0f, 0f);
        }

        assertThat(hero.hp()).isLessThan(100);
    }

    @Test
    void skeletonDoesNotShootThroughWall() {
        Hero hero = TestStates.hero(new Point(2, 2), 100, 100, 0, 0);
        Enemy skeleton = new Enemy(1, EnemyType.SKELETON, new Point(4, 2), 100, 100, 4, 0);
        RunState state = state(hero, List.of(skeleton));
        state.grid().set(3, 2, com.heirs.core.dungeon.Tile.WALL);
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        dungeon.update(0.1f, 0f, 0f);

        assertThat(dungeon.projectiles()).isEmpty();
    }

    @Test
    void enemyAttackRange_isExposedForDebugOverlay() {
        Hero hero = TestStates.hero(new Point(2, 2), 100, 100, 0, 0);
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(3, 2), 100, 100, 3, 0);
        Enemy skeleton = new Enemy(2, EnemyType.SKELETON, new Point(4, 2), 100, 100, 4, 0);
        Enemy goblin = new Enemy(3, EnemyType.GOBLIN, new Point(5, 2), 100, 100, 4, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(
                state(hero, List.of(rat, skeleton, goblin)), FIXED);

        assertThat(dungeon.enemyAttackRange(rat))
                .isEqualTo(RealtimeDungeon.ENEMY_ATTACK_RANGE);
        assertThat(dungeon.enemyAttackRange(skeleton))
                .isEqualTo(RealtimeDungeon.SKELETON_ATTACK_RANGE);
        assertThat(dungeon.enemyAttackRange(goblin))
                .isEqualTo(RealtimeDungeon.GOBLIN_ATTACK_RANGE);
    }

    @Test
    void projectileExposesStateAndMovesDiagonally() {
        Hero hero = hero(HeroClass.ARCHER, 6, new Point(2, 2));
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of()), FIXED);

        assertThat(dungeon.attack(3f, 4f)).isTrue();
        Projectile projectile = dungeon.projectiles().get(0);

        assertThat(projectile.id()).isEqualTo(1);
        assertThat(projectile.damage()).isEqualTo(6);
        assertThat(projectile.radius()).isEqualTo(RealtimeDungeon.PROJECTILE_RADIUS);
        assertThat(projectile.aoeRadius()).isZero();
        assertThat(projectile.vx()).isCloseTo(5.4f, within(0.001f));
        assertThat(projectile.vy()).isCloseTo(7.2f, within(0.001f));
        assertThat(projectile.life()).isGreaterThan(0f);

        float x = projectile.x();
        float y = projectile.y();
        float life = projectile.life();
        dungeon.update(0.05f, 0f, 0f);

        assertThat(projectile.x()).isGreaterThan(x);
        assertThat(projectile.y()).isGreaterThan(y);
        assertThat(projectile.life()).isLessThan(life);
    }

    @Test
    void skeletonRespectsAttackCooldown() {
        Hero hero = TestStates.hero(new Point(2, 2), 100, 100, 0, 0);
        Enemy skeleton = new Enemy(1, EnemyType.SKELETON, new Point(6, 2), 100, 100, 4, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of(skeleton)), FIXED);

        dungeon.update(0.1f, 0f, 0f);
        assertThat(dungeon.projectiles()).hasSize(1);

        dungeon.update(0.1f, 0f, 0f);

        assertThat(dungeon.projectiles()).as("второй выстрел только после кулдауна").hasSize(1);
    }

    @Test
    void skeletonProjectileCanKillHero_andFinishesRun() {
        Hero hero = TestStates.hero(new Point(2, 2), 30, 1, 0, 0);
        Enemy skeleton = new Enemy(1, EnemyType.SKELETON, new Point(6, 2), 100, 100, 4, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of(skeleton)), FIXED);

        for (int i = 0; i < 30 && !dungeon.isFinished(); i++) {
            dungeon.update(0.05f, 0f, 0f);
        }

        assertThat(dungeon.isFinished()).isTrue();
        assertThat(dungeon.drainEvents()).anyMatch(GameEvent.PlayerDied.class::isInstance);
    }

    @Test
    void meleeAttackDoesNotHitEnemyOutsideRange() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        Enemy far = new Enemy(1, EnemyType.RAT, new Point(4, 2), 100, 100, 3, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of(far)), FIXED);

        dungeon.attack(1f, 0f);

        assertThat(far.hp()).isEqualTo(100);
    }

    @Test
    void lineOfSightBlocksDiagonalShotThroughWall() {
        Hero hero = TestStates.hero(new Point(2, 2), 100, 100, 0, 0);
        Enemy skeleton = new Enemy(1, EnemyType.SKELETON, new Point(4, 4), 100, 100, 4, 0);
        RunState state = state(hero, List.of(skeleton));
        state.grid().set(3, 3, com.heirs.core.dungeon.Tile.WALL);
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        dungeon.update(0.1f, 0f, 0f);

        assertThat(dungeon.projectiles()).isEmpty();
    }

    @Test
    void goblinAttack_throwsAcidFlaskFromRange() {
        Hero hero = TestStates.hero(new Point(2, 2), 100, 100, 0, 0);
        Enemy goblin = new Enemy(1, EnemyType.GOBLIN, new Point(6, 2), 100, 100, 4, 0);
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of(goblin)), FIXED);

        dungeon.update(0.1f, 0f, 0f);

        assertThat(dungeon.projectiles()).anyMatch(projectile ->
                projectile.type() == ProjectileType.ACID_FLASK
                        && projectile.ownerId() == goblin.id());

        for (int i = 0; i < 30; i++) {
            dungeon.update(0.05f, 0f, 0f);
        }

        assertThat(hero.hp()).isLessThan(100);
    }

    @Test
    void arrowStopsAtWall_andDoesNotHitEnemyBehindIt() {
        Hero hero = hero(HeroClass.ARCHER, 6, new Point(2, 2));
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(6, 2), 100, 100, 3, 0);
        RunState state = state(hero, List.of(enemy));
        state.grid().set(3, 2, com.heirs.core.dungeon.Tile.WALL);
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        dungeon.attack(1f, 0f);
        for (int i = 0; i < 10; i++) {
            dungeon.update(0.05f, 0f, 0f);
        }

        assertThat(dungeon.projectiles()).isEmpty();
        assertThat(enemy.hp()).isEqualTo(100);
    }

    @Test
    void attackWithoutAim_usesLastFacingDirection() {
        Hero hero = hero(HeroClass.ARCHER, 6, new Point(2, 2));
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of()), FIXED);

        dungeon.update(0.1f, -1f, 0f);
        assertThat(dungeon.heroFacingLeft()).isTrue();

        assertThat(dungeon.attack(0f, 0f)).isTrue();
        assertThat(dungeon.projectiles()).hasSize(1);
        assertThat(dungeon.projectiles().get(0).vx()).isLessThan(0f);
    }

    @Test
    void attackWhileMoving_keepsAimFacingDuringAnimation() {
        Hero hero = hero(HeroClass.ARCHER, 6, new Point(2, 2));
        RealtimeDungeon dungeon = new RealtimeDungeon(state(hero, List.of()), FIXED);

        dungeon.attack(-1f, 0f);
        dungeon.update(0.1f, 1f, 0f);

        assertThat(dungeon.heroFacingLeft()).isTrue();
    }

    @Test
    void descendClearsProjectiles() {
        Hero hero = hero(HeroClass.ARCHER, 6, new Point(8, 6));
        RunState state = TestStates.state(
                TestStates.level(1, TestStates.START, TestStates.STAIRS),
                hero,
                List.of(),
                List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        dungeon.attack(1f, 0f);
        assertThat(dungeon.projectiles()).isNotEmpty();

        assertThat(dungeon.descend()).isTrue();

        assertThat(dungeon.projectiles()).isEmpty();
    }
}
