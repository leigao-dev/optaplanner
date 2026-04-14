package org.optaplanner.core.impl.testdata.domain.list.unassignedvar;

import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.variable.IndexShadowVariable;
import org.optaplanner.core.api.domain.variable.InverseRelationShadowVariable;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;

@PlanningEntity
public class TestdataAllowsUnassignedValuesListValue extends TestdataObject {

    public static EntityDescriptor<TestdataAllowsUnassignedValuesListSolution> buildEntityDescriptor() {
        return TestdataAllowsUnassignedValuesListSolution.buildSolutionDescriptor()
                .findEntityDescriptorOrFail(TestdataAllowsUnassignedValuesListValue.class);
    }

    private TestdataAllowsUnassignedValuesListEntity entity;
    private Integer index;

    public TestdataAllowsUnassignedValuesListValue() {
    }

    public TestdataAllowsUnassignedValuesListValue(String code) {
        super(code);
    }

    @InverseRelationShadowVariable(sourceVariableName = "valueList")
    public TestdataAllowsUnassignedValuesListEntity getEntity() {
        return entity;
    }

    public void setEntity(TestdataAllowsUnassignedValuesListEntity entity) {
        this.entity = entity;
    }

    @IndexShadowVariable(sourceVariableName = "valueList")
    public Integer getIndex() {
        return index;
    }

    public void setIndex(Integer index) {
        this.index = index;
    }
}
