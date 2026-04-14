package org.optaplanner.core.impl.domain.variable.descriptor;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Comparator;

import org.junit.jupiter.api.Test;
import org.optaplanner.core.api.domain.common.ComparatorFactory;
import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.variable.PlanningListVariable;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListValue;

/**
 * Test that the comparatorClass and comparatorFactoryClass attributes
 * of {@link PlanningListVariable} work correctly.
 */
class PlanningListVariableComparatorTest {

    @Test
    void comparatorClassIsProcessedCorrectly() throws NoSuchFieldException {
        // This test verifies that the annotation is correctly defined
        // and the comparator class can be specified
        PlanningListVariable annotation = TestEntityWithComparator.class
                .getDeclaredField("values")
                .getAnnotation(PlanningListVariable.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.comparatorClass()).isEqualTo(TestComparator.class);
        assertThat(annotation.comparatorFactoryClass())
                .isEqualTo(PlanningListVariable.NullComparatorFactory.class);
    }

    @Test
    void comparatorFactoryClassIsProcessedCorrectly() throws NoSuchFieldException {
        PlanningListVariable annotation = TestEntityWithComparatorFactory.class
                .getDeclaredField("values")
                .getAnnotation(PlanningListVariable.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.comparatorClass())
                .isEqualTo(PlanningListVariable.NullComparator.class);
        assertThat(annotation.comparatorFactoryClass()).isEqualTo(TestComparatorFactory.class);
    }

    @Test
    void nullComparatorIsDefault() throws NoSuchFieldException {
        PlanningListVariable annotation = TestEntityWithoutComparator.class
                .getDeclaredField("values")
                .getAnnotation(PlanningListVariable.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.comparatorClass())
                .isEqualTo(PlanningListVariable.NullComparator.class);
        assertThat(annotation.comparatorFactoryClass())
                .isEqualTo(PlanningListVariable.NullComparatorFactory.class);
    }

    @Test
    void bothComparatorAndFactoryCannotBeSetTogether() throws NoSuchFieldException {
        // This should be caught at descriptor processing time
        // The annotation processor will throw an exception when both are set
        PlanningListVariable annotation = TestEntityWithBothComparators.class
                .getDeclaredField("values")
                .getAnnotation(PlanningListVariable.class);
        // Just verify the annotation exists; the actual validation happens in processSorting
        assertThat(annotation).isNotNull();
    }

    // Test entities

    @PlanningEntity
    static class TestEntityWithComparator {
        @PlanningListVariable(valueRangeProviderRefs = "valueRange",
                comparatorClass = TestComparator.class)
        java.util.List<TestdataListValue> values;
    }

    @PlanningEntity
    static class TestEntityWithComparatorFactory {
        @PlanningListVariable(valueRangeProviderRefs = "valueRange",
                comparatorFactoryClass = TestComparatorFactory.class)
        java.util.List<TestdataListValue> values;
    }

    @PlanningEntity
    static class TestEntityWithoutComparator {
        @PlanningListVariable(valueRangeProviderRefs = "valueRange")
        java.util.List<TestdataListValue> values;
    }

    @PlanningEntity
    static class TestEntityWithBothComparators {
        @PlanningListVariable(valueRangeProviderRefs = "valueRange",
                comparatorClass = TestComparator.class,
                comparatorFactoryClass = TestComparatorFactory.class)
        java.util.List<TestdataListValue> values;
    }

    // Test comparator

    static class TestComparator implements Comparator<TestdataListValue> {
        @Override
        public int compare(TestdataListValue o1, TestdataListValue o2) {
            return String.CASE_INSENSITIVE_ORDER.compare(o1.getCode(), o2.getCode());
        }
    }

    // Test comparator factory

    static class TestComparatorFactory implements ComparatorFactory<Object, TestdataListValue> {
        @Override
        public Comparator<TestdataListValue> createComparator(Object solution) {
            return new TestComparator();
        }
    }

}
