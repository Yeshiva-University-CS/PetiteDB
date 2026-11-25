package edu.yu.dbimpl.index;

/** Specifies the public API for the IndexMgr implementation by requiring all
 * IndexMgr implementations to extend this base class.
 *
 * Students MAY NOT modify this class in any way, they must support EXACTLY
 * the constructor signatures specified in the base class (and NO OTHER
 * signatures).
 *
 * An IndexMgr manages and persists index meta-data (allowing clients to create
 * and retrieve such meta-data). An IndexMgr also instantiates corresponding
 * "runtime index" instances, allowing clients to iterate over an index's
 * records and access the corresponding data records.
 *
 * The DBMS has exactly one IndexMgr object (singleton pattern), which is
 * (conceptually) created during system startup, and in practice by a single
 * invocation of the constructor.
 *
 * Thread-safety & concurrency contract:
 * <ul>
 *   <li>All IndexMgr implementations MUST be thread-safe: multiple concurrent
 *       transactions may invoke IndexMgr methods simultaneously.</li>
 *   <li>Implementations should rely on PetiteDB's transactional locking
 *       (via TxBase / TableScan) rather than holding a coarse-grained JVM
 *       monitor across blocking transactional I/O, which can deadlock with
 *       the lock table.</li>
 *   <li>A single active transaction may simultaneously hold open multiple
 *       TableScan instances and multiple IndexBase instances (e.g., updating
 *       a base table while maintaining or searching several indices on that
 *       table).</li>
 * </ul>
 *
 * Client CUD coordination contract:
 * <ul>
 *   <li>IndexMgr and IndexBase do NOT automatically synchronize index records
 *       with TableScan CUD operations. Clients are responsible for invoking
 *       the appropriate IndexBase insert/delete operations when mutating base
 *       table data.</li>
 * </ul>
 *
 * Note to implementors: while not adequate for production deployments,
 * worst-case linear performance for these metadata APIs is sufficient.
 *
 * @author Avraham Leff
 */

import java.util.Set;
import edu.yu.dbimpl.metadata.TableMgrBase;
import edu.yu.dbimpl.tx.TxBase;

public abstract class IndexMgrBase {

  /** Defines the set of index types that a client can use when creating an index.
   */
  public enum IndexType { STATIC_HASH };

  /** Constructor creates a new index manager.
   *
   * An index manager MUST access the DBConfiguration singleton to determine if
   * it is required to manage a brand-new database or to use an existing
   * database. If the latter, the index manager is responsible for loading
   * previously persisted state before servicing client requests.
   *
   * An index manager MUST access the DBConfiguration singleton at runtime
   * (i.e., when constructed—NOT cached in a static field at class-load time)
   * to determine the number of buckets to use in a static hashing scheme.
   * Within the lifetime of a single database, it is the DBMS client's
   * responsibility to ensure that the configured bucket count does not change
   * after initial ("startup") configuration.
   *
   * @param tx supplies the transactional scope for database operations used in
   * the constructor implementation, cannot be null. It is the client's
   * responsibility to manage the lifecycle of this transaction, and to ensure
   * that the tx is active when passed to the constructor.
   * @param tableMgr to be used to persist index meta-data, cannot be null.
   * @throws IllegalArgumentException if arguments don't meet the
   * pre-conditions (e.g., tx is null, tableMgr is null, or the configured
   * number of static hash buckets is not positive).
   */
  public IndexMgrBase(TxBase tx, TableMgrBase tableMgr) {
    // use the implementation class to provide function
  } // constructor


