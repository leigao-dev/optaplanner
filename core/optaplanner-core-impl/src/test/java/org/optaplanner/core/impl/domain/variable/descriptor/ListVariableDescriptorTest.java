package org.optaplanner.core.impl.domain.variable.descriptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListEntity;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListSolution;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListValue;
import org.optaplanner.core.impl.testdata.domain.list.pinned.TestdataPinnedListValue;
import org.optaplanner.core.impl.testdata.domain.list.pinned.TestdataPinnedWithIndexListEntity;
import org.optaplanner.core.impl.testdata.domain.list.pinned.TestdataPinnedWithIndexListSolution;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.TestdataListEntityProvidingSolution;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.TestdataListEntityWithArrayValueRange;

class ListVariableDescriptorTest {

    @Test
    void elementType() {
        assertThat(TestdataListEntity.buildVariableDescriptorForValueList().getElementType())
                .isEqualTo(TestdataListValue.class);
    }

    @Test
    void acceptsValueType() {
        ListVariableDescriptor<TestdataListSolution> listVariableDescriptor =
                TestdataListEntity.buildVariableDescriptorForValueList();

        assertThat(listVariableDescriptor.acceptsValueType(TestdataListValue.class)).isTrue();
        assertThat(listVariableDescriptor.acceptsValueType(List.class)).isFalse();
    }

    @Test
    void buildDescriptorWithArrayValueRange() {
        assertThatCode(TestdataListEntityWithArrayValueRange::buildVariableDescriptorForValueList)
                .doesNotThrowAnyException();
    }

    @Test
    void requiresEntityIndependentValueRange() {
        assertThatIllegalArgumentException()
                .isThrownBy(TestdataListEntityProvidingSolution::buildSolutionDescriptor)
                .withMessageContaining("is not supported with a list variable");
    }

    @Test
    void isElementPinned_noPinning_returnsFalse() {
        ListVariableDescriptor<TestdataPinnedWithIndexListSolution> variableDescriptor =
                TestdataPinnedWithIndexListEntity.buildVariableDescriptorForValueList();

        TestdataPinnedListValue v1 = new TestdataPinnedListValue("1");
        TestdataPinnedWithIndexListEntity entity = new TestdataPinnedWithIndexListEntity("A", v1);

        // No @PlanningPin and pinToIndex=0 means no pinning
        assertThat(variableDescriptor.isElementPinned(null, entity, 0)).isFalse();
        assertThat(variableDescriptor.isElementPinned(null, entity, 1)).isFalse();
    }

    @Test
    void isElementPinned_pinToIndex_returnsCorrect() {
        ListVariableDescriptor<TestdataPinnedWithIndexListSolution> variableDescriptor =
                TestdataPinnedWithIndexListEntity.buildVariableDescriptorForValueList();

        TestdataPinnedListValue v1 = new TestdataPinnedListValue("1");
        TestdataPinnedListValue v2 = new TestdataPinnedListValue("2");
        TestdataPinnedWithIndexListEntity entity = new TestdataPinnedWithIndexListEntity("A", v1, v2);
        entity.setPinToIndex(1);

        // Index 0 is pinned (before pinToIndex=1), index 1 is not
        assertThat(variableDescriptor.isElementPinned(null, entity, 0)).isTrue();
        assertThat(variableDescriptor.isElementPinned(null, entity, 1)).isFalse();
        assertThat(variableDescriptor.isElementPinned(null, entity, 2)).isFalse();
    }

    @Test
    void isElementPinned_planningPin_overridesPinToIndex() {
        ListVariableDescriptor<TestdataPinnedWithIndexListSolution> variableDescriptor =
                TestdataPinnedWithIndexListEntity.buildVariableDescriptorForValueList();

        TestdataPinnedListValue v1 = new TestdataPinnedListValue("1");
        TestdataPinnedListValue v2 = new TestdataPinnedListValue("2");
        TestdataPinnedWithIndexListEntity entity = new TestdataPinnedWithIndexListEntity("A", v1, v2);
        entity.setPinned(true);
        entity.setPinToIndex(1);

        // @PlanningPin=true overrides @PlanningPinToIndex, entire list is pinned
        assertThat(variableDescriptor.isElementPinned(null, entity, 0)).isTrue();
        assertThat(variableDescriptor.isElementPinned(null, entity, 1)).isTrue();
        assertThat(variableDescriptor.isElementPinned(null, entity, 2)).isTrue();
    }

    @Test
    void getFirstUnpinnedIndex_noPinning_returnsZero() {
        ListVariableDescriptor<TestdataPinnedWithIndexListSolution> variableDescriptor =
                TestdataPinnedWithIndexListEntity.buildVariableDescriptorForValueList();

        TestdataPinnedWithIndexListEntity entity = new TestdataPinnedWithIndexListEntity("A");

        assertThat(variableDescriptor.getFirstUnpinnedIndex(entity)).isEqualTo(0);
    }

    @Test
    void getFirstUnpinnedIndex_pinToIndex_returnsCorrect() {
        ListVariableDescriptor<TestdataPinnedWithIndexListSolution> variableDescriptor =
                TestdataPinnedWithIndexListEntity.buildVariableDescriptorForValueList();

        TestdataPinnedWithIndexListEntity entity = new TestdataPinnedWithIndexListEntity("A");
        entity.setPinToIndex(3);

        assertThat(variableDescriptor.getFirstUnpinnedIndex(entity)).isEqualTo(3);
    }
}
