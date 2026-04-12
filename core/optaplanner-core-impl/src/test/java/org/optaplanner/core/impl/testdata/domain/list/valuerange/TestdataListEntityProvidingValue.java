package org.optaplanner.core.impl.testdata.domain.list.valuerange;

import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.variable.IndexShadowVariable;
import org.optaplanner.core.api.domain.variable.InverseRelationShadowVariable;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;

@PlanningEntity
public class TestdataListEntityProvidingValue extends TestdataObject {

    @InverseRelationShadowVariable(sourceVariableName = "valueList")
    private TestdataListEntityProvidingEntity entity;
    @IndexShadowVariable(sourceVariableName = "valueList")
    private Integer index;

    public TestdataListEntityProvidingValue() {
    }

    public TestdataListEntityProvidingValue(String code) {
        super(code);
    }

    public TestdataListEntityProvidingEntity getEntity() {
        return entity;
    }

    public void setEntity(TestdataListEntityProvidingEntity entity) {
        this.entity = entity;
    }

    public Integer getIndex() {
        return index;
    }

    public void setIndex(Integer index) {
        this.index = index;
    }
}
