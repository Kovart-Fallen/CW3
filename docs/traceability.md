# Трассируемость требований

Обновляется на каждом этапе. «Авто» — автоматические тесты, «Ручн.» — тест-кейсы из docs/test-cases.md.

| Требование | Тесты | Состояние |
|------------|-------|-----------|
| FR-DNG-01, FR-DNG-02 | DungeonGeneratorTest.sameSeed_givesIdenticalLevel, differentSeeds_giveDifferentLevels | Авто, есть в каркасе |
| FR-DNG-03 | DungeonGeneratorTest (комнаты, связность, старт/лестница, рамка) | Авто, есть в каркасе |
| FR-DNG-05 | DungeonGeneratorTest.roomCountGrowsWithDepth_butIsCapped | Авто, есть в каркасе |
| FR-HUB-01, FR-HUB-06, FR-HUB-07 | TmxMapParserTest, HubMapValidatorTest | Авто (логика карты); экран — этап 9 |
| FR-DLG-05 | DialogueValidatorTest | Авто (структура); контентные тесты на assets — этап 8 |
| FR-HRS-02 | MetaProgressTest.deposit_* | Авто, есть в каркасе |
| FR-HRS-03 | HeirGeneratorTest | Авто, есть в каркасе |
| FR-MET-01, FR-MET-02 | MetaProgressTest.purchase_*, costs_growLinearlyWithLevel | Авто, есть в каркасе |
| Автомат состояний (4.4) | GameFlowTest | Авто, есть в каркасе |
| NFR-01 (детерминизм) | GameRandomTest, DeterminismGuardTest | Авто, есть в каркасе |
| Остальные FR | — | Появятся на этапах 2–10 |
