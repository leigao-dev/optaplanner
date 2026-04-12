package org.optaplanner.core.impl.testdata.domain.list;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils;
import org.optaplanner.core.impl.heuristic.selector.common.iterator.UpcomingSelectionIterator;
import org.optaplanner.core.impl.heuristic.selector.entity.EntitySelector;
import org.optaplanner.core.impl.heuristic.selector.list.DestinationSelector;
import org.optaplanner.core.impl.heuristic.selector.list.ElementRef;
import org.optaplanner.core.impl.heuristic.selector.value.EntityIndependentValueSelector;
import org.optaplanner.core.impl.heuristic.selector.value.FromEntityPropertyValueSelector;
import org.optaplanner.core.impl.heuristic.selector.value.decorator.IterableFromEntityPropertyValueSelector;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;
import org.optaplanner.core.impl.testdata.domain.list.pinned.unassigned.TestdataPinnedUnassignedValuesListEntity;
import org.optaplanner.core.impl.testdata.domain.list.pinned.unassigned.TestdataPinnedUnassignedValuesListSolution;
import org.optaplanner.core.impl.testdata.domain.list.unassignedvar.TestdataAllowsUnassignedValuesListEntity;
import org.optaplanner.core.impl.testdata.domain.list.unassignedvar.TestdataAllowsUnassignedValuesListSolution;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.TestdataListEntityProvidingEntity;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.TestdataListEntityProvidingSolution;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.unassignedvar.TestdataListUnassignedEntityProvidingEntity;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.unassignedvar.TestdataListUnassignedEntityProvidingSolution;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.unassignedvar.pinned.TestdataListUnassignedPinnedEntityProvidingEntity;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.unassignedvar.pinned.TestdataListUnassignedPinnedEntityProvidingSolution;

public final class TestdataListUtils {

    private TestdataListUtils() {
    }

    public static int listSize(TestdataListEntity entity) {
        return entity.getValueList().size();
    }

    public static EntitySelector<TestdataListSolution> mockEntitySelector(Object... entities) {
        return SelectorTestUtils.mockEntitySelector(TestdataListEntity.buildEntityDescriptor(), entities);
    }

    public static EntityIndependentValueSelector<TestdataListSolution> mockEntityIndependentValueSelector(
            ListVariableDescriptor<TestdataListSolution> listVariableDescriptor, Object... values) {
        return SelectorTestUtils.mockEntityIndependentValueSelector(listVariableDescriptor, values);
    }

    public static EntityIndependentValueSelector<TestdataListSolution> mockNeverEndingEntityIndependentValueSelector(
            ListVariableDescriptor<TestdataListSolution> listVariableDescriptor, Object... values) {
        EntityIndependentValueSelector<TestdataListSolution> valueSelector = mockEntityIndependentValueSelector(
                listVariableDescriptor, values);
        when(valueSelector.isNeverEnding()).thenReturn(true);
        when(valueSelector.iterator()).thenAnswer(invocation -> cyclicIterator(Arrays.asList(values)));
        return valueSelector;
    }

    public static DestinationSelector<TestdataListSolution> mockNeverEndingDestinationSelector(
            ElementRef... elementRefs) {
        return mockNeverEndingDestinationSelector(elementRefs.length, elementRefs);
    }

    public static DestinationSelector<TestdataListSolution> mockNeverEndingDestinationSelector(long size,
            ElementRef... elementRefs) {
        DestinationSelector<TestdataListSolution> destinationSelector = mock(DestinationSelector.class);
        when(destinationSelector.isCountable()).thenReturn(true);
        when(destinationSelector.isNeverEnding()).thenReturn(true);
        when(destinationSelector.getSize()).thenReturn(size);
        when(destinationSelector.iterator()).thenAnswer(invocation -> cyclicIterator(Arrays.asList(elementRefs)));
        return destinationSelector;
    }

