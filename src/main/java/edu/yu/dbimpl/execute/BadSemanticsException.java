package edu.yu.dbimpl.execute;

/** An unchecked exception that indicates that a purported SQL CRUD command
 * failed a semantic check.  In contrast,
 * {@link edu.yu.dbimpl.parse.BadSyntaxException} should be thrown when a
 * purported SQL CRUD command is invalid with respect to PetiteDB's "subset SQL"
 * grammar or structural parse rules.
 *
 * <p>Examples of syntactically valid commands that are semantically invalid:
 * <ul>
 *   <li>Referencing tables or fields that do not exist in the catalog.</li>
 *   <li>Forming a Cartesian product over tables with overlapping field names.</li>
 *   <li>Omitting required table fields or repeating a field name in an
 *       {@code INSERT} command.</li>
 *   <li>Type mismatches in {@code INSERT} values, {@code UPDATE SET}
 *       expressions, or {@code WHERE} predicate terms (including invalid
 *       ordering comparisons or mismatched constant types, as PetiteDB performs
 *       no implicit type coercion).</li>
 * </ul>
 *
 * <p>See the {@code edu.yu.dbimpl.execute} package Javadoc
 * ({@code package-info.java}) for the complete semantic specification.
 *
 * @author Avraham Leff
 */

public class BadSemanticsException extends RuntimeException {
  public BadSemanticsException() { super(); }

  public BadSemanticsException(final String msg) { super(msg); }

  public BadSemanticsException(final String msg, final Throwable t) { super(msg, t); }
}
