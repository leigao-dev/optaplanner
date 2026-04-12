package org.optaplanner.core.impl.testdata.domain.list.unassignedvar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.variable.PlanningListVariable;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;

@PlanningEntity
public class TestdataAllowsUnassignedValuesListEntity extends TestdataObject {

    public static EntityDescriptor<TestdataAllowsUnassignedValuesListSolution> buildEntityDescriptor() {
        return TestdataAllowsUnassignedValuesListSolution.buildSolutionDescriptor()
                .findEntityDescriptorOrFail(TestdataAllowsUnassignedValuesListEntity.class);
    }

    public static ListVariableDescriptor<TestdataAllowsUnassignedValuesListSolution> buildVariableDescriptorForValueList() {
        return (ListVariableDescriptor<TestdataAllowsUnassignedValuesListSolution>) buildEntityDescriptor()
                .getGenuineVariableDescriptor("valueList");
    }

    private List<TestdataAllowsUnassignedValuesListValue> valueList = new ArrayList<>();

    public TestdataAllowsUnassignedValuesListEntity() {
    }

    public TestdataAllowsUnassignedValuesListEntity(String code) {
        super(code);
    }

    public TestdataAllowsUnassignedValuesListEntity(String code,
            List<TestdataAllowsUnassignedValuesListValue> valueList) {
        super(code);
        this.valueList = new ArrayList<>(valueList);
    }

    public TestdataAllowsUnassignedValuesListEntity(String code,
            TestdataAllowsUnassignedValuesListValue... values) {
        this(code, new ArrayList<>(Arrays.asList(values)));
    }

    @PlanningListVariable(allowsUnassignedValues = true, valueRangeProviderRefs = "valueRange")
    public List<TestdataAllowsUnassignedValuesListValue> getValueList() {
        return valueList;
    }

    public void setValueList(List<TestdataAllowsUnassignedValuesListValue> valueList) {
        this.valueList = new ArrayList<>(valueList);
    }
}
