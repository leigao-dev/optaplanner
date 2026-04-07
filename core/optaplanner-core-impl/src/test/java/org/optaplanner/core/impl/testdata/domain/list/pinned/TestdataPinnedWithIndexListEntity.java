package org.optaplanner.core.impl.testdata.domain.list.pinned;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.entity.PlanningPin;
import org.optaplanner.core.api.domain.entity.PlanningPinToIndex;
import org.optaplanner.core.api.domain.variable.PlanningListVariable;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;

@PlanningEntity
public class TestdataPinnedWithIndexListEntity extends TestdataObject {

    public static EntityDescriptor<TestdataPinnedWithIndexListSolution> buildEntityDescriptor() {
        return TestdataPinnedWithIndexListSolution.buildSolutionDescriptor()
                .findEntityDescriptorOrFail(TestdataPinnedWithIndexListEntity.class);
    }

    public static ListVariableDescriptor<TestdataPinnedWithIndexListSolution> buildVariableDescriptorForValueList() {
        return (ListVariableDescriptor<TestdataPinnedWithIndexListSolution>) buildEntityDescriptor()
                .getGenuineVariableDescriptor("valueList");
    }

    private List<TestdataPinnedListValue> valueList;

    @PlanningPin
    private boolean pinned;

    @PlanningPinToIndex
    private int pinToIndex;

    public TestdataPinnedWithIndexListEntity() {
    }

    public TestdataPinnedWithIndexListEntity(String code, TestdataPinnedListValue... values) {
        super(code);
        this.valueList = new ArrayList<>(Arrays.asList(values));
    }

    public TestdataPinnedWithIndexListEntity(String code, List<TestdataPinnedListValue> valueList) {
        super(code);
        this.valueList = valueList;
    }

    public static TestdataPinnedWithIndexListEntity createWithValues(String code, TestdataPinnedListValue... values) {
        return new TestdataPinnedWithIndexListEntity(code, values).setUpShadowVariables();
    }

    TestdataPinnedWithIndexListEntity setUpShadowVariables() {
        valueList.forEach(testdataListValue -> {
            testdataListValue.setEntity(this);
            testdataListValue.setIndex(valueList.indexOf(testdataListValue));
        });
        return this;
    }

    @PlanningListVariable(valueRangeProviderRefs = "valueRange")
    public List<TestdataPinnedListValue> getValueList() {
        if (pinned) {
            return Collections.unmodifiableList(valueList);
        }
        return valueList;
    }

    public void setValueList(List<TestdataPinnedListValue> valueList) {
        this.valueList = valueList;
    }

    public boolean isPinned() {
        return pinned;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    public int getPinToIndex() {
        return pinToIndex;
    }

    public void setPinToIndex(int pinToIndex) {
        this.pinToIndex = pinToIndex;
    }
}
