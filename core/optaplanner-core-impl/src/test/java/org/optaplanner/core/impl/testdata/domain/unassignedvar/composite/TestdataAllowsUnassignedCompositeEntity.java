package org.optaplanner.core.impl.testdata.domain.unassignedvar.composite;

import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.variable.PlanningVariable;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.GenuineVariableDescriptor;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;
import org.optaplanner.core.impl.testdata.domain.TestdataValue;

@PlanningEntity
public class TestdataAllowsUnassignedCompositeEntity extends TestdataObject {

    public static EntityDescriptor<TestdataAllowsUnassignedCompositeSolution> buildEntityDescriptor() {
        return TestdataAllowsUnassignedCompositeSolution.buildSolutionDescriptor()
                .findEntityDescriptorOrFail(TestdataAllowsUnassignedCompositeEntity.class);
    }

    public static GenuineVariableDescriptor<TestdataAllowsUnassignedCompositeSolution> buildVariableDescriptorForValue() {
        return buildEntityDescriptor().getGenuineVariableDescriptor("value");
    }

    private TestdataValue value;

    public TestdataAllowsUnassignedCompositeEntity() {
        // Required for cloning
    }

    public TestdataAllowsUnassignedCompositeEntity(String code) {
        super(code);
    }

    public TestdataAllowsUnassignedCompositeEntity(String code, TestdataValue value) {
        this(code);
        this.value = value;
    }

    @PlanningVariable(valueRangeProviderRefs = { "valueRange1", "valueRange2" }, allowsUnassigned = true)
    public TestdataValue getValue() {
        return value;
    }

    public void setValue(TestdataValue value) {
        this.value = value;
    }

}
