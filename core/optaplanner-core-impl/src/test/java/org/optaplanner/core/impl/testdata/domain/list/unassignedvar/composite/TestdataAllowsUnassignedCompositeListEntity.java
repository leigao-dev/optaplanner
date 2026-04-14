package org.optaplanner.core.impl.testdata.domain.list.unassignedvar.composite;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.variable.PlanningListVariable;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListValue;

@PlanningEntity
public class TestdataAllowsUnassignedCompositeListEntity extends TestdataObject {

    public static EntityDescriptor<TestdataAllowsUnassignedCompositeListSolution> buildEntityDescriptor() {
        return TestdataAllowsUnassignedCompositeListSolution.buildSolutionDescriptor()
                .findEntityDescriptorOrFail(TestdataAllowsUnassignedCompositeListEntity.class);
    }

    public static ListVariableDescriptor<TestdataAllowsUnassignedCompositeListSolution> buildVariableDescriptorForValueList() {
        return (ListVariableDescriptor<TestdataAllowsUnassignedCompositeListSolution>) buildEntityDescriptor()
                .getGenuineVariableDescriptor("valueList");
    }

    @PlanningListVariable(valueRangeProviderRefs = { "valueRange1", "valueRange2" }, allowsUnassignedValues = true)
    private List<TestdataListValue> valueList;

    public TestdataAllowsUnassignedCompositeListEntity() {
        // Required for cloning
    }

    public TestdataAllowsUnassignedCompositeListEntity(String code, List<TestdataListValue> valueList) {
        super(code);
        this.valueList = valueList;
    }

    public TestdataAllowsUnassignedCompositeListEntity(String code, TestdataListValue... values) {
        this(code, new ArrayList<>(Arrays.asList(values)));
    }

    public List<TestdataListValue> getValueList() {
        return valueList;
    }

    public void setValueList(List<TestdataListValue> valueList) {
        this.valueList = valueList;
    }
}
