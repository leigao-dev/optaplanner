package org.optaplanner.core.impl.heuristic.selector.move.generic.list;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListEntity;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListSolution;
import org.optaplanner.core.impl.testdata.domain.list.pinned.TestdataPinnedWithIndexListEntity;
import org.optaplanner.core.impl.testdata.domain.list.pinned.TestdataPinnedWithIndexListSolution;

class ListChangeMoveSelectorPinningTest {

    @Test
    void supportsPinning_pinToIndex_returnsTrue() {
        ListVariableDescriptor<TestdataPinnedWithIndexListSolution> listVariableDescriptor =
                TestdataPinnedWithIndexListEntity.buildVariableDescriptorForValueList();

        assertThat(listVariableDescriptor.supportsPinning()).isTrue();
    }

    @Test
    void supportsPinning_noPinning_returnsFalse() {
        ListVariableDescriptor<TestdataListSolution> listVariableDescriptor =
                TestdataListEntity.buildVariableDescriptorForValueList();

        assertThat(listVariableDescriptor.supportsPinning()).isFalse();
    }
}
