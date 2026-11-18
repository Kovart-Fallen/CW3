package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GridTest {

    @Test
    void equalsAndHashCode_followCellContents() {
        Grid first = new Grid(4, 3);
        Grid second = new Grid(4, 3);
        second.set(1, 1, Tile.FLOOR);

        assertThat(first).isNotEqualTo(second);
        assertThat(first.hashCode()).isNotEqualTo(second.hashCode());

        second.set(1, 1, Tile.WALL);
        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());

        Set<Grid> unique = new HashSet<>();
        unique.add(first);
        unique.add(second);
        assertThat(unique).hasSize(1);
    }

    @Test
    void equalityIsFalseForDifferentTypesAndSizes() {
        Grid small = new Grid(2, 2);
        Grid large = new Grid(3, 2);

        assertThat(small).isNotEqualTo(null);
        assertThat(small).isNotEqualTo("grid");
        assertThat(small).isNotEqualTo(large);
    }
}
