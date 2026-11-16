package com.heirs.core.save;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.meta.Ability;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeirTrait;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.UpgradeType;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonSaveRepositoryTest {

    private static final long FIXED_TIME = 1_234L;
    private static final Heir HEIR =
            new Heir("Мирена", HeroClass.MAGE, Ability.FIREBALL, HeirTrait.MYOPIA);

    @TempDir
    Path dir;

    private JsonSaveRepository repository() {
        return new JsonSaveRepository(
                dir, Clock.fixed(Instant.ofEpochMilli(FIXED_TIME), ZoneOffset.UTC));
    }

    private static MetaProgress sample() {
        return MetaProgress.restore(
                7_213_098_123L,
                120,
                4,
                6,
                HEIR,
                Map.of(
                        UpgradeType.ATK, 1,
                        UpgradeType.DEF, 0,
                        UpgradeType.HP, 2,
                        UpgradeType.HEIR_SLOTS, 0),
                Set.of("met_keeper"));
    }

    private Path saveFile() {
        return dir.resolve(JsonSaveRepository.FILE_NAME);
    }

    @Test
    void missingFile_givesEmptyOptional() {
        assertThat(repository().load()).isEmpty();
        assertThat(repository().exists()).isFalse();
    }

    @Test
    void roundTrip_restoresAllFields() {
        JsonSaveRepository repository = repository();
        repository.save(sample());

        MetaProgress loaded = repository.load().orElseThrow();

        assertThat(loaded.masterSeed()).isEqualTo(7_213_098_123L);
        assertThat(loaded.gold()).isEqualTo(120);
        assertThat(loaded.generation()).isEqualTo(4);
        assertThat(loaded.bestDepth()).isEqualTo(6);
        assertThat(loaded.heir()).isEqualTo(HEIR);
        assertThat(loaded.level(UpgradeType.ATK)).isEqualTo(1);
        assertThat(loaded.level(UpgradeType.DEF)).isZero();
        assertThat(loaded.level(UpgradeType.HP)).isEqualTo(2);
        assertThat(loaded.level(UpgradeType.HEIR_SLOTS)).isZero();
        assertThat(loaded.flags()).containsExactly("met_keeper");
        assertThat(repository.exists()).isTrue();
    }

    @Test
    void repeatedLoad_returnsSameState() {
        JsonSaveRepository repository = repository();
        repository.save(sample());

        MetaProgress first = repository.load().orElseThrow();
        MetaProgress second = repository.load().orElseThrow();

        assertThat(second.masterSeed()).isEqualTo(first.masterSeed());
        assertThat(second.gold()).isEqualTo(first.gold());
        assertThat(second.generation()).isEqualTo(first.generation());
        assertThat(second.bestDepth()).isEqualTo(first.bestDepth());
        assertThat(second.heir()).isEqualTo(first.heir());
        assertThat(second.flags()).isEqualTo(first.flags());
        for (UpgradeType type : UpgradeType.values()) {
            assertThat(second.level(type)).isEqualTo(first.level(type));
        }
    }

    @Test
    void emptyFile_isQuarantinedAndReported() throws IOException {
        Files.createDirectories(dir);
        Files.writeString(saveFile(), "", StandardCharsets.UTF_8);

        assertThatThrownBy(() -> repository().load()).isInstanceOf(SaveException.class);

        assertThat(saveFile()).doesNotExist();
        assertThat(dir.resolve(JsonSaveRepository.FILE_NAME + ".corrupt-" + FIXED_TIME))
                .exists();
    }

    @Test
    void brokenJson_isQuarantined() throws IOException {
        Files.createDirectories(dir);
        Files.writeString(saveFile(), "{not json", StandardCharsets.UTF_8);

        assertThatThrownBy(() -> repository().load()).isInstanceOf(SaveException.class);

        assertThat(saveFile()).doesNotExist();
        assertThat(dir.resolve(JsonSaveRepository.FILE_NAME + ".corrupt-" + FIXED_TIME))
                .exists();
    }

    @Test
    void unknownVersion_isRejected() throws IOException {
        JsonSaveRepository repository = repository();
        repository.save(sample());
        rewriteSave("\"formatVersion\": 1", "\"formatVersion\": 2");

        assertThatThrownBy(repository::load).isInstanceOf(SaveException.class);
        assertThat(saveFile()).doesNotExist();
    }

    @Test
    void negativeGold_isRejected() throws IOException {
        JsonSaveRepository repository = repository();
        repository.save(sample());
        rewriteSave("\"gold\": 120", "\"gold\": -1");

        assertThatThrownBy(repository::load).isInstanceOf(SaveException.class);
    }

    @Test
    void upgradeAboveMaximum_isRejected() throws IOException {
        JsonSaveRepository repository = repository();
        repository.save(sample());
        rewriteSave("\"ATK\": 1", "\"ATK\": 99");

        assertThatThrownBy(repository::load).isInstanceOf(SaveException.class);
    }

    @Test
    void missingRequiredField_isRejected() throws IOException {
        JsonSaveRepository repository = repository();
        repository.save(sample());
        rewriteSave("\"formatVersion\": 1,\n", "");

        assertThatThrownBy(repository::load).isInstanceOf(SaveException.class);
    }

    @Test
    void missingUpgradesOrFlags_isRejected() throws IOException {
        JsonSaveRepository repository = repository();
        repository.save(sample());
        rewriteSave("\"flags\": [\n    \"met_keeper\"\n  ]", "\"flags\": null");

        assertThatThrownBy(repository::load).isInstanceOf(SaveException.class);
    }

    @Test
    void foreignAbility_isRejected() throws IOException {
        JsonSaveRepository repository = repository();
        repository.save(sample());
        rewriteSave("\"FIREBALL\"", "\"DASH\"");

        assertThatThrownBy(repository::load).isInstanceOf(SaveException.class);
    }

    @Test
    void failedWrite_doesNotDamagePreviousSave() throws IOException {
        JsonSaveRepository repository = repository();
        repository.save(sample());
        MetaProgress changed = MetaProgress.restore(
                1L, 999, 1, 1, HEIR, Map.of(), Set.of());
        Path temp = dir.resolve(JsonSaveRepository.TEMP_FILE_NAME);
        Files.createDirectory(temp);
        Files.writeString(temp.resolve("block"), "x", StandardCharsets.UTF_8);

        assertThatThrownBy(() -> repository.save(changed)).isInstanceOf(SaveException.class);
        assertThat(repository.load().orElseThrow().gold()).isEqualTo(120);

        Files.delete(temp.resolve("block"));
        Files.delete(temp);
    }

    @Test
    void backup_copiesCurrentSaveAndKeepsItOnDisk() throws IOException {
        JsonSaveRepository repository = repository();
        repository.save(sample());
        String original = Files.readString(saveFile(), StandardCharsets.UTF_8);

        repository.backup();

        Path backup = dir.resolve(JsonSaveRepository.BACKUP_FILE_NAME);
        assertThat(backup).exists();
        assertThat(Files.readString(backup, StandardCharsets.UTF_8)).isEqualTo(original);
        assertThat(repository.load()).isPresent();
    }

    @Test
    void backupWithoutSave_isNoOp() {
        repository().backup();

        assertThat(dir.resolve(JsonSaveRepository.BACKUP_FILE_NAME)).doesNotExist();
    }

    @Test
    void quarantine_doesNotOverwriteEarlierCorruptFile() throws IOException {
        Files.createDirectories(dir);
        Files.writeString(saveFile(), "first", StandardCharsets.UTF_8);
        assertThatThrownBy(() -> repository().load()).isInstanceOf(SaveException.class);

        Files.writeString(saveFile(), "second", StandardCharsets.UTF_8);
        assertThatThrownBy(() -> repository().load()).isInstanceOf(SaveException.class);

        assertThat(dir.resolve(JsonSaveRepository.FILE_NAME + ".corrupt-" + FIXED_TIME))
                .exists();
        assertThat(dir.resolve(JsonSaveRepository.FILE_NAME + ".corrupt-" + FIXED_TIME + "-1"))
                .exists();
    }

    @Test
    void savedJson_hasSpecifiedVersionAndClassField() throws IOException {
        repository().save(sample());

        String json = Files.readString(saveFile(), StandardCharsets.UTF_8);
        assertThat(json).contains("\"formatVersion\": 1");
        assertThat(json).contains("\"class\": \"MAGE\"");
        assertThat(json).contains("\"ability\": \"FIREBALL\"");
        assertThat(json).contains("\"trait\": \"MYOPIA\"");
        assertThat(json).contains("\"upgrades\"");
        assertThat(json).contains("\"flags\"");
    }

    @Test
    void savingWithoutHeir_isRejected() {
        MetaProgress noHeir = new MetaProgress(1L);

        assertThatThrownBy(() -> repository().save(noHeir))
                .isInstanceOf(SaveException.class);
    }

    private void rewriteSave(String from, String to) throws IOException {
        String json = Files.readString(saveFile(), StandardCharsets.UTF_8);
        assertThat(json).contains(from);
        Files.writeString(saveFile(), json.replace(from, to), StandardCharsets.UTF_8);
    }
}
