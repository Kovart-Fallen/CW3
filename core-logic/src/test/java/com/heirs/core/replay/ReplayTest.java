package com.heirs.core.replay;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.meta.Ability;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReplayTest {

    private static Replay load(String name) {
        try (InputStream in = ReplayTest.class.getResourceAsStream("/replays/" + name + ".json")) {
            assertThat(in).as("resource /replays/%s.json", name).isNotNull();
            return new ReplayLoader().load(in);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @Test
    void goldenReplays_areReproducible() {
        for (String name : List.of(
                "floor1-wait", "floor1-move", "floor2-fireball", "floor3-shield", "floor1-dash")) {
            Replay replay = load(name);
            ReplayPlayer.verify(replay);
            String first = ReplayPlayer.play(replay);
            String second = ReplayPlayer.play(replay);
            assertThat(first).as(name).isEqualTo(second);
            assertThat(first).isEqualTo(replay.expectedHash());
        }
    }

    @Test
    void loaderReadsAllFields() {
        Replay replay = load("floor2-fireball");

        assertThat(replay.formatVersion()).isEqualTo(1);
        assertThat(replay.name()).isEqualTo("floor2-fireball");
        assertThat(replay.seed()).isEqualTo(777L);
        assertThat(replay.depth()).isEqualTo(2);
        assertThat(replay.heir()).isEqualTo(new Heir("Сора", HeroClass.MAGE, Ability.FIREBALL));
        assertThat(replay.commands()).containsExactly("MOVE:N", "WAIT");
        assertThat(replay.expectedHash()).isEqualTo("ddb1bcee0028fbfb");
    }

    @Test
    void wrongExpectedHash_isReportedWithActualValue() {
        Replay original = load("floor1-wait");
        Replay broken = new Replay(
                original.formatVersion(),
                original.name(),
                original.seed(),
                original.depth(),
                original.heir(),
                original.commands(),
                "0000000000000000");

        assertThatThrownBy(() -> ReplayPlayer.verify(broken))
                .isInstanceOf(ReplayException.class)
                .hasMessageContaining("hash mismatch")
                .hasMessageContaining(ReplayPlayer.play(original));
    }

    @Test
    void parse_supportsAllCommandForms() {
        assertThat(ReplayPlayer.parse("WAIT", 0)).isEqualTo(new com.heirs.core.engine.Command.Wait());
        assertThat(ReplayPlayer.parse("DESCEND", 0))
                .isEqualTo(new com.heirs.core.engine.Command.Descend());
        assertThat(ReplayPlayer.parse("MOVE:N", 0)).isEqualTo(
                new com.heirs.core.engine.Command.Move(com.heirs.core.engine.Direction.NORTH));
        assertThat(ReplayPlayer.parse("ABILITY:e", 0)).isEqualTo(
                new com.heirs.core.engine.Command.UseAbility(com.heirs.core.engine.Direction.EAST));
        assertThat(ReplayPlayer.parse("USE:S", 0)).isEqualTo(
                new com.heirs.core.engine.Command.UseAbility(com.heirs.core.engine.Direction.SOUTH));
    }

    @Test
    void malformedCommands_areRejected() {
        assertThatThrownBy(() -> ReplayPlayer.parse("JUMP:N", 0))
                .isInstanceOf(ReplayException.class);
        assertThatThrownBy(() -> ReplayPlayer.parse("MOVE:X", 0))
                .isInstanceOf(ReplayException.class);
        assertThatThrownBy(() -> ReplayPlayer.parse("", 0))
                .isInstanceOf(ReplayException.class);
        assertThatThrownBy(() -> ReplayPlayer.parse(null, 0))
                .isInstanceOf(ReplayException.class);
    }

    @Test
    void invalidReplayJson_isRejected() {
        ReplayLoader loader = new ReplayLoader();

        assertThatThrownBy(() -> loader.load("{broken"))
                .isInstanceOf(ReplayException.class);
        assertThatThrownBy(() -> loader.load("{}"))
                .isInstanceOf(ReplayException.class);
        assertThatThrownBy(() -> loader.load("""
                {"formatVersion":2,"name":"x","seed":1,"depth":1,
                 "heir":{"name":"Эрик","class":"WARRIOR","ability":"DASH"},
                 "commands":[],"expectedHash":"0000000000000000"}
                """))
                .isInstanceOf(ReplayException.class);
        assertThatThrownBy(() -> loader.load("""
                {"formatVersion":1,"name":"x","seed":1,"depth":1,
                 "heir":{"name":"Эрик","class":"PALADIN","ability":"DASH"},
                 "commands":[],"expectedHash":"0000000000000000"}
                """))
                .isInstanceOf(ReplayException.class);
        assertThatThrownBy(() -> loader.load("""
                {"formatVersion":1,"name":"x","seed":1,"depth":1,
                 "heir":{"name":"Эрик","class":"WARRIOR","ability":"FIREBALL"},
                 "commands":[],"expectedHash":"0000000000000000"}
                """))
                .isInstanceOf(ReplayException.class);
        assertThatThrownBy(() -> loader.load("""
                {"formatVersion":1,"name":"x","seed":1,"depth":1,
                 "heir":{"name":"Эрик","class":"WARRIOR","ability":"DASH"},
                 "commands":[],"expectedHash":"xyz"}
                """))
                .isInstanceOf(ReplayException.class);
    }
}
