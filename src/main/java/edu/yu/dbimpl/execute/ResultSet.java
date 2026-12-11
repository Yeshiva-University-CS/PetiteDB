package edu.yu.dbimpl.execute;

/** A ResultSet encapsulates the validated plan for a relational algebra
 * (query) operation.  It decouples query validation and schema inspection from
 * live tuple iteration.
 *
 * Clients must be aware that a ResultSet implementation instance need not be
 * thread-safe.
 *
 * @author Avraham Leff
 */

import edu.yu.dbimpl.query.Scan;
import edu.yu.dbimpl.record.SchemaBase;

public interface ResultSet {

  /** Opens a {@link Scan} on the result of the relational algebra operation.
   *
   * <p>The returned {@code Scan} MUST already be positioned <em>before the
   * first record</em> so that callers can immediately iterate using
   * {@code while (scan.next())} without first calling {@code scan.beforeFirst()}.
   * Callers are responsible for invoking {@link Scan#close()} on the returned
   * scan when finished.
   *
   * @return a {@code Scan} positioned before the first tuple of the result.
   */
  public Scan open();

  /** Returns the schema associated with the result of the relational algebra
   * operation.  May be invoked before {@link #open()}.  Field names in the
   * returned schema are lower-cased per PetiteDB's case-folding rules.
   *
   * @return the query's schema.
   */
  public SchemaBase schema();
} // interface
