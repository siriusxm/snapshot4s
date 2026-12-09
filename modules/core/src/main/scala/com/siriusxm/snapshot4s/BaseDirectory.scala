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
  * by the snapshot macros are resolved against.
  *
  * The build tool plugin generates paths relative to the build's root directory, so that the
  * generated source file and the compiled tests are identical regardless of where the project is
  * checked out. At runtime, the paths are resolved against the directory given by the
  * `snapshot4s.baseDirectory` system property, falling back to the current working directory.
  */
private[snapshot4s] object BaseDirectory {

  final val SystemProperty = "snapshot4s.baseDirectory"

  def fromSystemProperty: Option[String] = sys.props.get(SystemProperty).filter(_.nonEmpty)

  /** Called by the snapshot macros at compile time.
    *
    * If the `snapshot4s.baseDirectory` system property is set in the compiler's JVM and contains
    * the source file, returns the source file's path relative to it, using `/` as a separator.
    * Otherwise returns the path unchanged.
    *
    * This must only use string operations: on Scala.js and Scala Native the macros run on the JVM.
    */
  def relativeSourcePath(sourceFile: String): String =
    relativeSourcePath(sourceFile, fromSystemProperty)

  def relativeSourcePath(sourceFile: String, baseDirectory: Option[String]): String =
    baseDirectory match {
      case Some(base) =>
        val normalizedBase = base.replace('\\', '/').stripSuffix("/") + "/"
        val normalizedFile = sourceFile.replace('\\', '/')
        if (normalizedFile.startsWith(normalizedBase))
          normalizedFile.substring(normalizedBase.length)
        else sourceFile
      case None => sourceFile
    }
}
