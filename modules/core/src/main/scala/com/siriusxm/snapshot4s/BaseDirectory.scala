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

/** The directory that relative paths in the generated `SnapshotConfig` and in the code generated
  * by the snapshot macros are resolved against at runtime.
  *
  * The build tool plugin generates paths relative to the build's root directory, so that the
  * generated source file and the compiled tests are identical regardless of where the project is
  * checked out. At runtime, the paths are resolved against the directory given by the
  * `snapshot4s.baseDirectory` system property, falling back to the current working directory.
  */
private[snapshot4s] object BaseDirectory {

  final val SystemProperty = "snapshot4s.baseDirectory"

  def fromSystemProperty: Option[String] = sys.props.get(SystemProperty).filter(_.nonEmpty)
}
