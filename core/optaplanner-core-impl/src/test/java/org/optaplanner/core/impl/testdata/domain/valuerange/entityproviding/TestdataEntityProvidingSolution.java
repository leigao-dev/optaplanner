package org.optaplanner.core.impl.testdata.domain.valuerange.entityproviding;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.optaplanner.core.api.domain.solution.PlanningEntityCollectionProperty;
import org.optaplanner.core.api.domain.solution.PlanningScore;
import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.domain.solution.ProblemFactCollectionProperty;
import org.optaplanner.core.api.score.buildin.simple.SimpleScore;
import org.optaplanner.core.impl.domain.solution.descriptor.SolutionDescriptor;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;
import org.optaplanner.core.impl.testdata.domain.TestdataValue;

@PlanningSolution
public class TestdataEntityProvidingSolution extends TestdataObject {

    public static SolutionDescriptor<TestdataEntityProvidingSolution> buildSolutionDescriptor() {
        return SolutionDescriptor.buildSolutionDescriptor(TestdataEntityProvidingSolution.class,
                TestdataEntityProvidingEntity.class);
    }

    private List<TestdataEntityProvidingEntity> entityList;

    private SimpleScore score;

    public TestdataEntityProvidingSolution() {
    }

    public TestdataEntityProvidingSolution(String code) {
        super(code);
    }

    public static TestdataEntityProvidingSolution generateSolution() {
        var solution = new TestdataEntityProvidingSolution();
        var value1 = new TestdataValue("v1");
        var value2 = new TestdataValue("v2");
        var value3 = new TestdataValue("v3");
        var entity1 = new TestdataEntityProvidingEntity("e1", List.of(value1, value2), value1);
        var entity2 = new TestdataEntityProvidingEntity("e2", List.of(value1, value3), value1);
        solution.setEntityList(List.of(entity1, entity2));
        return solution;
    }

    public static TestdataEntityProvidingSolution generateUninitializedSolution(int valueListSize, int entityListSize) {
        var solution = new TestdataEntityProvidingSolution();
        var valueList = new java.util.ArrayList<TestdataValue>(valueListSize);
        for (var i = 0; i < valueListSize; i++) {
            valueList.add(new TestdataValue("Generated Value " + i));
        }
        var entityList = new java.util.ArrayList<TestdataEntityProvidingEntity>(entityListSize);
        var idx = 0;
        for (var i = 0; i < entityListSize; i++) {
            var valueRange = new java.util.ArrayList<TestdataValue>();
            var expectedCount = Math.max(1, valueListSize / entityListSize);
            for (var j = 0; j < expectedCount; j++) {
                if (idx >= valueListSize) {
                    break;
                }
                valueRange.add(valueList.get(idx++));
            }
            var entity = new TestdataEntityProvidingEntity("Generated Entity " + i, valueRange);
            entityList.add(entity);
        }
        solution.setEntityList(entityList);
        return solution;
    }

    @PlanningEntityCollectionProperty
    public List<TestdataEntityProvidingEntity> getEntityList() {
        return entityList;
    }

    public void setEntityList(List<TestdataEntityProvidingEntity> entityList) {
        this.entityList = entityList;
    }

    @PlanningScore
    public SimpleScore getScore() {
        return score;
    }

    public void setScore(SimpleScore score) {
        this.score = score;
    }

    // ************************************************************************
    // Complex methods
    // ************************************************************************

    @ProblemFactCollectionProperty
    public Collection<TestdataValue> getProblemFacts() {
        Set<TestdataValue> valueSet = new HashSet<>();
        for (TestdataEntityProvidingEntity entity : entityList) {
            valueSet.addAll(entity.getValueRange());
        }
        return valueSet;
    }

}
