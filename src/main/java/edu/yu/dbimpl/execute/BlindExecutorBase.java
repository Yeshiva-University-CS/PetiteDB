package edu.yu.dbimpl.execute;

/** Specifies the public API for the BlindExecutor implementation by requiring
 * all implementations to extend this base class.
 *
 * Students MAY NOT modify this class in any way, they must support EXACTLY
 * the constructor signatures specified in the base class (and NO OTHER
 * signatures).
 *
 * An Executor is the top-level API used by clients to have PetiteDB execute
 * their query and mutation (C/U/D) commands.  A BlindExecutor is a minimal,
 * bare-bones, SQL evaluation engine that only provides "Parse &amp; Execute"
 * function.  Given SQL, it determines whether a read operation is being
 * invoked or whether a mutation operation is being invoked.  The SQL is
 * executed exactly as written, in the exact order it was written.
 *
 * <p><strong>Important:</strong> See the {@code edu.yu.dbimpl.execute} package
 * Javadoc ({@code package-info.java}) for normative syntactic, semantic,
 * type-compatibility, case-folding, and cursor-positioning requirements.
 *
 * Design note: a BlindExecutor doesn't do "planning" (constructing logically
 * equivalent executions, evaluating their cost, and picking the cheapest).  A
 * BlindExecutor doesn't even do optimizations such as "when joining two
 * tables, drive the join from the smaller table".  Instead: a BlindExecutor
 * parses the SQL into an AST and then walks through the AST "as is" and applies
 * the command against the database.
 *
 * Design note: clients must be aware that a BlindExecutor instance need not be
 * thread-safe.
 *
 * Implementation guide: for this iteration, you need not provide sophisticated
 * implementations of the relational operators discussed in class.  Thus, a
 * JOIN becomes a standard Nested Loop Join, and a WHERE clause triggers a full
 * sequential scan.
 *
 * Implementation suggestion: consider implementing SelectScanBase,
 * ProjectScanBase, ProductScanBase.  (These classes reside in dbimpl.query).
 * Having Scan implementations for the basic relational algebra operators may
 * simplify a pipelining design in which all methods EXCEPT next() are
 * delegated "as is" to the encapsulated scans.  See lecture discussion about
 * this approach.
 *
 * @author Avraham Leff
 */

import edu.yu.dbimpl.metadata.TableMgrBase;
import edu.yu.dbimpl.tx.TxBase;

public abstract class BlindExecutorBase {

  /** Constructor: provides important PetiteDB (conceptually) singleton
   * classes.
   *
   * @param tableMgr a valid (singleton) Table Manager containing metadata
   * (catalog) information.
   * @throws IllegalArgumentException if {@code tableMgr} is {@code null}.
   */
  public BlindExecutorBase(final TableMgrBase tableMgr) {
    // no-op implementation
  }

  /** Drives a SQL "select" query to the database and returns a validated
   * {@link ResultSet} representing the query plan.  All syntactic and semantic
   * checks are performed before returning; no table tuples are read until the
   * client invokes {@link ResultSet#open()}.
   *
   * @param query a SQL {@code SELECT} query valid per the PetiteDB "subset SQL"
   * grammar, with no trailing unparsed tokens.
   * @param tx provides the transactional scope under which the query will
   * execute.
   * @return the validated query {@code ResultSet}.
   * @throws IllegalArgumentException if {@code query} or {@code tx} is
   * {@code null}.
   * @throws edu.yu.dbimpl.parse.BadSyntaxException if {@code query} cannot be
   * parsed as a complete, valid PetiteDB {@code SELECT} statement (including if
   * trailing unparsed tokens remain, or if a non-{@code SELECT} command is
   * supplied).
   * @throws BadSemanticsException if the query's semantics are invalid (e.g.,
   * nonexistent table or column, overlapping column names across {@code FROM}
   * tables, or incompatible types in a predicate).
   * @see BadSemanticsException
   * @see ResultSet
   * @see <a href="https://docs.oracle.com/en/java/javase/17/docs/api/java.sql/java/sql/Statement.html#executeQuery(java.lang.String)">java.sql.Statement#executeQuery</a>
   */
  public abstract ResultSet executeQuery(String query, TxBase tx);

  /** Drives a SQL "insert/delete/update" command to the database and returns
   * the number of affected rows.  All internal scans opened by this method are
   * closed before returning.
   *
   * @param cmd a SQL {@code INSERT}, {@code DELETE}, or {@code UPDATE} command
   * valid per the PetiteDB "subset SQL" grammar, with no trailing unparsed
   * tokens.
   * @param tx provides the transactional scope under which {@code cmd} will
   * execute.
   * @return the number of rows affected by the command ({@code 1} for a valid
   * {@code INSERT}; {@code 0} or more for {@code DELETE}/{@code UPDATE}).
   * @throws IllegalArgumentException if {@code cmd} or {@code tx} is
   * {@code null}.
   * @throws edu.yu.dbimpl.parse.BadSyntaxException if {@code cmd} cannot be
   * parsed as a complete, valid PetiteDB {@code INSERT}, {@code DELETE}, or
   * {@code UPDATE} command (including if trailing unparsed tokens remain, if a
   * {@code SELECT} or DDL statement is supplied, or if an {@code INSERT}'s
   * field count does not match its value count).
   * @throws BadSemanticsException if the command's semantics are invalid (e.g.,
   * nonexistent table or column, missing or duplicate fields in {@code INSERT},
   * or type mismatches in values, {@code SET} expressions, or predicates).
   * @see BadSemanticsException
   * @see <a href="https://docs.oracle.com/en/java/javase/17/docs/api/java.sql/java/sql/Statement.html#executeUpdate(java.lang.String)">java.sql.Statement#executeUpdate</a>
   */
  public abstract int executeUpdate(String cmd, TxBase tx);

} // abstract class
