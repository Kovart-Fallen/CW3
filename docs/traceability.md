# Трассируемость требований

Обновляется на каждом этапе. «Авто» — автоматические тесты, «Ручн.» — тест-кейсы из docs/test-cases.md.

| Требование | Тесты | Состояние |
|------------|-------|-----------|
| FR-DNG-01, FR-DNG-02 | DungeonGeneratorPropertyTest.sameSeedAndParams_giveIdenticalLevel, rooms_areSizedWithinLimitsAndStayInsideBorderWithoutOverlap; DungeonGeneratorTest.sameSeed_givesIdenticalLevel, differentSeeds_giveDifferentLevels | Авто: property 1000 + seed sweep |
| FR-DNG-03 | DungeonGeneratorPropertyTest.everyWalkableTileIsReachable_andStairsIsSingleAndDistinctFromStart, outerBorder_isAlwaysWall; DungeonGeneratorTest.allWalkableTilesAreConnectedToStart, startAndStairsAreDistinctWalkableTiles_andStairsIsUnique, outerBorderIsAlwaysWall | Авто: property 1000 + seed sweep |
| FR-DNG-04 | RunFactoryTest.floorSeed_isDerivedFromRunSeedAndDepth, enterFloor_incrementsDepth_usesNextSeed_andMovesHeroToNewStart; TurnProcessorTest.descend_offStairs_isRejected_withoutTransition, descend_onStairs_callsTransitionAndSkipsEnemyTurns; RunIntegrationTest.run_canBeCompletedByCommands_andReplaysDeterministically | Авто: unit + интеграционный прогон 3 этажей |
| FR-DNG-05 | DungeonGeneratorPropertyTest.roomCount_isMinOfEightPlusDepthAndSixteen, rooms_areSizedWithinLimitsAndStayInsideBorderWithoutOverlap; DungeonGeneratorTest.roomCountGrowsWithDepth_butIsCapped | Авто: property 1000 + seed sweep |
| FR-TRN-01 | TurnProcessorTest.*; RunIntegrationTest (пошаговый движок сохранён для replay/тестов); RealtimeDungeonTest (живой режим) | Авто: unit; live-режим — realtime |
| FR-TRN-02 | TurnProcessorTest.moveToFreeCell_movesHeroAndConsumesTurn, movingOntoGold_picksItUpAutomatically, wait_consumesTurn_withoutEvents; CommandTest; DirectionTest; RealtimeDungeonTest.holdsHeldDirection_* | Авто: unit + realtime |
| FR-TRN-03 | TurnProcessorTest.moveIntoEnemy_attacksWithoutMoving_andThenEnemyRetaliates, attackThatKillsEnemy_emitsDied_removesEnemy_andSkipsItsTurn, damage_hasMinimumOne_evenAgainstHighDefence; RealtimeDungeonTest.warriorAttack_killsAdjacentEnemy_onSecondSwing; RealtimeCombatTest | Авто: unit + realtime |
| Realtime-бой по ЛКМ (запрос заказчика) | RealtimeCombatTest.warriorAttack_*, archerAttack_*, mageAttack_*, skeletonAttack_*, goblinAttack_*, arrowStopsAtWall_*, descendClearsProjectiles; RealtimeDungeonTest.enemyMovesAndAttacksInRealTime; AssetsPresenceTest.actorSheets_haveDistinctIdleWalkAndAttackRows | Авто: unit + ассеты; UI — TC-004/TC-016 |
| Хитбоксы по спрайтам (запрос заказчика) | RealtimeCombatTest.warriorAttack_hitsDiagonalEnemy_bySpriteEdge, ratAttacksHero_bySpriteEdge_atDiagonalContact, arrowGrazingSpriteEdge_hitsEnemy_withoutCenterHit, mageSplash_damagesEnemy_whenOnlySpriteEdgeIsInRadius, hitbox_coversSpriteBody_andEndsAtItsEdge, splashReachesSpriteEdge_whenCenterIsOutsideRadius | Авто: unit + realtime; UI — TC-022 |
| Мышь в меню (запрос заказчика) | UiLayoutTest (доли полос, границы); ручная проверка главного меню и настроек | Авто: unit; UI — TC-023 |
| Визуальный UI (запрос заказчика) | AssetsPresenceTest.uiAtlas_hasPanelButtonSlotAndDistinctIcons, UiLayoutTest; ручная проверка меню/хаба/данжа | Авто: unit + ассеты; UI — TC-024 |
| Диалог NPC (запрос заказчика) | HubScreen UI: `activeNpcId`, портрет из `hub_npcs.png`, панель без полноэкранного затемнения; ручная проверка | UI — TC-025 |
| Runewood UI, Raven и BDragon (запрос заказчика) | AssetsPresenceTest (ui.png, raven_icons.png, runewood_bar.png), UiSkin/UiLayout; ручная проверка меню/хаба/данжа/диалога | Авто: unit + ассеты; UI — TC-026 |
| Крупный портрет и ответы справа (запрос заказчика) | HubScreen UI: масштабируемый портрет, две колонки, скрытие нижней подсказки под диалогом; ручная проверка | UI — TC-027 |
| Боссы каждые 5 этажей (запрос заказчика) | DungeonGeneratorBossTest (большая комната, лестница внутри, связность), EnemySpawnerBossTest (спавн в арене, обычные враги не в арене), BossTypeTest (цикл/масштабирование), RealtimeBossTest (веера, рывок, слэм, магия), RunFactoryBossTest (босс на 5/10), AssetsPresenceTest (листы 64×64) | Авто: unit + realtime + ассеты; UI — TC-028 |
| Босс-полоса и журнал-вкладка (запрос заказчика) | DungeonScreen UI: полоса без фона, `journalOpen`/`journalProgress`, вкладка на высоте панели, анимация 0,22 с, J/ЛКМ, клик не атакует; ручная проверка | UI — TC-029 |
| Разные формы комнат и автотайлинг (запрос заказчика) | RoomShapeTest, ShapedDungeonPropertyTest (1000 seed), RunFactoryTest.withRoomTemplates_enablesVariedRoomShapes, AssetsPresenceTest (dungeon atlas); DungeonGeneratorTemplateTest | Авто: unit + property; UI — TC-017 |
| Fullscreen и настройки камеры (запрос заказчика) | GameSettingsTest (defaults/clamp/persist), BaseScreenViewportTest (16:9/16:10/4:3 без полос), ScrollInputTest, GameAssetsHeadlessTest (font supersampling), BaseScreen/DungeonScreen UI; ручная проверка | Авто: unit + UI; TC-018/TC-019 |
| FR-CMB-01 | CombatTest.damageFor_*, roll_consumesVarianceThenCrit_inThatOrder, roll_withZeroCritChance_neverCrits_andWithOne_alwaysCrits; TurnProcessorTest.playerAttack_withGuaranteedCrit_dealsDoubleDamage, playerAttack_withVariance_staysWithinPlusMinusOne, damage_hasMinimumOne_evenAgainstHighDefence; BalanceConfigTest | Авто: unit + границы |
| FR-CMB-02 | HeroTest.damage_atExactHp_reachesZeroAndKills, damage_aboveHp_isClampedToZero; TurnProcessorTest.heroDies_whenHpReachesExactlyZero_andSurvivesAtOne, heroDeath_endsRun_andLaterEnemiesDoNotAct, attackThatKillsEnemy_emitsDied_removesEnemy_andSkipsItsTurn | Авто: unit |
| FR-CMB-03 | HeroTest.gainXp_exactlyThreshold_levelsUp_andResetsXp, gainXp_oneBelowThreshold_doesNotLevel, gainXp_canRaiseSeveralLevelsAtOnce_withAllBonuses, gainXp_carriesExcessToNextLevel, gainXp_healsFiveButNeverAboveMaxHp; TurnProcessorTest.enemyDeath_awardsXp_andEmitsLevelUpAfterDied, enemyDeath_belowThreshold_awardsXpWithoutLevelUp; HeroTest.fromMeta_andGainXp_combineMetaAndRunLevelBonuses | Авто: unit + границы |
| FR-AI-01 (RAT) | EnemyAiTest.ratMovesOneStepTowardHero_whenInsideAggro, ratStaysOutsideAggroRange, ratAggroRange_isInclusiveAtEightSteps_andExcludesNine; RunIntegrationTest | Авто: unit + интеграционный прогон |
| FR-AI-02 (SKELETON) | EnemyAiTest.skeletonPatrolsRandomFreeNeighbour_whenHeroOutsideAggro, skeletonPatrol_isDeterministicForSameSeed, skeletonPursues_whenHeroInsideAggro | Авто: unit |
| FR-AI-03 (GOBLIN) | EnemyAiTest.goblinBelowThirtyPercent_fleesToCellFarthestFromHero, goblinAtExactlyThirtyPercent_pursuesAndAttacks, goblinFleeTieBreaksInNeighbourOrder_upRightDownLeft | Авто: unit + граница 30% |
| FR-AI-04 (A*) | PathfinderTest.findsShortestPath_andReturnsStepsWithoutStart, pathLengthEqualsBfsDistance_onGeneratedFloors (1000 seed), pathIsDeterministic, unreachablePoint_givesEmptyOptional | Авто: differential 1000 + unit |
| FR-AI-05 | EnemyAiTest.enemyCannotStepOntoAnotherEnemy, enemyCannotStepOntoHero; FloorPopulationPropertyTest.populationObeysPlacementRules (1000) | Авто: unit + property |
| FR-DNG-06 | EnemySpawnerTest (бюджет, типы, комнаты, старт/лестница, масштабирование), FloorPopulationPropertyTest.populationObeysPlacementRules, RunFactoryTest.everyPopulatedFloor_passesInvariants | Авто: unit + property 1000 + инварианты |
| FR-DNG-07 | GoldPlacerTest (2–4 кучки, 5×глубина, комнаты, старт/лестница/враги), FloorPopulationPropertyTest.populationObeysPlacementRules | Авто: unit + property 1000 |
| FR-DNG-08 | FieldOfViewTest (радиус, стены, память), FovState reset, RunStateTest.fovStartsAtHero_andIsClearedOnNewFloor; DungeonFogTest (яркость света), DungeonFog/DungeonScreen UI | Авто: unit + интеграция; UI — TC-021 |
| FR-DNG-09 | InventoryTest (5/6/7), ItemPlacerTest (0–2, комнаты, запреты), ItemUseTest (лечение/кап/полный инвентарь), InputMapperTest.digitsOneToSix | Авто: unit + границы |
| FR-DNG-11 (Tiled-шаблоны) | RoomTemplateParserTest (3 реальных .tmx + негативные случаи), RoomTemplateValidatorTest, RoomTemplateTest, RoomTemplateLoaderTest, DungeonGeneratorTemplateTest (детерминизм, двери, pattern, maxRoomSize), TemplatedDungeonPropertyTest (1000 seed), EnemySpawnerTemplateTest, FloorPopulationPropertyTest.templatedPopulationObeysThreatBudgetAndPlacementRules | Авто: 3 реальных шаблона + property 1000 + бюджет |
| FR-HRS-05 | HeirTraitTest, HeirGeneratorTest.offeredTraits_*, TraitEffectTest (золото), JsonSaveRepositoryTest (trait), HeroTest.fromMeta_copiesTraitFromHeir | Авто: unit + сохранение |
| FR-CMB-04 (DASH) | AbilityTest.dash_movesUpToThreeCells_andStartsCooldown, dash_stopsBeforeEnemy_withoutAttackingIt, dash_withWallAdjacent_isInvalid_andConsumesNothing, dash_picksUpGoldOnEveryCrossedCell | Авто: unit + границы |
| FR-CMB-04 (SHIELD) | AbilityTest.shield_absorbsFirstEnemyHit_andLastsFiveTurnPhases, shield_expiresAfterFiveTurnPhases, shield_absorbsExactlyTenAcrossSeveralHits, shield_absorbsAtMostTen_andPassesRemainderToHp; HeroTest.shield_* | Авто: unit + границы 10/5 |
| FR-CMB-04 (ARROW_VOLLEY) | AbilityTest.arrowVolley_hitsFirstEnemyOnLine_withOneAndHalfAttack, arrowVolley_reachesTargetAtFiveCells_butNotSix, arrowVolley_isBlockedByWall_andNeedsTarget | Авто: unit + границы 5/6 |
| FR-CMB-04 (FIREBALL) | AbilityTest.fireball_hitsTargetWithDoubleAttack_andAdjacentEnemiesWithNormalAttack, fireball_explodesAtLastCellBeforeWall_andStillDamagesNeighbours, fireball_reachesMaxRange_andBeyondOnlyTakesSplash, fireball_withWallAdjacent_isInvalid, fireball_intoEmptyArea_isValid_andConsumesTurn | Авто: unit + область/дальность |
| FR-CMB-04 (HEAL) | AbilityTest.heal_restoresCeilThirtyPercent_andStartsCooldown, heal_neverExceedsMaxHp, heal_roundsUpForNonDivisibleMaxHp, heal_atFullHealth_isInvalid_andConsumesNothing | Авто: unit + границы |
| FR-CMB-04 (перезарядка) | AbilityTest.ability_cooldownLastsExactlyNInterveningTurns; TurnProcessorTest.useAbility_onCooldown_isRejected_withoutConsumingTurn | Авто: unit |
| Инварианты состояния (9.3, I1–I8) | InvariantsTest (все инварианты и границы), RunIntegrationTest (check после каждой команды), RunFactoryTest (check после входа на этаж) | Авто |
| FR-HUB-01, FR-HUB-06, FR-HUB-07 | TmxMapParserTest, HubMapValidatorTest, HubContentTest.realHub_hasExpectedSpawnNpcsAndPortal, GameAssetsHeadlessTest.hubMapLoadsFromClasspath_andBuildsWorld | Авто (логика карты); UI — TC-002 |
| FR-HUB-02, FR-HUB-03 | HubWorldTest.movesInFourDirections_butNotThroughWallsOrNpcs, npcNearby_*; FreeMovementTest (непрерывные координаты, стены/NPC, скольжение); HubContentTest; HubScreen | Авто: unit; UI — TC-002 |
| FR-HUB-04 | HubWorldTest.npcNearby_returnsFirstNeighbourInOrder_upRightDownLeft; HubContentTest.everyNpcIdFromHub_hasADialogueFile; HubScreen | Авто: unit + контент; UI — TC-002 |
| FR-HUB-05 | HubWorldTest.portalTarget_appearsOnlyOnPortalCell; HubContentTest.realHub_hasExpectedSpawnNpcsAndPortal; HubScreen.startRun | Авто: unit + контент; UI — TC-004 |
| Ночная улица хаба (запрос заказчика) | HubContentTest.realHub_* , realHub_zonesCoverCanonicalNpcAreas и realHub_hasExternalShopProps; HubWorldTest.zones_*; HubMapValidatorTest.zone*; GameAssetsHeadlessTest.hubSpawnPath_toPortal_isWalkable; AssetsPresenceTest (hub.png/npcs/props/glow) | Авто: unit + контент + путь; UI — TC-020 |
| Интерьеры лавок (запрос заказчика) | InteriorMapTest (валидация, достижимость выхода/NPC, мебель); InteriorContentTest (разные планировки 22×14, 20×13, 24×14, триггеры hub.tmx, NPC у двери); HubWorldTest.shop*; HubMapValidatorTest.shop*; GameFlowTest/GameSessionTest (HUB ↔ INTERIOR); GameAssetsHeadlessTest.shopInteriors*, shopTmx*, propSheet*; DialogueOverlayTest; AssetsPresenceTest (maps/shops, interiors.png, hub_props 304×16) | Авто: unit + контент + загрузка libGDX; UI — TC-030 |
| FR-DLG-01, FR-DLG-02 | DialogueLoaderTest.realAssets_loadAndValidate, minimalValidDialogue_loads; DialogueSessionTest.* | Авто: 3 реальных файла + unit |
| FR-DLG-03 | DialogueRulesTest.conditions_coverAllFourForms, canAfford_*; DialogueSessionTest.unaffordableChoice_*, flagConditionAndAction_* | Авто: unit + границы |
| FR-DLG-04 | DialogueRulesTest.buyAction_*, setFlagAction_*, placeholders_render*; DialogueSessionTest.purchaseThroughDialogue_* | Авто: unit + покупка через диалог |
| FR-DLG-05 | DialogueValidatorTest, DialogueRulesTest.validator_*, DialogueLoaderTest.unknownConditionActionAndPlaceholder_* | Авто: структура + контент |
| FR-DLG-06 | HubScreen: стрелки/цифры/Enter/Esc в окне диалога | Ручн. TC-002/TC-003 |
| FR-DLG-07 | HubContentTest.everyNpcIdFromHub_hasADialogueFile (blacksmith/alchemist/keeper) | Авто: контент |
| FR-HRS-01 | RunSummaryTest; GameSessionTest.finishRun_depositsGoldOnce_andBuildsSummary, deathImmediatelyBuildsSummary_andHeirMustBeChosenBeforeHub | Авто: unit + сценарий цикла |
| FR-HRS-02 | MetaProgressTest.deposit_*; GameSessionTest.finishRun_depositsGoldOnce_andBuildsSummary, finishRun_appliesInheritanceRateWithFloor | Авто: unit + границы ставки |
| FR-HRS-03 | HeirGeneratorTest; GameSessionTest.heirOffers_areDeterministicForSeedAndGeneration_andGrowWithUpgrade, chosenHeirAndGeneration_areUsedByNextRun | Авто: 300 seed + сценарий |
| FR-HRS-04 | GameSessionTest.deathImmediatelyBuildsSummary_andHeirMustBeChosenBeforeHub (нельзя пропустить/выбрать дважды), chosenHeirAndGeneration_areUsedByNextRun | Авто: сценарий |
| FR-HRS-06 | MetaProgressTest.bestDepth_keepsMaximum_andGenerationAdvances; GameSessionTest.finishRun_* (recordDepth) | Авто; показ Хранителем — этап 8 |
| FR-MET-01, FR-MET-02 | MetaProgressTest.purchase_*, costs_growLinearlyWithLevel | Авто, есть в каркасе |
| FR-MET-03 | GameSessionTest.purchasedUpgrades_applyToNextHeroThroughSession, purchasedUpgrades_surviveHeirCycle_andApplyToNextHero | Авто: сценарий |
| FR-SAV-01 | JsonSaveRepositoryTest.roundTrip_restoresAllFields, savedJson_hasSpecifiedVersionAndClassField | Авто: @TempDir |
| FR-SAV-02 | JsonSaveRepositoryTest (запись); точки автосохранения — `GameContext.save`, `purchase` и экраны (game) | Авто: репозиторий; точки — ручная проверка |
| FR-SAV-03 | JsonSaveRepositoryTest.failedWrite_doesNotDamagePreviousSave, backup_copiesCurrentSaveAndKeepsItOnDisk | Авто: атомарная запись/бэкап |
| FR-SAV-04 | JsonSaveRepositoryTest.emptyFile_isQuarantinedAndReported, brokenJson_isQuarantined, unknownVersion_isRejected, negativeGold_isRejected, upgradeAboveMaximum_isRejected, missingRequiredField_isRejected, foreignAbility_isRejected, quarantine_doesNotOverwriteEarlierCorruptFile | Авто: @TempDir + фиксированное время |
| FR-SAV-05 | JsonSaveRepositoryTest (путь передаётся в конструктор); каталог `<user.home>/.heirs-of-the-depths` — `GameContext` | Авто: параметр пути; каталог — game |
| FR-MENU-01 | MainMenuScreen: стрелки/Enter, три пункта | Ручн. TC-001 |
| FR-MENU-04 | DungeonScreen пауза по Esc и выход из забега через подтверждение | Ручн. TC-008 |
| FR-UI-01 | GameAssetsHeadlessTest.fontContainsCyrillicGlyphs; FontFactory | Авто: headless FreeType + кириллица; UI — TC-010 |
| FR-UI-02 | InputMapperTest (стрелки/WASD, held direction, Space+стрелка, Wait, Descend, Esc); DungeonScreen плавное движение и камера | Авто: Mockito Input; UI — TC-004/TC-014 |
| FR-UI-03 | EventLogTest (последние 5 событий); DungeonScreen HUD (включая инвентарь) | Авто: журнал; HUD — TC-005 |
| FR-MENU-02 | MainMenuScreen: `hasContinue`/disabled пункт; `GameContext.loadSaveAtStartup` | Ручная проверка UI (логика загрузки — FR-SAV-01/04) |
| FR-MENU-03 | JsonSaveRepositoryTest.backup_*; MainMenuScreen подтверждение; `GameContext.newGame` | Авто: backup; UI — ручная проверка |
| Автомат состояний (4.4) | GameFlowTest | Авто, есть в каркасе |
| NFR-01 (детерминизм) | GameRandomTest, DeterminismGuardTest, RunStateHashTest, RunIntegrationTest, FuzzTest.commandGenerator_usesOnlyDeterministicApi, ReplayTest.goldenReplays_areReproducible | Авто: unit + replay + fuzz |
| Replay (7.4, 9.2) | ReplayTest.goldenReplays_areReproducible, loaderReadsAllFields, wrongExpectedHash_*, parse_*, malformedCommands_*, invalidReplayJson_* | Авто: 5 golden-файлов |
| Fuzz (9.2) | FuzzTest.randomCommands_neverViolateInvariants (20 seed × 10 000 команд) | Авто |
| Пороги метрик (9.4) | core-logic/build.gradle: jacocoTestCoverageVerification (85/80), PIT mutationThreshold 70; `./gradlew build` | Авто: CI |
| Workflow мутаций (10.3) | .github/workflows/mutation.yml (workflow_dispatch, artifact pit-report) | Ручной запуск |
| Остальные FR | — | Появятся на этапах 9–10 |
