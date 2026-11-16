package com.heirs.core.session;

import com.heirs.core.engine.RunState;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.MetaProgress;

/**
 * Источник состояния нового забега. В рабочей игре — {@code RunFactory}; интерфейс позволяет
 * тестам подставлять детерминированное состояние без графики и без зависимости от генератора.
 */
@FunctionalInterface
public interface RunStarter {

    /** Создаёт забег для seed, наследника и текущего мета-прогресса. */
    RunState start(long runSeed, Heir heir, MetaProgress meta);
}
