package com.heirs.core.dialogue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.UpgradeType;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DialogueRulesTest {

    private static MetaProgress meta() {
        MetaProgress meta = new MetaProgress(7L);
        meta.setHeir(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH));
        meta.depositRunGold(100, BalanceConfig.defaults());
        return meta;
    }

    @Test
    void conditions_coverAllFourForms() {
        MetaProgress meta = meta();

        assertThat(ConditionEvaluator.isSatisfied(null, meta)).isTrue();
        assertThat(ConditionEvaluator.isSatisfied("canAfford:ATK", meta)).isTrue();
        assertThat(ConditionEvaluator.isSatisfied("notMaxed:ATK", meta)).isTrue();
        assertThat(ConditionEvaluator.isSatisfied("flag:met_keeper", meta)).isFalse();
        assertThat(ConditionEvaluator.isSatisfied("!flag:met_keeper", meta)).isTrue();

        meta.setFlag("met_keeper");
        assertThat(ConditionEvaluator.isSatisfied("flag:met_keeper", meta)).isTrue();
        assertThat(ConditionEvaluator.isSatisfied("!flag:met_keeper", meta)).isFalse();
    }

    @Test
    void canAfford_isFalseBelowPrice_andNotMaxedFalseAtCap() {
        MetaProgress poor = new MetaProgress(1L);
        poor.setHeir(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH));
        poor.depositRunGold(49, BalanceConfig.defaults());
        assertThat(ConditionEvaluator.isSatisfied("canAfford:ATK", poor)).isFalse();

        MetaProgress maxed = new MetaProgress(1L);
        maxed.setHeir(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH));
        maxed.depositRunGold(10_000, BalanceConfig.defaults());
        for (int i = 0; i < UpgradeType.ATK.maxLevel(); i++) {
            maxed.purchase(UpgradeType.ATK);
        }
        assertThat(ConditionEvaluator.isSatisfied("notMaxed:ATK", maxed)).isFalse();
    }

    @Test
    void invalidConditions_areReported() {
        assertThat(ConditionEvaluator.validate("canAfford:ATK")).isEmpty();
        assertThat(ConditionEvaluator.validate("canAfford:LUCK")).isPresent();
        assertThat(ConditionEvaluator.validate("flag:")).isPresent();
        assertThat(ConditionEvaluator.validate("unknown:ATK")).isPresent();
        assertThatThrownBy(() -> ConditionEvaluator.isSatisfied("canAfford:LUCK", meta()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void buyAction_spendsGoldAndRaisesLevel_onlyWhenAffordable() {
        MetaProgress meta = meta();

        assertThat(ActionExecutor.execute("buy:ATK", meta)).isTrue();
        assertThat(meta.gold()).isEqualTo(50);
        assertThat(meta.level(UpgradeType.ATK)).isEqualTo(1);

        MetaProgress poor = new MetaProgress(1L);
        poor.setHeir(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH));
        assertThat(ActionExecutor.execute("buy:ATK", poor)).isFalse();
        assertThat(poor.gold()).isZero();
        assertThat(poor.level(UpgradeType.ATK)).isZero();
    }

    @Test
    void setFlagAction_setsFlag_andNullActionDoesNothing() {
        MetaProgress meta = meta();

        assertThat(ActionExecutor.execute("setFlag:met_keeper", meta)).isTrue();
        assertThat(meta.hasFlag("met_keeper")).isTrue();
        assertThat(ActionExecutor.execute(null, meta)).isTrue();
    }

    @Test
    void invalidActions_areReported() {
        assertThat(ActionExecutor.validate("buy:ATK")).isEmpty();
        assertThat(ActionExecutor.validate("buy:LUCK")).isPresent();
        assertThat(ActionExecutor.validate("setFlag:")).isPresent();
        assertThat(ActionExecutor.validate("sell:ATK")).isPresent();
        assertThatThrownBy(() -> ActionExecutor.execute("sell:ATK", meta()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void placeholders_renderCurrentMetaValues() {
        MetaProgress meta = meta();
        meta.recordDepth(6);
        meta.advanceGeneration();

        assertThat(DialogueText.render(
                        "{gold}/{generation}/{bestDepth}/{cost:ATK}/{level:ATK}", meta))
                .isEqualTo("100/2/6/50/0");
    }

    @Test
    void unknownOrMalformedPlaceholder_isReported() {
        assertThat(DialogueText.validate("Цена {cost:ATK}")).isEmpty();
        assertThat(DialogueText.validate("{cost:LUCK}")).isPresent();
        assertThat(DialogueText.validate("{unknown}")).isPresent();
        assertThat(DialogueText.validate("{gold")).isPresent();
        assertThat(DialogueText.validate("{}")).isPresent();
        assertThatThrownBy(() -> DialogueText.render("{unknown}", meta()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void validator_requiresUnconditionalChoiceInNonEmptyNode() {
        DialogueTree tree = tree(
                new DialogueNode(
                        "a",
                        "NPC",
                        "text",
                        List.of(new DialogueChoice("x", null, "flag:met_keeper", null))));

        assertThat(DialogueValidator.validate(tree))
                .anyMatch(error -> error.contains("no unconditional choice"));
    }

    @Test
    void validator_reportsUnknownConditionActionAndPlaceholder() {
        DialogueChoice choice = new DialogueChoice(
                "{unknown}", null, "canAfford:LUCK", "sell:ATK");
        DialogueTree tree = tree(new DialogueNode("a", "NPC", "{bad}", List.of(choice)));

        List<String> errors = DialogueValidator.validate(tree);

        assertThat(errors).anyMatch(error -> error.contains("unknown placeholder"));
        assertThat(errors).anyMatch(error -> error.contains("unknown condition"));
        assertThat(errors).anyMatch(error -> error.contains("unknown action"));
    }

    @Test
    void validator_reportsBlankSpeakerAndChoiceText() {
        DialogueTree tree = tree(new DialogueNode(
                "a",
                " ",
                "text",
                List.of(new DialogueChoice(null, null, null, null))));

        List<String> errors = DialogueValidator.validate(tree);

        assertThat(errors).anyMatch(error -> error.contains("speaker"));
        assertThat(errors).anyMatch(error -> error.contains("text must not be null"));
    }

    private static DialogueTree tree(DialogueNode... nodes) {
        Map<String, DialogueNode> map = new java.util.HashMap<>();
        for (DialogueNode node : nodes) {
            map.put(node.id(), node);
        }
        return new DialogueTree("t", nodes[0].id(), map);
    }
}
