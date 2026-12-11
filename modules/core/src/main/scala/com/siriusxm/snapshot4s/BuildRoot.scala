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

import java.io.File

/** Finds the build's root directory for the snapshot macros at compile time.
  *
  * The SBT plugin writes an empty marker file to `target/snapshot4s-root` in the build's base
  * directory. The macros capture source file paths relative to the innermost parent directory that
  * contains the marker, so that the compiled tests don't depend on where the project is checked
  * out. At runtime, the relative paths are resolved by [[BaseDirectory]].
  *
  * This is only called by the macros, which run on the JVM even when compiling for Scala.js or
  * Scala Native. It must not be called at runtime.
  */
private[snapshot4s] object BuildRoot {

  /** The marker file's path relative to the build's base directory. Must match the SBT plugin. */
  final val MarkerFile = "target/snapshot4s-root"

  def relativeSourcePath(sourceFile: String): String =
    relativeSourcePath(sourceFile, directory => new File(directory, MarkerFile).isFile)

  /** Returns the path of `sourceFile` relative to its innermost parent directory for which
    * `hasMarker` is true, using `/` as a separator.
    *
    * Returns `sourceFile` unchanged if it is not absolute, or if no parent directory has a marker.
    */
  def relativeSourcePath(sourceFile: String, hasMarker: String => Boolean): String = {
    val normalized = sourceFile.replace('\\', '/')
    val isAbsolute = normalized.startsWith("/") || normalized.matches("[A-Za-z]:/.*")
    val segments   = normalized.split('/').toVector
    def directory(depth: Int): String = segments.take(depth).mkString("/") match {
      case ""                           => "/"
      case drive if drive.endsWith(":") => drive + "/"
      case other                        => other
    }
    val root =
      if (isAbsolute) (segments.length - 1 to 1 by -1).find(depth => hasMarker(directory(depth)))
      else None
    root.fold(sourceFile)(depth => segments.drop(depth).mkString("/"))
  }
}
