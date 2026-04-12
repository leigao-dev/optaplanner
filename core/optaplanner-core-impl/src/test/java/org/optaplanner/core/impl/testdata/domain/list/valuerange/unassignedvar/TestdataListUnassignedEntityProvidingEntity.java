package org.optaplanner.core.impl.testdata.domain.list.valuerange.unassignedvar;

import java.util.ArrayList;
import java.util.List;

import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.valuerange.ValueRangeProvider;
import org.optaplanner.core.api.domain.variable.PlanningListVariable;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;
import org.optaplanner.core.impl.testdata.domain.TestdataValue;

@PlanningEntity
public class TestdataListUnassignedEntityProvidingEntity extends TestdataObject {

    public static EntityDescriptor<TestdataListUnassignedEntityProvidingSolution> buildEntityDescriptor() {
        return TestdataListUnassignedEntityProvidingSolution.buildSolutionDescriptor()
                .findEntityDescriptorOrFail(TestdataListUnassignedEntityProvidingEntity.class);
    }

    public static ListVariableDescriptor<TestdataListUnassignedEntityProvidingSolution> buildVariableDescriptorForValueList() {
        return (ListVariableDescriptor<TestdataListUnassignedEntityProvidingSolution>) buildEntityDescriptor()
                .getGenuineVariableDescriptor("valueList");
    }

    @ValueRangeProvider(id = "valueRange")
    private final List<TestdataValue> valueRange;
    @PlanningListVariable(valueRangeProviderRefs = "valueRange", allowsUnassignedValues = true)
    private List<TestdataValue> valueList;

    public TestdataListUnassignedEntityProvidingEntity() {
        valueRange = new ArrayList<>();
        valueList = new ArrayList<>();
    }

    public TestdataListUnassignedEntityProvidingEntity(String code, List<TestdataValue> valueRange) {
        this(code, valueRange, new ArrayList<>());
    }

    public TestdataListUnassignedEntityProvidingEntity(String code, List<TestdataValue> valueRange,
            List<TestdataValue> valueList) {
        super(code);
        this.valueRange = new ArrayList<>(valueRange);
        this.valueList = new ArrayList<>(valueList);
    }

    public List<TestdataValue> getValueRange() {
        return valueRange;
    }

    public List<TestdataValue> getValueList() {
        return valueList;
    }

    public void setValueList(List<TestdataValue> valueList) {
        this.valueList = new ArrayList<>(valueList);
    }
}
