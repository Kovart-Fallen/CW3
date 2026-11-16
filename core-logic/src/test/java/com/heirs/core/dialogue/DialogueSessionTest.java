package com.heirs.core.dialogue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.UpgradeType;
import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Test;

class DialogueSessionTest {

    private static DialogueTree tree(String id) {
        try (InputStream in = DialogueSessionTest.class.getResourceAsStream("/dialogues/" + id + ".json")) {
            assertThat(in).as("asset /dialogues/%s.json", id).isNotNull();
            return new DialogueLoader().load(in);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static MetaProgress meta(int gold) {
        MetaProgress meta = new MetaProgress(1L);
        meta.setHeir(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH));
        if (gold > 0) {
            meta.depositRunGold(gold, BalanceConfig.defaults());
        }
        return meta;
    }

    @Test
    void startsAtStartNode_andRendersPlaceholders() {
        MetaProgress meta = meta(120);
        meta.recordDepth(3);

        DialogueSession session = new DialogueSession(tree("blacksmith"), meta);

        assertThat(session.currentNode()).get().extracting(DialogueNode::id).isEqualTo("greet");
        assertThat(session.text()).contains("120");
        assertThat(session.availableChoiceTexts().get(0)).contains("уровень 0/5").contains("цена 50");
        assertThat(session.isFinished()).isFalse();
    }

    @Test
    void purchaseThroughDialogue_spendsTreasuryAndRaisesUpgrade() {
        MetaProgress meta = meta(100);
        DialogueSession session = new DialogueSession(tree("blacksmith"), meta);

        session.choose(0);                                     // Усилить оружие
        assertThat(session.currentNode()).get().extracting(DialogueNode::id).isEqualTo("offer_atk");
        assertThat(session.availableChoiceTexts().get(0)).isEqualTo("Заплатить");
        session.choose(0);                                     // Заплатить

        assertThat(meta.gold()).isEqualTo(50);
        assertThat(meta.level(UpgradeType.ATK)).isEqualTo(1);
        assertThat(session.currentNode()).get().extracting(DialogueNode::id).isEqualTo("done");
        assertThat(session.isFinished()).isFalse();
        assertThat(session.availableChoiceTexts()).containsExactly("Что-нибудь ещё", "Уйти");

        session.choose(1);                                     // Уйти
        assertThat(session.isFinished()).isTrue();
        assertThat(session.availableChoices()).isEmpty();
        assertThatThrownBy(() -> session.choose(0)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void unaffordableChoice_isHidden_andIndicesReferToVisibleChoices() {
        MetaProgress meta = meta(0);
        DialogueSession session = new DialogueSession(tree("blacksmith"), meta);

        session.choose(0);                                     // Усилить оружие
        assertThat(session.currentNode()).get().extracting(DialogueNode::id).isEqualTo("offer_atk");
        assertThat(session.availableChoiceTexts()).containsExactly("Назад");

        session.choose(0);                                     // единственный видимый — Назад
        assertThat(session.currentNode()).get().extracting(DialogueNode::id).isEqualTo("greet");
    }

    @Test
    void flagConditionAndAction_workAcrossReturnToNode() {
        MetaProgress meta = meta(0);
        DialogueSession session = new DialogueSession(tree("keeper"), meta);
        assertThat(session.availableChoiceTexts()).contains("Кто вы?");

        session.choose(0);                                     // Кто вы? + setFlag
        assertThat(meta.hasFlag("met_keeper")).isTrue();
        session.choose(0);                                     // Понятно, назад в greet

        assertThat(session.availableChoiceTexts()).noneMatch(text -> text.equals("Кто вы?"));
    }

    @Test
    void terminalStartNode_isFinishedButStillHasText() {
        DialogueTree tree = new DialogueLoader().load("""
                {"id":"end","start":"a","nodes":{"a":{"speaker":"NPC","text":"Конец"}}}
                """);
        DialogueSession session = new DialogueSession(tree, meta(0));

        assertThat(session.isFinished()).isTrue();
        assertThat(session.text()).isEqualTo("Конец");
        assertThat(session.availableChoices()).isEmpty();
        assertThat(session.currentNode()).isPresent();
    }

    @Test
    void invalidChoiceIndex_andActionFailure_areRejected() {
        DialogueSession session = new DialogueSession(tree("blacksmith"), meta(0));
        assertThatThrownBy(() -> session.choose(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> session.choose(99)).isInstanceOf(IllegalArgumentException.class);

        DialogueTree failing = new DialogueLoader().load("""
                {"id":"fail","start":"a","nodes":{"a":{"speaker":"NPC","text":"x","choices":[
                  {"text":"Купить","next":null,"action":"buy:ATK"}
                ]}}}
                """);
        MetaProgress poor = meta(0);
        DialogueSession buySession = new DialogueSession(failing, poor);
        assertThatThrownBy(() -> buySession.choose(0)).isInstanceOf(IllegalStateException.class);
        assertThat(buySession.currentNode()).get().extracting(DialogueNode::id).isEqualTo("a");
    }

    @Test
    void finishedSession_hasNoText() {
        DialogueSession session = new DialogueSession(tree("blacksmith"), meta(100));
        session.choose(3);                                     // Уйти (next:null)

        assertThat(session.isFinished()).isTrue();
        assertThat(session.currentNode()).isEmpty();
        assertThatThrownBy(session::text).isInstanceOf(IllegalStateException.class);
    }
}
