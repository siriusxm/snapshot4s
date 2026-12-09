/*
 * Copyright 2024 SiriusXM
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package snapshot4s

import weaver.*

object BuildRootSpec extends FunSuite {

  private def markersIn(directories: String*): String => Boolean = directories.toSet

  test("makes source paths relative to the directory with the marker") {
    expect.eql(
      "src/test/scala/MyTest.scala",
      BuildRoot.relativeSourcePath("/build/src/test/scala/MyTest.scala", markersIn("/build"))
    )
  }

  test("makes paths of nested projects relative to the build's root") {
    expect.eql(
      "modules/core/src/test/scala/MyTest.scala",
      BuildRoot.relativeSourcePath(
        "/build/modules/core/src/test/scala/MyTest.scala",
        markersIn("/build")
      )
    )
  }

  test("keeps source paths if no parent directory has a marker") {
    expect.eql(
      "/build/src/test/scala/MyTest.scala",
      BuildRoot.relativeSourcePath("/build/src/test/scala/MyTest.scala", markersIn())
    )
  }

  test("ignores markers in directories with the same prefix") {
    expect.eql(
      "/build2/src/test/scala/MyTest.scala",
      BuildRoot.relativeSourcePath("/build2/src/test/scala/MyTest.scala", markersIn("/build"))
    )
  }

  test("uses the innermost marker for nested builds") {
    expect.eql(
      "src/test/scala/MyTest.scala",
      BuildRoot.relativeSourcePath(
        "/outer/inner/src/test/scala/MyTest.scala",
        markersIn("/outer", "/outer/inner")
      )
    )
  }

  test("supports a marker at the file system root") {
    expect.eql(
      "src/test/scala/MyTest.scala",
      BuildRoot.relativeSourcePath("/src/test/scala/MyTest.scala", markersIn("/"))
    )
  }

  test("supports Windows paths") {
    expect.eql(
      "modules/core/src/test/scala/MyTest.scala",
      BuildRoot.relativeSourcePath(
        "D:\\build\\modules\\core\\src\\test\\scala\\MyTest.scala",
        markersIn("D:/build")
      )
    )
  }

  test("keeps relative source paths") {
    expect.eql(
      "src/test/scala/MyTest.scala",
      BuildRoot.relativeSourcePath("src/test/scala/MyTest.scala", _ => true)
    )
  }
}
