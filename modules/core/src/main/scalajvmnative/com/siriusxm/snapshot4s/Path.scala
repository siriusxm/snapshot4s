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

final class Path private[snapshot4s] (val osPath: os.Path) extends PathApi with PathWrite {

  private[snapshot4s] def read(): String = os.read(osPath)

  private[snapshot4s] def relativeTo(baseDirectory: Path): Option[RelPath] =
    if (osPath.startsWith(baseDirectory.osPath))
      Some(new RelPath(osPath.relativeTo(baseDirectory.osPath)))
    else None

  private[snapshot4s] def /(path: RelPath): Path =
    new Path(osPath / path.osPath)

  def exists(): Boolean = os.exists(osPath)

  private[snapshot4s] def value: String = osPath.toString
}

object Path extends PathCompanionApi {
  def apply(path: String): Path =
    new Path(os.Path(path))

  /** Resolves a path relative to the [[BaseDirectory]]. Absolute paths are returned unchanged. */
  private[snapshot4s] def fromBaseDirectory(path: String): Path = {
    val base = BaseDirectory.fromSystemProperty.fold(os.pwd)(os.Path(_))
    new Path(os.Path(os.FilePath(path), base))
  }
}
