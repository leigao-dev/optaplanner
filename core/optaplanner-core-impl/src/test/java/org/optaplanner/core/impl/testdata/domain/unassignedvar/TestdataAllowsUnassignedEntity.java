package org.optaplanner.core.impl.testdata.domain.unassignedvar;

import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.variable.PlanningVariable;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.GenuineVariableDescriptor;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;
import org.optaplanner.core.impl.testdata.domain.TestdataValue;

@PlanningEntity
public class TestdataAllowsUnassignedEntity extends TestdataObject {

    public static EntityDescriptor<TestdataAllowsUnassignedSolution> buildEntityDescriptor() {
        return TestdataAllowsUnassignedSolution.buildSolutionDescriptor()
                .findEntityDescriptorOrFail(TestdataAllowsUnassignedEntity.class);
    }

    public static GenuineVariableDescriptor<TestdataAllowsUnassignedSolution> buildVariableDescriptorForValue() {
        return buildEntityDescriptor().getGenuineVariableDescriptor("value");
    }

    private TestdataValue value;

    public TestdataAllowsUnassignedEntity() {
    }

    public TestdataAllowsUnassignedEntity(String code) {
        super(code);
    }

    public TestdataAllowsUnassignedEntity(String code, TestdataValue value) {
        this(code);
        this.value = value;
    }

    @PlanningVariable(valueRangeProviderRefs = "valueRange", allowsUnassigned = true)
    public TestdataValue getValue() {
        return value;
    }

    public void setValue(TestdataValue value) {
        this.value = value;
    }

    // ************************************************************************
    // Complex methods
    // ************************************************************************

}
