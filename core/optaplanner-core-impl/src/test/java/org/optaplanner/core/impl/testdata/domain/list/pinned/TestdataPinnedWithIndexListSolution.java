package org.optaplanner.core.impl.testdata.domain.list.pinned;

import java.util.List;

import org.optaplanner.core.api.domain.solution.PlanningEntityCollectionProperty;
import org.optaplanner.core.api.domain.solution.PlanningScore;
import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.domain.solution.ProblemFactCollectionProperty;
import org.optaplanner.core.api.domain.valuerange.ValueRangeProvider;
import org.optaplanner.core.api.score.buildin.simple.SimpleScore;
import org.optaplanner.core.impl.domain.solution.descriptor.SolutionDescriptor;

@PlanningSolution
public class TestdataPinnedWithIndexListSolution {

    private static SolutionDescriptor<TestdataPinnedWithIndexListSolution> solutionDescriptor;

    public static synchronized SolutionDescriptor<TestdataPinnedWithIndexListSolution> buildSolutionDescriptor() {
        if (solutionDescriptor == null) {
            solutionDescriptor = SolutionDescriptor.buildSolutionDescriptor(
                    TestdataPinnedWithIndexListSolution.class,
                    TestdataPinnedWithIndexListEntity.class,
                    TestdataPinnedListValue.class);
        }
        return solutionDescriptor;
    }

    @ValueRangeProvider(id = "valueRange")
    @ProblemFactCollectionProperty
    private List<TestdataPinnedListValue> valueList;

    @PlanningEntityCollectionProperty
    private List<TestdataPinnedWithIndexListEntity> entityList;

    @PlanningScore
    private SimpleScore score;

    public TestdataPinnedWithIndexListSolution() {
    }

    public List<TestdataPinnedListValue> getValueList() {
        return valueList;
    }

    public void setValueList(List<TestdataPinnedListValue> valueList) {
        this.valueList = valueList;
    }

    public List<TestdataPinnedWithIndexListEntity> getEntityList() {
        return entityList;
    }

    public void setEntityList(List<TestdataPinnedWithIndexListEntity> entityList) {
        this.entityList = entityList;
    }

    public SimpleScore getScore() {
        return score;
    }

    public void setScore(SimpleScore score) {
        this.score = score;
    }
}
