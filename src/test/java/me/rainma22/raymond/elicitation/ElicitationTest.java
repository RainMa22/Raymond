package me.rainma22.raymond.elicitation;

import org.junit.jupiter.api.Test;

import me.rainma22.raymond.elicitation.BinaryElicitation;
import me.rainma22.raymond.elicitation.ElicitationFinalResult;
import me.rainma22.raymond.elicitation.ElicitationIntermediate;
import me.rainma22.raymond.elicitation.ElicitationResult;
import me.rainma22.raymond.elicitation.ElicitationVisitor;
import me.rainma22.raymond.elicitation.NumberedOptionElicitation;
import me.rainma22.raymond.elicitation.PagedNumberedOptionElicitation;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ElicitationTest {

    private static class TestVisitor implements ElicitationVisitor<String, ElicitationResult<String>> {
        private final Boolean binaryChoice;
        private final Integer optionIndex;
        private String visitedType;

        TestVisitor(Boolean binaryChoice, Integer optionIndex) {
            this.binaryChoice = binaryChoice;
            this.optionIndex = optionIndex;
        }

        @Override
        public ElicitationResult<String> visit(BinaryElicitation<String> elicitation) {
            visitedType = "binary";
            return elicitation.apply(binaryChoice);
        }

        @Override
        public ElicitationResult<String> visit(NumberedOptionElicitation<String> elicitation) {
            visitedType = "numbered";
            return elicitation.apply(optionIndex);
        }

        @Override
        public ElicitationResult<String> visit(PagedNumberedOptionElicitation<String> elicitation) {
            visitedType = "paged";
            return elicitation.apply(optionIndex);
        }
    }

    @Test
    void binaryElicitationEvaluatesYesNoAndNull() {
        BinaryElicitation<String> elicitation = new BinaryElicitation<>(
                () -> new ElicitationFinalResult<>("yes"),
                () -> new ElicitationFinalResult<>("no"));

        TestVisitor yesVisitor = new TestVisitor(true, null);
        ElicitationResult<String> yesResult = elicitation.accept(yesVisitor);
        assertEquals("yes", yesResult.getValue());
        assertTrue(yesResult.isFinal());
        assertEquals("binary", yesVisitor.visitedType);

        TestVisitor noVisitor = new TestVisitor(false, null);
        ElicitationResult<String> noResult = elicitation.accept(noVisitor);
        assertEquals("no", noResult.getValue());
        assertTrue(noResult.isFinal());
        assertEquals("binary", noVisitor.visitedType);

        TestVisitor nullVisitor = new TestVisitor(null, null);
        assertNull(elicitation.accept(nullVisitor));
        assertEquals("binary", nullVisitor.visitedType);
    }

    @Test
    void binaryElicitationHandlesNullCallbacks() {
        BinaryElicitation<String> elicitation = new BinaryElicitation<>(null, null);
        assertNull(elicitation.accept(new TestVisitor(true, null)));
        assertNull(elicitation.accept(new TestVisitor(false, null)));
    }

    @Test
    void numberedOptionElicitationEvaluatesSelectedOption() {
        NumberedOptionElicitation<String> elicitation = new NumberedOptionElicitation<>(
                List.of(
                        () -> new ElicitationFinalResult<>("first"),
                        () -> new ElicitationFinalResult<>("second"),
                        () -> new ElicitationFinalResult<>("third")));

        TestVisitor visitor = new TestVisitor(null, 1);
        ElicitationResult<String> result = elicitation.accept(visitor);
        assertEquals("second", result.getValue());
        assertTrue(result.isFinal());
        assertEquals("numbered", visitor.visitedType);

        assertNull(elicitation.accept(new TestVisitor(null, null)));
    }

    @Test
    void numberedOptionElicitationRejectsOutOfBoundsIndex() {
        NumberedOptionElicitation<String> elicitation = new NumberedOptionElicitation<>(
                List.of(() -> new ElicitationFinalResult<>("only")));

        assertThrows(IndexOutOfBoundsException.class, () -> elicitation.accept(new TestVisitor(null, -1)));
        assertThrows(IndexOutOfBoundsException.class, () -> elicitation.accept(new TestVisitor(null, 1)));
    }

    @Test
    void numberedOptionElicitationHandlesNullList() {
        NumberedOptionElicitation<String> elicitation = new NumberedOptionElicitation<>(null);
        assertEquals(0, elicitation.getOptions().size());
        assertThrows(IndexOutOfBoundsException.class, () -> elicitation.accept(new TestVisitor(null, 0)));
    }

    @Test
    void pagedNumberedOptionElicitationDispatchesOptionsAndIntermediateNavigation() {
        NumberedOptionElicitation<String> nextPage = new NumberedOptionElicitation<>(
                List.of(() -> new ElicitationFinalResult<>("page2-opt0")));
        PagedNumberedOptionElicitation<String> elicitation = new PagedNumberedOptionElicitation<>(
                List.of(
                        () -> new ElicitationFinalResult<>("opt0"),
                        () -> new ElicitationFinalResult<>("opt1")),
                () -> new ElicitationIntermediate<>("prev", null),
                () -> new ElicitationIntermediate<>("next", nextPage));

        TestVisitor optVisitor = new TestVisitor(null, 0);
        ElicitationResult<String> optResult = elicitation.accept(optVisitor);
        assertEquals("opt0", optResult.getValue());
        assertTrue(optResult.isFinal());
        assertEquals("paged", optVisitor.visitedType);

        TestVisitor prevVisitor = new TestVisitor(null, elicitation.getPreviousPageIndex());
        assertEquals(2, elicitation.getPreviousPageIndex());
        ElicitationResult<String> prevResult = elicitation.accept(prevVisitor);
        assertEquals("prev", prevResult.getValue());
        assertFalse(prevResult.isFinal());
        assertEquals("paged", prevVisitor.visitedType);

        TestVisitor nextVisitor = new TestVisitor(null, elicitation.getNextPageIndex());
        assertEquals(3, elicitation.getNextPageIndex());
        ElicitationResult<String> nextResult = elicitation.accept(nextVisitor);
        assertEquals("next", nextResult.getValue());
        assertFalse(nextResult.isFinal());
        ElicitationIntermediate<String> intermediate = assertInstanceOf(ElicitationIntermediate.class, nextResult);
        assertEquals(nextPage, intermediate.getNextElicitation());
        assertEquals("page2-opt0", intermediate.getNextElicitation().accept(new TestVisitor(null, 0)).getValue());
    }

    @Test
    void pagedNumberedOptionElicitationHandlesNullNavigationAndOutOfBounds() {
        PagedNumberedOptionElicitation<String> elicitation = new PagedNumberedOptionElicitation<>(
                List.of(() -> new ElicitationFinalResult<>("opt0")),
                null,
                null);

        assertNull(elicitation.accept(new TestVisitor(null, elicitation.getPreviousPageIndex())));
        assertNull(elicitation.accept(new TestVisitor(null, elicitation.getNextPageIndex())));
        assertThrows(IndexOutOfBoundsException.class, () -> elicitation.accept(new TestVisitor(null, -1)));
        assertThrows(IndexOutOfBoundsException.class, () -> elicitation.accept(new TestVisitor(null, 3)));
    }
}
