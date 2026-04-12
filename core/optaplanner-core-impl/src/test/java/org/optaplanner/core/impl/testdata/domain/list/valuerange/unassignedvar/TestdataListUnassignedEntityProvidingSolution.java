package org.optaplanner.core.impl.testdata.domain.list.valuerange.unassignedvar;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.optaplanner.core.api.domain.solution.PlanningEntityCollectionProperty;
import org.optaplanner.core.api.domain.solution.PlanningScore;
import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.domain.solution.ProblemFactCollectionProperty;
import org.optaplanner.core.api.score.buildin.simple.SimpleScore;
import org.optaplanner.core.impl.domain.solution.descriptor.SolutionDescriptor;
import org.optaplanner.core.impl.testdata.domain.TestdataValue;

@PlanningSolution
public class TestdataListUnassignedEntityProvidingSolution {

    public static SolutionDescriptor<TestdataListUnassignedEntityProvidingSolution> buildSolutionDescriptor() {
        return SolutionDescriptor.buildSolutionDescriptor(
                TestdataListUnassignedEntityProvidingSolution.class,
                TestdataListUnassignedEntityProvidingEntity.class);
    }

    private List<TestdataListUnassignedEntityProvidingEntity> entityList;
    private SimpleScore score;

    @PlanningEntityCollectionProperty
    public List<TestdataListUnassignedEntityProvidingEntity> getEntityList() {
        return entityList;
    }

    public void setEntityList(List<TestdataListUnassignedEntityProvidingEntity> entityList) {
        this.entityList = entityList;
    }

    /**
     * Aggregates all distinct values from entity-provided value ranges.
     * This is needed because there is no global value list when entities provide their own ranges.
     */
    @ProblemFactCollectionProperty
    public List<TestdataValue> getValueList() {
        if (entityList == null) {
            return new ArrayList<>();
        }
        return entityList.stream()
                .flatMap(entity -> entity.getValueRange().stream())
                .distinct()
                .collect(Collectors.toList());
    }

    @PlanningScore
    public SimpleScore getScore() {
        return score;
    }

    public void setScore(SimpleScore score) {
        this.score = score;
    }
}
