package org.optaplanner.core.impl.testdata.domain.list.unassignedvar;

import org.optaplanner.core.api.score.buildin.simple.SimpleScore;
import org.optaplanner.core.api.score.calculator.EasyScoreCalculator;

public final class TestdataAllowsUnassignedValuesListEasyScoreCalculator
        implements EasyScoreCalculator<TestdataAllowsUnassignedValuesListSolution, SimpleScore> {

    @Override
    public SimpleScore calculateScore(TestdataAllowsUnassignedValuesListSolution solution) {
        int i = 0;
        for (TestdataAllowsUnassignedValuesListEntity entity : solution.getEntityList()) {
            i += entity.getValueList().size();
        }
        return SimpleScore.of(-i);
    }
}
