package org.optaplanner.core.impl.testdata.domain.list.pinned.unassigned;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.entity.PlanningPinToIndex;
import org.optaplanner.core.api.domain.variable.PlanningListVariable;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;

@PlanningEntity
public class TestdataPinnedUnassignedValuesListEntity extends TestdataObject {

    public static EntityDescriptor<TestdataPinnedUnassignedValuesListSolution> buildEntityDescriptor() {
        return TestdataPinnedUnassignedValuesListSolution.buildSolutionDescriptor()
                .findEntityDescriptorOrFail(TestdataPinnedUnassignedValuesListEntity.class);
    }

    public static ListVariableDescriptor<TestdataPinnedUnassignedValuesListSolution>
            buildVariableDescriptorForValueList() {
        return (ListVariableDescriptor<TestdataPinnedUnassignedValuesListSolution>) buildEntityDescriptor()
                .getGenuineVariableDescriptor("valueList");
    }

    private List<TestdataPinnedUnassignedValuesListValue> valueList;
    @PlanningPinToIndex
    private int planningPinToIndex = 0;

    public TestdataPinnedUnassignedValuesListEntity() {
    }

    public TestdataPinnedUnassignedValuesListEntity(String code,
            List<TestdataPinnedUnassignedValuesListValue> valueList) {
        super(code);
        this.valueList = valueList;
    }

    public TestdataPinnedUnassignedValuesListEntity(String code,
            TestdataPinnedUnassignedValuesListValue... values) {
        this(code, new ArrayList<>(Arrays.asList(values)));
    }

    @PlanningListVariable(allowsUnassignedValues = true, valueRangeProviderRefs = "valueRange")
    public List<TestdataPinnedUnassignedValuesListValue> getValueList() {
        return valueList;
    }

    public void setValueList(List<TestdataPinnedUnassignedValuesListValue> valueList) {
        this.valueList = valueList;
    }

    public int getPlanningPinToIndex() {
        return planningPinToIndex;
    }

    public void setPlanningPinToIndex(int planningPinToIndex) {
        this.planningPinToIndex = planningPinToIndex;
    }

}
