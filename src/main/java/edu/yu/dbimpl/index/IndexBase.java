package edu.yu.dbimpl.index;

import edu.yu.dbimpl.query.DatumBase;
import edu.yu.dbimpl.record.RID;

/** Specifies the interface for all Index implementations.
 *
 * Students MAY NOT modify this interface in any way.
 *
 * An index is a persistent, disk-backed file (or set of files) of index
 * records such that an index record exists in the index for each record in
 * the "real" table that is being indexed. Each index record contains a RID
 * (the record identifier of the "real" record that is being indexed) and a
 * "value" (the value of the indexed field in the "real" record).
 *
 * Persistence & transactionality:
 * <ul>
 *   <li>All index data MUST be persisted on disk through PetiteDB's
 *       transactional storage layer (not stored solely in volatile RAM).
 *       Committed index entries must survive DBMS restart, and uncommitted
 *       index mutations must be undone if the enclosing transaction rolls
 *       back.</li>
 *   <li>Each index's backing storage must be isolated from all other indices,
 *       including indices defined on a field of the same name in a different
 *       table.</li>
 * </ul>
 *
 * Cursor & mutator contract:
 * <ul>
 *   <li>The navigational API ({@link #beforeFirst(DatumBase)}, {@link #next()},
 *       {@link #getRID()}) resembles a customized TableScan that yields only
 *       index records whose stored value equals the specified search key.</li>
 *   <li>Mutator methods ({@link #insert(DatumBase, RID)},
 *       {@link #delete(DatumBase, RID)}) must NOT leak pinned buffers/scans
 *       after returning, and must NOT count as invoking
 *       {@link #beforeFirst(DatumBase)} for a subsequent {@link #next()}
 *       call.</li>
 *   <li>Clients should NOT rely on continuing an active
 *       {@code beforeFirst}/{@code next} scan across {@code insert}/{@code delete}
 *       mutations to the same search key; invoke {@code beforeFirst} to begin
 *       a fresh scan after mutating that key.</li>
 *   <li>A single active transaction may hold multiple IndexBase instances and
 *       TableScan instances open simultaneously.</li>
 * </ul>
 *
 * NOTE: this design precludes support of composite indices.
 */

public interface IndexBase {

  /** Positions the index before the first record (if any) whose "value"
   * matches the value of the specified search key. Clients must invoke
   * {@link #next()} and observe a {@code true} return value before calling
   * {@link #getRID()}.
   *
   * NOTE: "match" semantics are {@code DatumBase.equals} semantics.
   *
   * NOTE: May be invoked multiple times on the same IndexBase instance with
   * different search keys; each invocation releases any scan resources held by
   * a prior {@code beforeFirst} call before positioning on the new search key.
   *
   * @param searchKey the search key value; cannot be null.
   * @throws IllegalArgumentException if searchKey is null or if the
   * IndexDescriptor associated with this index implies that searchKey's SQL
   * type is incompatible with the indexed field's type.
   * @see IndexDescriptorBase
   * @see DatumBase#equals
   */
  public void beforeFirst(DatumBase searchKey);

  /** Moves the index cursor to the next record whose value matches the value
   * of the search key supplied in the most recent
   * {@link #beforeFirst(DatumBase)} call.
   *
   * Once {@code next()} returns {@code false}, the cursor is no longer
   * positioned on a valid index record, and any subsequent call to
   * {@link #getRID()} (prior to a new {@code beforeFirst}/{@code next} cycle)
   * MUST throw {@link IllegalStateException}.
   *
   * @return {@code true} if such a record exists, {@code false} otherwise.
   * @throws IllegalStateException if {@link #beforeFirst(DatumBase)} has not
   * previously been invoked (or if {@link #close()} or {@link #deleteAll()}
   * has reset the cursor since the last {@code beforeFirst}). Invoking
   * {@link #insert(DatumBase, RID)} or {@link #delete(DatumBase, RID)} does
   * NOT satisfy this precondition.
   */
  public boolean next();

  /** Returns the RID value stored in the current index record.
   *
   * @return the current index record's RID.
   * @throws IllegalStateException if the index is not currently positioned on
   * a valid index record (i.e., before {@code beforeFirst} has been called,
   * after {@code beforeFirst} but before {@code next()} returns {@code true},
   * after {@code next()} returns {@code false}, or after {@code close()} /
   * {@code deleteAll()}).
   * @see #next()
   */
  public RID getRID();

  /** Inserts an index record having the specified value and RID. Duplicate
   * search key values (associated with distinct RIDs) are permitted.
   *
   * This method must release any internal scan/buffer resources it acquires
   * before returning, and does NOT satisfy the {@code beforeFirst}
   * precondition for {@link #next()}.
   *
   * @param value the "search key" value in the new index record; cannot be
   * null.
   * @param rid specifies the corresponding record in the "real" table; cannot
   * be null.
   * @throws IllegalArgumentException if value is null, rid is null, or the
   * IndexDescriptor associated with this index implies that value's SQL type
   * is incompatible with the indexed field's type.
   */
  public void insert(DatumBase value, RID rid);

  /** Deletes a single index record whose stored key equals {@code value} (per
   * {@link DatumBase#equals}) AND whose stored RID equals {@code rid} (per
   * {@link RID#equals}).
   *
   * If no index record matches BOTH {@code value} and {@code rid}, the
   * operation is a no-op and no exception is thrown.
   *
   * This method must release any internal scan/buffer resources it acquires
   * before returning, and does NOT satisfy the {@code beforeFirst}
   * precondition for {@link #next()}.
   *
   * @param value the "search key" value of the record to be deleted; cannot be
   * null.
   * @param rid specifies the corresponding record in the "real" table; cannot
   * be null.
   * @throws IllegalArgumentException if value is null, rid is null, or the
   * IndexDescriptor associated with this index implies that value's SQL type
   * is incompatible with the indexed field's type.
   */
  public void delete(DatumBase value, RID rid);

  /** Deletes all index records associated with this index, resets cursor
   * state, and releases any internal scan resources/pins before returning.
   * Does not remove the index's metadata from {@link IndexMgrBase}.
   */
  public void deleteAll();

  /** Closes all resources (if any) currently used by the index and resets
   * cursor state. Must be idempotent (safe to invoke multiple times or before
   * {@code beforeFirst} has been called).
   */
  public void close();
}
