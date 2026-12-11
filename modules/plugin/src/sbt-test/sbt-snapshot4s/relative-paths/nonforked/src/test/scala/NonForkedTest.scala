package nonforked

import weaver.*
import snapshot4s.weaver.SnapshotExpectations
import snapshot4s.generated.*

object NonForkedTest extends SimpleIOSuite with SnapshotExpectations {

  test("inline") {
    assertInlineSnapshot(1, 2)
  }

  test("new inline snapshot") {
    assertInlineSnapshot(1, ???)
  }

  test("file that doesn't exist") {
    assertFileSnapshot("nonforked-contents", "nonexistent-file")
  }

  test("existing file") {
    assertFileSnapshot("nonforked-contents", "existing-file")
  }

  pureTest("framework-free snapshots") {
    val inlineResult = Snapshots.inlineSnapshot
    val fileResult   = Snapshots.fileSnapshot
    expect(inlineResult) && expect(fileResult)
  }
}
