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

    public static TestdataListUnassignedEntityProvidingSolution generateSolution(int valueListSize, int entityListSize) {
        var solution = new TestdataListUnassignedEntityProvidingSolution();
        var valueList = new ArrayList<TestdataValue>(valueListSize);
        for (var i = 0; i < valueListSize; i++) {
            var value = new TestdataValue("Generated Value " + i);
            valueList.add(value);
        }
        var entityList = new ArrayList<TestdataListUnassignedEntityProvidingEntity>(entityListSize);
        var idx = 0;
        for (var i = 0; i < entityListSize; i++) {
            var expectedCount = Math.max(1, valueListSize / entityListSize);
            var valueRange = new ArrayList<TestdataValue>();
            for (var j = 0; j < expectedCount; j++) {
                if (idx >= valueListSize) {
                    break;
                }
                valueRange.add(valueList.get(idx++));
            }
            var entity = new TestdataListUnassignedEntityProvidingEntity("Generated Entity " + i, valueRange);
            entityList.add(entity);
        }
        solution.setEntityList(entityList);
        return solution;
    }

    public static TestdataListUnassignedEntityProvidingSolution generateSolution() {
        var solution = new TestdataListUnassignedEntityProvidingSolution();
        var value1 = new TestdataValue("v1");
        var value2 = new TestdataValue("v2");
        var value3 = new TestdataValue("v3");
        var entity1 = new TestdataListUnassignedEntityProvidingEntity("e1", List.of(value1, value2));
        var entity2 = new TestdataListUnassignedEntityProvidingEntity("e2", List.of(value1, value3));
        solution.setEntityList(List.of(entity1, entity2));
        return solution;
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
