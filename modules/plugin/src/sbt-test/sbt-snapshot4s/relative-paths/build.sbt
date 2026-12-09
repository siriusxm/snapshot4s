import snapshot4s.BuildInfo.snapshot4sVersion

val commonSettings = Seq(
  scalaVersion                          := "3.3.1",
  libraryDependencies += "com.siriusxm" %% "snapshot4s-weaver" % snapshot4sVersion % Test
)

// Forked tests run in the project's base directory, not the build's base directory.
lazy val forked = (project in file("forked"))
  .settings(commonSettings, Test / fork := true)
  .enablePlugins(Snapshot4sPlugin)

lazy val nonforked = (project in file("nonforked"))
  .settings(commonSettings, Test / fork := false)
  .enablePlugins(Snapshot4sPlugin)

lazy val root = (project in file("."))
  .aggregate(forked, nonforked)

val checkGeneratedSources = taskKey[Unit]("Check that generated sources hold no absolute paths.")

checkGeneratedSources := {
  val base    = (ThisBuild / baseDirectory).value
  val sources = Seq(
    (forked / Test / managedSources).value,
    (nonforked / Test / managedSources).value
  ).flatten.filter(_.getName == "Snapshot4sBuildInfo.scala")
  if (sources.size != 2) sys.error(s"Expected two generated sources, found: $sources")
  sources.foreach { source =>
    val contents  = IO.read(source)
    val forbidden = Seq(base.getAbsolutePath, base.getCanonicalPath)
    forbidden.find(contents.contains).foreach { path =>
      sys.error(s"$source contains the absolute path $path:\n$contents")
    }
    if (!contents.contains("Path.fromBaseDirectory"))
      sys.error(s"$source does not use relative paths:\n$contents")
  }
}
