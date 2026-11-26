package com.heirs.core.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class BossTypeTest {

    @Test
    void bossTypeCyclesEveryFiveFloors() {
        assertThat(BossType.forDepth(5)).isEqualTo(BossType.BONE_WARDEN);
        assertThat(BossType.forDepth(10)).isEqualTo(BossType.PLAGUE_BRUTE);
        assertThat(BossType.forDepth(15)).isEqualTo(BossType.ABYSS_SORCERER);
        assertThat(BossType.forDepth(20)).isEqualTo(BossType.BONE_WARDEN);
        assertThat(BossType.forDepth(25)).isEqualTo(BossType.PLAGUE_BRUTE);
    }

    @Test
    void nonBossDepthIsRejected() {
        assertThatThrownBy(() -> BossType.forDepth(4))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BossType.forDepth(6))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BossType.forDepth(0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void statsAndRewardScaleWithDepth() {
        BossType boss = BossType.BONE_WARDEN;

        assertThat(boss.hpAtDepth(10)).isGreaterThan(boss.hpAtDepth(5));
        assertThat(boss.atkAtDepth(10)).isGreaterThan(boss.atkAtDepth(5));
        assertThat(boss.xpAtDepth(10)).isGreaterThan(boss.xpAtDepth(5));
        assertThat(boss.hpAtDepth(5)).isGreaterThan(100);
    }

    @Test
    void bossDepthHelperMatchesFiveFloorInterval() {
        assertThat(BossType.isBossDepth(5)).isTrue();
        assertThat(BossType.isBossDepth(10)).isTrue();
        assertThat(BossType.isBossDepth(6)).isFalse();
    }
}
