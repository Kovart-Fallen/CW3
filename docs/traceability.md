# Трассируемость требований

Обновляется на каждом этапе. «Авто» — автоматические тесты, «Ручн.» — тест-кейсы из docs/test-cases.md.

| Требование | Тесты | Состояние |
|------------|-------|-----------|
| FR-DNG-01, FR-DNG-02 | DungeonGeneratorPropertyTest.sameSeedAndParams_giveIdenticalLevel, rooms_areSizedWithinLimitsAndStayInsideBorderWithoutOverlap; DungeonGeneratorTest.sameSeed_givesIdenticalLevel, differentSeeds_giveDifferentLevels | Авто: property 1000 + seed sweep |
| FR-DNG-03 | DungeonGeneratorPropertyTest.everyWalkableTileIsReachable_andStairsIsSingleAndDistinctFromStart, outerBorder_isAlwaysWall; DungeonGeneratorTest.allWalkableTilesAreConnectedToStart, startAndStairsAreDistinctWalkableTiles_andStairsIsUnique, outerBorderIsAlwaysWall | Авто: property 1000 + seed sweep |
| FR-DNG-04 | — | Этап 2 (движок забега, Descend) |
| FR-DNG-05 | DungeonGeneratorPropertyTest.roomCount_isMinOfEightPlusDepthAndSixteen, rooms_areSizedWithinLimitsAndStayInsideBorderWithoutOverlap; DungeonGeneratorTest.roomCountGrowsWithDepth_butIsCapped | Авто: property 1000 + seed sweep |
| FR-HUB-01, FR-HUB-06, FR-HUB-07 | TmxMapParserTest, HubMapValidatorTest | Авто (логика карты); экран — этап 9 |
| FR-DLG-05 | DialogueValidatorTest | Авто (структура); контентные тесты на assets — этап 8 |
| FR-HRS-02 | MetaProgressTest.deposit_* | Авто, есть в каркасе |
| FR-HRS-03 | HeirGeneratorTest | Авто, есть в каркасе |
| FR-MET-01, FR-MET-02 | MetaProgressTest.purchase_*, costs_growLinearlyWithLevel | Авто, есть в каркасе |
| Автомат состояний (4.4) | GameFlowTest | Авто, есть в каркасе |
| NFR-01 (детерминизм) | GameRandomTest, DeterminismGuardTest | Авто, есть в каркасе |
| Остальные FR | — | Появятся на этапах 2–10 |
