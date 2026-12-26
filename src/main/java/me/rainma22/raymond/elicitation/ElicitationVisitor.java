package me.rainma22.raymond.elicitation;

/**
 * Visitor for handling concrete {@link Elicitation} types without instanceof checks.
 *
 * @param <R> result type produced by the visited elicitation
 * @param <V> return type produced by the visitor
 */
public interface ElicitationVisitor<R, V> {
    V visit(BinaryElicitation<R> elicitation);

    V visit(NumberedOptionElicitation<R> elicitation);

    V visit(PagedNumberedOptionElicitation<R> elicitation);
}
