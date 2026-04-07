package org.optaplanner.core.impl.testdata.domain.list.pinned;

import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.variable.IndexShadowVariable;
import org.optaplanner.core.api.domain.variable.InverseRelationShadowVariable;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;

@PlanningEntity
public class TestdataPinnedListValue extends TestdataObject {

    @InverseRelationShadowVariable(sourceVariableName = "valueList")
    private TestdataPinnedWithIndexListEntity entity;

    @IndexShadowVariable(sourceVariableName = "valueList")
    private Integer index;

    public TestdataPinnedListValue() {
    }

    public TestdataPinnedListValue(String code) {
        super(code);
    }

    public TestdataPinnedWithIndexListEntity getEntity() {
        return entity;
    }

    public void setEntity(TestdataPinnedWithIndexListEntity entity) {
        this.entity = entity;
    }

    public Integer getIndex() {
        return index;
    }

    public void setIndex(Integer index) {
        this.index = index;
    }
}
