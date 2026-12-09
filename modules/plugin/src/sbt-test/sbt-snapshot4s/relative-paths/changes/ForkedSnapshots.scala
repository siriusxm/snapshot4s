package forked

import snapshot4s.*
import snapshot4s.generated.*

/** Uses snapshot4s without a test framework, so that the compiled code only holds paths that were
  * captured by snapshot4s. Test frameworks capture absolute source paths for their own reports.
  */
object Snapshots extends SnapshotAssertions[Boolean] {

  implicit def resultLike[A]: ResultLike[A, Boolean] = new ResultLike[A, Boolean] {
    def apply(result: () => Result[A]): Boolean = result() match {
      case Result.Success(_, _) => true
      case _                    => false
    }
  }

  implicit def snapshotEq[A]: SnapshotEq[A] = SnapshotEq.fromUniversalEquals[A]

  def inlineSnapshot: Boolean = assertInlineSnapshot(1, 1)

  def fileSnapshot: Boolean = assertFileSnapshot("forked-contents", "framework-free-file")
}

// Changed so that this file is recompiled without the marker.
