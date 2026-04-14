package org.optaplanner.core.impl.testdata.domain.list.composite;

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
public class TestdataListCompositeEntity extends TestdataObject {

    public static EntityDescriptor<TestdataListCompositeSolution> buildEntityDescriptor() {
        return TestdataListCompositeSolution.buildSolutionDescriptor()
                .findEntityDescriptorOrFail(TestdataListCompositeEntity.class);
    }

    public static ListVariableDescriptor<TestdataListCompositeSolution> buildVariableDescriptorForValueList() {
        return (ListVariableDescriptor<TestdataListCompositeSolution>) buildEntityDescriptor()
                .getGenuineVariableDescriptor("valueList");
    }

    @PlanningListVariable(valueRangeProviderRefs = { "valueRange1", "valueRange2" })
    private List<TestdataListValue> valueList;

    public TestdataListCompositeEntity() {
        // Required for cloning
    }

    public TestdataListCompositeEntity(String code, List<TestdataListValue> valueList) {
        super(code);
        this.valueList = valueList;
    }

    public TestdataListCompositeEntity(String code, TestdataListValue... values) {
        this(code, new ArrayList<>(Arrays.asList(values)));
    }

    public List<TestdataListValue> getValueList() {
        return valueList;
    }

    public void setValueList(List<TestdataListValue> valueList) {
        this.valueList = valueList;
    }
}
