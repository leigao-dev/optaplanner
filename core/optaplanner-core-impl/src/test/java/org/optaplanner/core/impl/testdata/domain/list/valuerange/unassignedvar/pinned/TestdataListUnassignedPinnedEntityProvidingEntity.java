package org.optaplanner.core.impl.testdata.domain.list.valuerange.unassignedvar.pinned;

import java.util.ArrayList;
import java.util.List;

import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.entity.PlanningPin;
import org.optaplanner.core.api.domain.entity.PlanningPinToIndex;
import org.optaplanner.core.api.domain.valuerange.ValueRangeProvider;
import org.optaplanner.core.api.domain.variable.PlanningListVariable;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;
import org.optaplanner.core.impl.testdata.domain.TestdataValue;

@PlanningEntity
public class TestdataListUnassignedPinnedEntityProvidingEntity extends TestdataObject {

    public static EntityDescriptor<TestdataListUnassignedPinnedEntityProvidingSolution> buildEntityDescriptor() {
        return TestdataListUnassignedPinnedEntityProvidingSolution.buildSolutionDescriptor()
                .findEntityDescriptorOrFail(TestdataListUnassignedPinnedEntityProvidingEntity.class);
    }

    public static ListVariableDescriptor<TestdataListUnassignedPinnedEntityProvidingSolution>
            buildVariableDescriptorForValueList() {
        return (ListVariableDescriptor<TestdataListUnassignedPinnedEntityProvidingSolution>) buildEntityDescriptor()
                .getGenuineVariableDescriptor("valueList");
    }

    @ValueRangeProvider(id = "valueRange")
    private final List<TestdataValue> valueRange;
    @PlanningListVariable(valueRangeProviderRefs = "valueRange", allowsUnassignedValues = true)
    private List<TestdataValue> valueList;
    @PlanningPin
    private boolean pinned;
    @PlanningPinToIndex
    private int pinIndex;

    public TestdataListUnassignedPinnedEntityProvidingEntity() {
        // Required for cloning
        valueRange = new ArrayList<>();
        valueList = new ArrayList<>();
    }

    public TestdataListUnassignedPinnedEntityProvidingEntity(String code, List<TestdataValue> valueRange) {
        super(code);
        this.valueRange = new ArrayList<>(valueRange);
        valueList = new ArrayList<>();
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

    public boolean isPinned() {
        return pinned;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    public int getPinIndex() {
        return pinIndex;
    }

    public void setPinIndex(int pinIndex) {
        this.pinIndex = pinIndex;
    }
}
