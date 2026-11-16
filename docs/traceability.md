# Трассируемость требований

Обновляется на каждом этапе. «Авто» — автоматические тесты, «Ручн.» — тест-кейсы из docs/test-cases.md.

| Требование | Тесты | Состояние |
|------------|-------|-----------|
| FR-DNG-01, FR-DNG-02 | DungeonGeneratorPropertyTest.sameSeedAndParams_giveIdenticalLevel, rooms_areSizedWithinLimitsAndStayInsideBorderWithoutOverlap; DungeonGeneratorTest.sameSeed_givesIdenticalLevel, differentSeeds_giveDifferentLevels | Авто: property 1000 + seed sweep |
| FR-DNG-03 | DungeonGeneratorPropertyTest.everyWalkableTileIsReachable_andStairsIsSingleAndDistinctFromStart, outerBorder_isAlwaysWall; DungeonGeneratorTest.allWalkableTilesAreConnectedToStart, startAndStairsAreDistinctWalkableTiles_andStairsIsUnique, outerBorderIsAlwaysWall | Авто: property 1000 + seed sweep |
| FR-DNG-04 | RunFactoryTest.floorSeed_isDerivedFromRunSeedAndDepth, enterFloor_incrementsDepth_usesNextSeed_andMovesHeroToNewStart; TurnProcessorTest.descend_offStairs_isRejected_withoutTransition, descend_onStairs_callsTransitionAndSkipsEnemyTurns; RunIntegrationTest.run_canBeCompletedByCommands_andReplaysDeterministically | Авто: unit + интеграционный прогон 3 этажей |
| FR-DNG-05 | DungeonGeneratorPropertyTest.roomCount_isMinOfEightPlusDepthAndSixteen, rooms_areSizedWithinLimitsAndStayInsideBorderWithoutOverlap; DungeonGeneratorTest.roomCountGrowsWithDepth_butIsCapped | Авто: property 1000 + seed sweep |
| FR-TRN-01 | TurnProcessorTest.enemyTurns_runInAscendingIdOrder, invalidMove_doesNotGiveAdjacentEnemiesATurn, heroDeath_endsRun_andLaterEnemiesDoNotAct, finishedRun_rejectsEveryCommandWithoutChangingState; RunIntegrationTest.run_canBeCompletedByCommands_andReplaysDeterministically | Авто: unit + интеграционный прогон |
| FR-TRN-02 | TurnProcessorTest.moveToFreeCell_movesHeroAndConsumesTurn, movingOntoGold_picksItUpAutomatically, wait_consumesTurn_withoutEvents; CommandTest; DirectionTest | Авто: unit |
| FR-TRN-03 | TurnProcessorTest.moveIntoEnemy_attacksWithoutMoving_andThenEnemyRetaliates, attackThatKillsEnemy_emitsDied_removesEnemy_andSkipsItsTurn, damage_hasMinimumOne_evenAgainstHighDefence | Авто: unit |
| Инварианты состояния (9.3, I1–I8) | InvariantsTest (все инварианты и границы), RunIntegrationTest (check после каждой команды), RunFactoryTest (check после входа на этаж) | Авто |
| FR-HUB-01, FR-HUB-06, FR-HUB-07 | TmxMapParserTest, HubMapValidatorTest | Авто (логика карты); экран — этап 9 |
| FR-DLG-05 | DialogueValidatorTest | Авто (структура); контентные тесты на assets — этап 8 |
| FR-HRS-02 | MetaProgressTest.deposit_* | Авто, есть в каркасе |
| FR-HRS-03 | HeirGeneratorTest | Авто, есть в каркасе |
| FR-MET-01, FR-MET-02 | MetaProgressTest.purchase_*, costs_growLinearlyWithLevel | Авто, есть в каркасе |
| Автомат состояний (4.4) | GameFlowTest | Авто, есть в каркасе |
| NFR-01 (детерминизм) | GameRandomTest, DeterminismGuardTest, RunStateHashTest, RunIntegrationTest | Авто, есть в каркасе и на этапе 2 |
| Остальные FR | — | Появятся на этапах 3–10 |