    public static DestinationSelector<TestdataListSolution> mockDestinationSelector(ElementRef... elementRefs) {
        DestinationSelector<TestdataListSolution> destinationSelector = mock(DestinationSelector.class);
        List<ElementRef> refList = Arrays.asList(elementRefs);
        when(destinationSelector.isCountable()).thenReturn(true);
        when(destinationSelector.isNeverEnding()).thenReturn(false);
        when(destinationSelector.getSize()).thenReturn((long) refList.size());
        when(destinationSelector.iterator()).thenAnswer(invocation -> refList.iterator());
        return destinationSelector;
    }

    public static ListVariableDescriptor<TestdataListSolution> getListVariableDescriptor(
            InnerScoreDirector<TestdataListSolution, ?> scoreDirector) {
        return (ListVariableDescriptor<TestdataListSolution>) scoreDirector
                .getSolutionDescriptor()
                .getEntityDescriptorStrict(TestdataListEntity.class)
                .getGenuineVariableDescriptor("valueList");
    }

    public static ListVariableDescriptor<TestdataListEntityProvidingSolution> getEntityRangeListVariableDescriptor(
            InnerScoreDirector<TestdataListEntityProvidingSolution, ?> scoreDirector) {
        return (ListVariableDescriptor<TestdataListEntityProvidingSolution>) scoreDirector
                .getSolutionDescriptor()
                .getEntityDescriptorStrict(TestdataListEntityProvidingEntity.class)
                .getGenuineVariableDescriptor("valueList");
    }

    public static ListVariableDescriptor<TestdataPinnedUnassignedValuesListSolution>
            getPinnedAllowsUnassignedvaluesListVariableDescriptor(
                    InnerScoreDirector<TestdataPinnedUnassignedValuesListSolution, ?> scoreDirector) {
        return (ListVariableDescriptor<TestdataPinnedUnassignedValuesListSolution>) scoreDirector
                .getSolutionDescriptor()
                .getEntityDescriptorStrict(TestdataPinnedUnassignedValuesListEntity.class)
                .getGenuineVariableDescriptor("valueList");
    }

    public static <Solution_> EntityIndependentValueSelector<Solution_> mockIterableValueSelector(
            ListVariableDescriptor<Solution_> listVariableDescriptor, Object... values) {
        return SelectorTestUtils.mockEntityIndependentValueSelector(listVariableDescriptor, values);
    }

    @SuppressWarnings("unchecked")
    public static <Solution_> IterableFromEntityPropertyValueSelector<Solution_>
            mockIterableFromEntityPropertyValueSelector(EntityIndependentValueSelector<Solution_> childValueSelector,
                    boolean randomSelection) {
        FromEntityPropertyValueSelector<Solution_> fromEntityValueSelector = mock(FromEntityPropertyValueSelector.class);
        doReturn(childValueSelector.iterator()).when(fromEntityValueSelector).iterator(any());
        doReturn(childValueSelector.getVariableDescriptor()).when(fromEntityValueSelector).getVariableDescriptor();
        return new IterableFromEntityPropertyValueSelector<>(fromEntityValueSelector, randomSelection);
    }

    public static <Selection_> MockedUpcomingSelectionIterator<Selection_> mockUpcomingSelectionIterator(
            Selection_... values) {
        return new MockedUpcomingSelectionIterator<>(values);
    }

    public static EntitySelector<TestdataAllowsUnassignedValuesListSolution>
            mockAllowsUnassignedValuesEntitySelector(TestdataAllowsUnassignedValuesListEntity... entities) {
        return SelectorTestUtils.mockEntitySelector(TestdataAllowsUnassignedValuesListEntity.buildEntityDescriptor(), entities);
    }

    public static EntitySelector<TestdataListUnassignedEntityProvidingSolution>
            mockUnassignedEntityRangeEntitySelector(TestdataListUnassignedEntityProvidingEntity... entities) {
        return SelectorTestUtils.mockEntitySelector(TestdataListUnassignedEntityProvidingEntity.buildEntityDescriptor(),
                entities);
    }

