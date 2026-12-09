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

object BaseDirectorySpec extends FunSuite {

  test("makes source paths within the base directory relative") {
    expect.eql(
      "module/src/test/scala/MyTest.scala",
      BaseDirectory.relativeSourcePath("/build/module/src/test/scala/MyTest.scala", Some("/build"))
    ) && expect.eql(
      "module/src/test/scala/MyTest.scala",
      BaseDirectory.relativeSourcePath("/build/module/src/test/scala/MyTest.scala", Some("/build/"))
    )
  }

  test("normalizes Windows separators") {
    expect.eql(
      "module/src/test/scala/MyTest.scala",
      BaseDirectory.relativeSourcePath(
        "D:\\build\\module\\src\\test\\scala\\MyTest.scala",
        Some("D:\\build")
      )
    )
  }

  test("keeps source paths outside the base directory") {
    expect.eql(
      "/other/src/test/scala/MyTest.scala",
      BaseDirectory.relativeSourcePath("/other/src/test/scala/MyTest.scala", Some("/build"))
    ) && expect.eql(
      "/build2/src/test/scala/MyTest.scala",
      BaseDirectory.relativeSourcePath("/build2/src/test/scala/MyTest.scala", Some("/build"))
    )
  }

  test("keeps source paths if there is no base directory") {
    expect.eql(
      "/build/src/test/scala/MyTest.scala",
      BaseDirectory.relativeSourcePath("/build/src/test/scala/MyTest.scala", None)
    )
  }
}