  /** Persists information about the specified index and returns the unique id
   * that the IndexMgr associates with this index.
   *
   * Idempotency: If an index with the same (tableName, fieldName, indexType)
   * already exists, no exception is thrown (the operation is a no-op), and the
   * implementation returns the id of the previously persisted index.
   *
   * No automatic backfill: This method persists only index metadata. It does
   * NOT scan the base table or populate the index with records that already
   * exist in the table.
   *
   * Naming & isolation: The index name is identical to fieldName and is scoped
   * to tableName. Different tables MAY each define an index on a field with
   * the same name (e.g., both tables having an index on "id" or "name");
   * implementations must isolate their metadata and underlying index storage
   * so they never collide. Returned ids must remain unique across all live
   * indices, including after deleteAll() has been invoked on other tables.
   *
   * @param tx supplies the transactional scope for database operations; cannot
   * be null. It is the client's responsibility to manage the lifecycle of this
   * transaction.
   * @param tableName the name of the table-to-be-indexed; cannot be null or
   * blank, and catalog information for this table must already exist in
   * TableMgr.
   * @param fieldName the name of the field-to-be-indexed; cannot be null or
   * blank, and must match a field in the table's catalog information. The name
   * of the index is identical to the field name.
   * @param indexType type of the index (e.g., static hashing), must be
   * non-null.
   * @return the persisted unique id that is associated with the index
   * information.
   * @throws IllegalArgumentException if arguments don't meet the
   * pre-conditions.
   * @see #get
   * @see #indexIds
   * @see #instantiate
   */
  public abstract int
    persistIndexDescriptor(TxBase tx, String tableName, String fieldName,
                           IndexType indexType);

  /** Returns the unique index ids associated with the specified table name.
   *
   * @param tx supplies the transactional scope for database operations used in
   * the implementation, cannot be null. It is the client's responsibility to
   * manage the lifecycle of this transaction.
   * @param tableName the table about which index information is being
   * requested; cannot be null or blank, and catalog information for this table
   * must already exist in TableMgr.
   * @return Set containing the persisted index ids for this table, or an empty
   * set if the table exists in the catalog but has no indices defined on it.
   * @throws IllegalArgumentException if tx is null, tableName is null or
   * blank, or tableName does not exist in TableMgr's catalog.
   */
  public abstract Set<Integer> indexIds(TxBase tx, String tableName);

  /** Given a unique index id, returns the associated IndexDescriptor.
   *
   * @param tx supplies the transactional scope for database operations used in
   * the implementation, cannot be null. It is the client's responsibility to
   * manage the lifecycle of this transaction.
   * @param indexId identifies the index.
   * @return corresponding IndexDescriptor, or null if indexId is not associated
   * with any currently persisted index.
   * @throws IllegalArgumentException if tx is null.
   */
  public abstract IndexDescriptorBase get(TxBase tx, int indexId);

  /** Returns an Index instance based on the persisted information associated
   * with the index descriptor id. The returned Index instance is bound to the
   * supplied transaction and is not positioned internally on any index record:
   * clients must invoke IndexBase.beforeFirst(DatumBase) and IndexBase.next()
   * before reading RIDs via IndexBase.getRID(), and must invoke
   * IndexBase.close() to release resources before committing or rolling back
   * the transaction.
   *
   * @param tx supplies the transactional scope for database operations used in
   * the implementation, cannot be null. It is the client's responsibility to
   * manage the lifecycle of this transaction.
   * @param indexDescriptorId specifies a previously persisted IndexDescriptor.
   * @return Index corresponding to the indexDescriptorId.
   * @throws IllegalArgumentException if tx is null or if no persisted
   * IndexDescriptor is associated with indexDescriptorId.
   * @see #persistIndexDescriptor
   */
  public abstract IndexBase instantiate(TxBase tx, int indexDescriptorId);

  /** Deletes all index records, index metadata, catalog metadata, and base
   * table data associated with the specified table. Succeeds cleanly even if
   * the table currently has no indices defined on it.
   *
   * @param tx supplies the transactional scope for database operations used in
   * the implementation, cannot be null. It is the client's responsibility to
   * manage the lifecycle of this transaction.
   * @param tableName the table whose information is to be deleted; cannot be
   * null or blank, and catalog information for this table must already exist
   * in TableMgr.
   * @throws IllegalArgumentException if tx is null, tableName is null or
   * blank, or tableName does not exist in TableMgr's catalog.
   */
  public abstract void deleteAll(TxBase tx, String tableName);

} // abstract base class