    public static ListVariableDescriptor<TestdataAllowsUnassignedValuesListSolution>
            getAllowsUnassignedvaluesListVariableDescriptor(
                    InnerScoreDirector<TestdataAllowsUnassignedValuesListSolution, ?> scoreDirector) {
        return (ListVariableDescriptor<TestdataAllowsUnassignedValuesListSolution>) scoreDirector
                .getSolutionDescriptor()
                .getEntityDescriptorStrict(TestdataAllowsUnassignedValuesListEntity.class)
                .getGenuineVariableDescriptor("valueList");
    }

    public static ListVariableDescriptor<TestdataListUnassignedEntityProvidingSolution>
            getAllowsUnassignedvaluesEntityRangeListVariableDescriptor(
                    InnerScoreDirector<TestdataListUnassignedEntityProvidingSolution, ?> scoreDirector) {
        return (ListVariableDescriptor<TestdataListUnassignedEntityProvidingSolution>) scoreDirector
                .getSolutionDescriptor()
                .getEntityDescriptorStrict(TestdataListUnassignedEntityProvidingEntity.class)
                .getGenuineVariableDescriptor("valueList");
    }

    public static ListVariableDescriptor<TestdataListUnassignedPinnedEntityProvidingSolution>
            getUnassignedPinnedEntityRangeListVariableDescriptor(
                    InnerScoreDirector<TestdataListUnassignedPinnedEntityProvidingSolution, ?> scoreDirector) {
        return (ListVariableDescriptor<TestdataListUnassignedPinnedEntityProvidingSolution>) scoreDirector
                .getSolutionDescriptor()
                .getEntityDescriptorStrict(TestdataListUnassignedPinnedEntityProvidingEntity.class)
                .getGenuineVariableDescriptor("valueList");
    }

    public static <Solution_> EntityIndependentValueSelector<Solution_> mockNeverEndingIterableValueSelector(
            ListVariableDescriptor<Solution_> listVariableDescriptor, Object... values) {
        EntityIndependentValueSelector<Solution_> valueSelector = mockIterableValueSelector(listVariableDescriptor, values);
        when(valueSelector.isNeverEnding()).thenReturn(true);
        when(valueSelector.iterator()).thenAnswer(invocation -> cyclicIterator(Arrays.asList(values)));
        return valueSelector;
    }

    public static EntityIndependentValueSelector<TestdataListEntityProvidingSolution>
            mockEntityRangeNeverEndingIterableValueSelector(
                    ListVariableDescriptor<TestdataListEntityProvidingSolution> listVariableDescriptor,
                    Object... values) {
        EntityIndependentValueSelector<TestdataListEntityProvidingSolution> valueSelector =
                mockIterableValueSelector(listVariableDescriptor, values);
        when(valueSelector.isNeverEnding()).thenReturn(true);
        when(valueSelector.iterator()).thenAnswer(invocation -> cyclicIterator(Arrays.asList(values)));
        return valueSelector;
    }

    public static class MockedUpcomingSelectionIterator<Selection_> extends UpcomingSelectionIterator<Selection_> {

        private final Selection_[] values;
        private int index = 0;

        public MockedUpcomingSelectionIterator(Selection_[] values) {
            this.values = Objects.requireNonNull(values);
        }

        @Override
        protected Selection_ createUpcomingSelection() {
            if (index >= values.length || values[index] == null) {
                index++;
                return noUpcomingSelection();
            }
            return values[index++];
        }
    }

    private static <T> Iterator<T> cyclicIterator(List<T> elements) {
        if (elements.isEmpty()) {
            return Collections.emptyIterator();
        }
        if (elements.size() == 1) {
            return new Iterator<>() {

                private final T element = elements.get(0);

                @Override
                public boolean hasNext() {
                    return true;
                }

                @Override
                public T next() {
                    return element;
                }
            };
        }
        return new Iterator<>() {
            private int i = 0;

            @Override
            public boolean hasNext() {
                return true;
            }

            @Override
            public T next() {
                T element = elements.get(i % elements.size());
                i++;
                return element;
            }
        };
    }
}
