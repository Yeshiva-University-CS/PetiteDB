/**
 * The "execute" package for PetiteDB connects the {@code edu.yu.dbimpl.parse}
 * lexer/parser and {@code edu.yu.dbimpl.metadata} catalog to
 * {@code edu.yu.dbimpl.query.Scan}-based execution.
 *
 * <p><strong>Dispositive Semantic Specification:</strong> All implementations
 * in this package MUST conform to the syntactic, semantic, case-folding, and
 * lifecycle contracts defined below, in addition to the method-level Javadoc
 * on {@link edu.yu.dbimpl.execute.BlindExecutorBase} and
 * {@link edu.yu.dbimpl.execute.ResultSet}.
 *
 * <h2>1. Preconditions and Syntax vs. Semantics Boundary</h2>
 * <ul>
 *   <li><strong>Preconditions ({@link IllegalArgumentException}):</strong>
 *       Passing a {@code null} {@code tableMgr} to the constructor, or a
 *       {@code null} SQL string or {@code null} {@code tx} to
 *       {@link edu.yu.dbimpl.execute.BlindExecutorBase#executeQuery} or
 *       {@link edu.yu.dbimpl.execute.BlindExecutorBase#executeUpdate}, MUST
 *       throw {@code IllegalArgumentException}.</li>
 *   <li><strong>Precedence:</strong> Precondition checks run first, syntactic
 *       checks (including {@code ParserBase.atEOF()}) run second, and semantic
 *       checks run third.  If an input has both syntactic and semantic errors,
 *       {@link edu.yu.dbimpl.parse.BadSyntaxException} MUST be thrown.</li>
 *   <li>{@link edu.yu.dbimpl.parse.BadSyntaxException} MUST be thrown when a
 *       non-{@code null} input violates PetiteDB's SQL grammar or structural
 *       parse rules, including:
 *       <ul>
 *         <li>Malformed grammar, empty or whitespace-only SQL strings, and
 *             unsupported keywords/operators (e.g., {@code OR}, {@code !=},
 *             {@code ORDER BY}, {@code GROUP BY}, {@code DISTINCT},
 *             {@code AS}, or {@code table.column} qualification).</li>
 *         <li>Trailing unparsed tokens after a valid command (i.e.,
 *             {@code !ParserBase.atEOF()} after parsing).</li>
 *         <li>Statement-type mismatch: passing a mutation ({@code INSERT},
 *             {@code DELETE}, {@code UPDATE}) to
 *             {@link edu.yu.dbimpl.execute.BlindExecutorBase#executeQuery},
 *             passing a {@code SELECT} query to
 *             {@link edu.yu.dbimpl.execute.BlindExecutorBase#executeUpdate},
 *             or passing DDL (such as {@code CREATE TABLE}) to either
 *             method.</li>
 *         <li>An {@code INSERT} command whose field list and value list have
 *             different lengths ({@code fields.size() != values.size()}).</li>
 *       </ul>
 *   </li>
 *   <li>{@link edu.yu.dbimpl.execute.BadSemanticsException} MUST be thrown when
 *       structurally valid SQL violates catalog metadata, schema rules, or
 *       type-compatibility rules (including constant-to-constant type
 *       mismatches that do not require catalog lookup). All semantic checks
 *       MUST run fail-early before any data tuples are read or modified.</li>
 * </ul>
 *
 * <h2>2. Catalog, Schema, and Query Semantics Rules</h2>
 * <ul>
 *   <li>Every referenced table MUST exist in the supplied
 *       {@link edu.yu.dbimpl.metadata.TableMgrBase}.</li>
 *   <li>Every referenced column (projection list, {@code WHERE} predicate,
 *       {@code INSERT} field list, {@code UPDATE} target field and RHS
 *       expression) MUST exist in the applicable table or product schema.</li>
 *   <li><strong>Cartesian Product ({@code FROM t1, t2, ...}):</strong> Input
 *       table schemas MUST have disjoint field names (compared
 *       case-insensitively). Overlapping column names (including self-joins)
 *       MUST throw {@link edu.yu.dbimpl.execute.BadSemanticsException}.</li>
 *   <li><strong>{@code SELECT} Bag Semantics:</strong> Query results follow
 *       SQL bag semantics: projection preserves duplicate tuples (no implicit
 *       deduplication).</li>
 *   <li><strong>{@code INSERT}:</strong> Because PetiteDB does not support
 *       {@code NULL} or default column values, an {@code INSERT} command MUST
 *       specify every field of the target table's schema exactly once (no
 *       omitted fields and no duplicate field names). Column order in the
 *       command need not match schema declaration order.</li>
 * </ul>
 *
 * <h2>3. Type-Compatibility Rules</h2>
 * <ul>
 *   <li>Follows {@link edu.yu.dbimpl.query.DatumBase} strict typing with
 *       <strong>no implicit type coercion</strong> (e.g., {@code INTEGER} and
 *       {@code DOUBLE} are incompatible).</li>
 *   <li>Equality ({@code =}) requires both expressions to have the exact same
 *       {@code java.sql.Types} SQL type ({@code INTEGER}, {@code DOUBLE},
 *       {@code VARCHAR}, {@code BOOLEAN}, or {@code VARBINARY}).</li>
 *   <li>Ordering comparisons ({@code <}, {@code >}) require both expressions to
 *       have the exact same <em>numeric</em> SQL type ({@code INTEGER} or
 *       {@code DOUBLE}).</li>
 *   <li>In {@code UPDATE t SET target = expr}, {@code expr}'s SQL type MUST
 *       equal {@code target}'s SQL type.</li>
 *   <li>In {@code INSERT}, each value's SQL type MUST equal the SQL type of its
 *       corresponding field.</li>
 * </ul>
 *
 * <h2>4. Case-Folding Rules</h2>
 * <ul>
 *   <li>Per {@link edu.yu.dbimpl.parse.LexerBase}, all SQL keywords, table
 *       names, and field names are lower-cased; string constants preserve exact
 *       client casing.</li>
 *   <li>{@link edu.yu.dbimpl.execute.ResultSet#schema()} exposes lower-cased
 *       field names.</li>
 *   <li>{@link edu.yu.dbimpl.query.Scan} methods accepting a field name on any
 *       scan returned by {@link edu.yu.dbimpl.execute.ResultSet#open()} MUST
 *       handle field names case-insensitively (lower-casing input) so callers
 *       passing mixed-case identifiers succeed.</li>
 * </ul>
 *
 * <h2>5. Cursor Positioning and Resource Ownership</h2>
 * <ul>
 *   <li>{@link edu.yu.dbimpl.execute.ResultSet#open()} MUST return a
 *       {@link edu.yu.dbimpl.query.Scan} positioned <em>before the first
 *       record</em>, so clients may immediately call {@code scan.next()}
 *       without first invoking {@code scan.beforeFirst()}.</li>
 *   <li>Callers of {@code ResultSet.open()} are responsible for invoking
 *       {@code close()} on the returned {@code Scan}.  Closing that scan MUST
 *       recursively close all underlying/encapsulated scans so no pinned
 *       buffers are leaked.</li>
 *   <li>{@code executeUpdate} manages and closes all internal scans before
 *       returning (including when an exception is thrown).</li>
 * </ul>
 *
 * @author Avraham Leff
 */
package edu.yu.dbimpl.execute;
