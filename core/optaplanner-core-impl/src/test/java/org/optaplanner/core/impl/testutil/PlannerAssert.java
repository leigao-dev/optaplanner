package org.optaplanner.core.impl.testutil;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Iterator;
import java.util.Objects;

import org.optaplanner.core.impl.testdata.util.CodeAssertable;

/**
 * Assertion utilities for planner tests.
 */
public final class PlannerAssert {

    // ************************************************************************
    // CodeAssertable methods
    // ************************************************************************

    public static void assertCode(String expectedCode, Object o) {
        if (expectedCode == null) {
            assertThat(o).isNull();
        } else {
            assertThat(o).isNotNull();
            assertThat(CodeAssertable.convert(o).getCode()).isEqualTo(expectedCode);
        }
    }

    private static String codeIfNotNull(Object o) {
        return o == null ? null : CodeAssertable.convert(o).getCode();
    }

    // ************************************************************************
    // Iterator methods
    // ************************************************************************

    public static <O> void assertNonNullCodesOfIterator(Iterator<O> iterator, String... codes) {
        assertThat(iterator).isNotNull();
        assertThat(iterator)
                .toIterable()
                .filteredOn(Objects::nonNull)
                .map(PlannerAssert::codeIfNotNull)
                .containsExactly(codes);
    }

    public static <O> void assertReversedNonNullCodesOfIterator(Iterator<O> listIterator, String... codes) {
        assertThat(listIterator).isNotNull();
        var i = codes.length - 1;
        while (i >= 0) {
            var next = listIterator.next();
            if (next == null) {
                continue;
            }
            assertCode(codes[i], next);
            i--;
        }
    }

    public static <O> void assertAllCodesOfIterator(Iterator<O> iterator, String... codes) {
        assertThat(iterator).isNotNull();
        assertThat(iterator)
                .toIterable()
                .map(PlannerAssert::codeIfNotNull)
                .containsExactly(codes);
    }

    private PlannerAssert() {
    }

}
