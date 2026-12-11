import com.typesafe.tools.mima.core.ProblemFilters
import com.typesafe.tools.mima.core.*
import org.typelevel.sbt.gha.RefPredicate
import org.typelevel.sbt.gha.Ref
import org.scalafmt.sbt.ScalafmtPlugin.{globalInstance => Scalafmt}

Global / onChangedBuildSource := ReloadOnSourceChanges

lazy val buildInfoSettings: Seq[Setting[?]] = {
  val infoKeys = Seq[BuildInfoKey](
    name,
    BuildInfoKey.map(version)(kv => ("snapshot4sVersion", kv._2)),
    scalaVersion,
    sbtVersion,
    git.gitCurrentBranch,
    git.gitHeadCommit
  )

  Seq(
    buildInfoPackage := "snapshot4s",
    buildInfoKeys    := infoKeys
  )
}

lazy val scala3Version          = "3.3.8"
lazy val scala213Version        = "2.13.18"
lazy val sbt1PluginScalaVersion = "2.12.21"
lazy val sbt2PluginScalaVersion = "3.8.4"
lazy val millScalaVersion       = "3.8.4"

lazy val scalaVersions = Seq(
  scala3Version,
  scala213Version,
  sbt1PluginScalaVersion
)

lazy val sbt1Version = "1.11.7"
lazy val sbt2Version = "2.0.0-RC13"

def scalaReflect(scalaVersion: String): List[ModuleID] =
  if (scalaVersion.startsWith("3.")) Nil
  else List("org.scala-lang" % "scala-reflect" % scalaVersion)

inThisBuild(
  Seq(
    scalaVersion  := scala3Version,
    versionScheme := Some("early-semver"),
    organization  := "com.siriusxm",
    developers ++= List(
      tlGitHubDev("miciek", "Michał Płachta"),
      tlGitHubDev("majk-p", "Michał Pawlik"),
      tlGitHubDev("zainab-ali", "Zainab Ali")
    ),
    githubWorkflowOSes         := Seq("ubuntu-22.04", "windows-2025"),
    githubWorkflowJavaVersions := Seq(JavaSpec.temurin("17")),
    githubWorkflowPublishTargetBranches += RefPredicate.Equals(Ref.Branch("main")),
    // Git for Windows no longer bundles unzip, which sbt/setup-sbt needs on Windows.
    // See https://github.com/sbt/setup-sbt/issues/170
    githubWorkflowJobSetup ~= (_.flatMap { step =>
      if (step.name.contains("Setup sbt"))
        Seq(
          WorkflowStep.Run(
            List("choco install unzip -y --no-progress"),
            name = Some("Install unzip"),
            cond = Some("contains(runner.os, 'windows')")
          ),
          step
        )
      else Seq(step)
    }),
    ThisBuild / githubWorkflowBuild ~= (_.flatMap { step =>
      if (step.name.contains("Test")) {
        githubWorkflowTestSteps
      } else Seq(step)
    }),
    tlBaseVersion          := "0.2",
    tlUntaggedAreSnapshots := false,
    tlFatalWarnings        := sys.env.get("GITHUB_ACTIONS").contains("true"),
    tlCiHeaderCheck        := true,
    tlCiScalafmtCheck      := true,
    tlCiScalafixCheck      := true,
    tlJdkRelease           := Some(8),
    organizationName       := "SiriusXM",
    startYear              := Some(2024),
    licenses += License.Apache2
  )
)

lazy val root = (project in file("."))
  .aggregate(
    Seq[ProjectReference](docs, mill, pluginTests, pluginNativeTests) ++ multiPlatformModules
      .flatMap(
        _.projectRefs
      ): _*
  )
  .enablePlugins(NoPublishPlugin)

lazy val multiPlatformModules = Seq(pluginCore, plugin, hashing, core, weaver, munit, scalatest)

// Separate out JS / JVM and Native tests.
// The CI build for Windows can then exclude Native tests.
lazy val rootJsJvm = (project in file("rootJsJvm"))
  .aggregate(
    (Seq(docs, mill, pluginTests) ++ multiPlatformModules
      .flatMap(module =>
        module.filterProjects(Seq(VirtualAxis.jvm)) ++ module.filterProjects(Seq(VirtualAxis.js))
      ))
      .map(p => p: ProjectReference): _*
  )
  .enablePlugins(NoPublishPlugin)

lazy val rootNative = (project in file("rootNative"))
  .aggregate(
    (pluginNativeTests +: multiPlatformModules
      .flatMap(_.filterProjects(Seq(VirtualAxis.native))))
      .map(p => p: ProjectReference): _*
  )
  .enablePlugins(NoPublishPlugin)

lazy val githubWorkflowTestSteps: Seq[WorkflowStep] = Seq(
  WorkflowStep.Run(
    List("sbt '++ ${{ matrix.scala }}' 'rootJsJvm / test'"),
    name = Some("Test JS JVM")
  ),
  // Native tests fail on Windows due to insufficient heap space.
  // Skip tests and native scripted tests.
  WorkflowStep.Run(
    commands = List("sbt '++ ${{ matrix.scala }}' 'rootNative / test'"),
    name = Some("Test Native"),
    cond = Some("!contains(runner.os, 'windows')")
  ),
  WorkflowStep
    .Run(
      List("sbt 'rootJsJvm / scripted'"),
      name = Some("Scripted tests")
    ),
  WorkflowStep
    .Run(
      List("sbt 'rootNative / scripted'"),
      name = Some("Scripted Native tests"),
      cond = Some("!contains(runner.os, 'windows')")
    )
)

lazy val pluginSettings = Seq(
  sbtPluginPublishLegacyMavenStyle := false,
  scriptedLaunchOpts               := {
    scriptedLaunchOpts.value ++
      Seq("-Xmx1024M", "-Dplugin.version=" + version.value)
  },
  scriptedBufferLog             := false,
  pluginCrossBuild / sbtVersion := {
    scalaBinaryVersion.value match {
      case "2.12" => sbt1Version
      case _      => sbt2Version
    }
  }
)

lazy val hashing = (projectMatrix in file("modules/hashing"))
  .settings(
    name := "snapshot4s-hashing",
    libraryDependencies ++= Seq(
      "org.typelevel" %%% "weaver-cats"       % Versions.weaver % Test,
      "org.typelevel" %%% "weaver-scalacheck" % Versions.weaver % Test
    ),
    mimaPreviousArtifacts := Set.empty
  )
  .jvmPlatform(scalaVersions = scalaVersions)
  .jsPlatform(scalaVersions = scalaVersions)
  .nativePlatform(scalaVersions = scalaVersions)

lazy val sharedJvmNativeSettings = Seq(
  libraryDependencies += "com.lihaoyi" %%% "os-lib" % Versions.oslib,
  (Compile / unmanagedSourceDirectories) += (Compile / scalaSource).value.getParentFile / "scalajvmnative"
)

lazy val core = (projectMatrix in file("modules/core"))
  .settings(
    name := "snapshot4s-core",
    libraryDependencies ++= Seq(
      "com.lihaoyi"   %%% "pprint"                   % Versions.pprint,
      "org.typelevel" %%% "weaver-cats"              % Versions.weaver % Test,
      "org.scalameta" %%% "munit"                    % Versions.munit  % Test,
      "org.typelevel"  %% "scalac-compat-annotation" % Versions.scalacCompatAnnotation
    ) ++ scalaReflect(scalaVersion.value),
    mimaPreviousArtifacts := Set.empty
  )
  .dependsOn(hashing)
  .jvmPlatform(
    scalaVersions = scalaVersions,
    sharedJvmNativeSettings
  )
  .jsPlatform(
    scalaVersions = scalaVersions,
    // module support is required to run tests
    Test / scalaJSLinkerConfig ~= { _.withModuleKind(ModuleKind.CommonJSModule) }
  )
  .nativePlatform(
    scalaVersions = scalaVersions,
    sharedJvmNativeSettings
  )

lazy val munit = (projectMatrix in file("modules/munit"))
  .settings(
    name := "snapshot4s-munit",
    libraryDependencies ++= Seq(
      "org.scalameta" %%% "munit"       % Versions.munit,
      "org.typelevel" %%% "weaver-cats" % Versions.weaver % Test
    ),
    mimaPreviousArtifacts := Set.empty
  )
  .dependsOn(core)
  .jvmPlatform(scalaVersions = scalaVersions)
  .jsPlatform(scalaVersions = scalaVersions)
  .nativePlatform(scalaVersions = scalaVersions)

lazy val weaver = (projectMatrix in file("modules/weaver"))
  .settings(
    name := "snapshot4s-weaver",
    libraryDependencies ++= Seq(
      "org.typelevel" %%% "weaver-cats" % Versions.weaver,
      "org.scalameta" %%% "munit"       % Versions.munit
    ),
    mimaPreviousArtifacts := Set.empty
  )
  .dependsOn(core)
  .jvmPlatform(scalaVersions = scalaVersions)
  .jsPlatform(scalaVersions = scalaVersions)
  .nativePlatform(scalaVersions = scalaVersions)

lazy val scalatest = (projectMatrix in file("modules/scalatest"))
  .settings(
    name := "snapshot4s-scalatest",
    libraryDependencies ++= Seq(
      "org.scalatest" %%% "scalatest-core" % Versions.scalatest,
      "org.typelevel" %%% "weaver-cats"    % Versions.weaver % Test
    ),
    mimaPreviousArtifacts := Set.empty
  )
  .dependsOn(core)
  .jvmPlatform(scalaVersions = scalaVersions)
  .jsPlatform(scalaVersions = scalaVersions)
  .nativePlatform(scalaVersions = scalaVersions)

// This filter finds the libraries required by the scripted tests.
lazy val scriptedScopeFilter = ScopeFilter(
  inProjects(
    Seq(hashing, core, weaver, munit, scalatest).flatMap(_.projectRefs): _*
  )
)

lazy val pluginCore = (projectMatrix in (file("modules/plugin-core")))
  .dependsOn(hashing)
  .settings(
    name                  := "snapshot4s-plugin-core",
    mimaPreviousArtifacts := Set.empty
  )
  .jvmPlatform(scalaVersions = scalaVersions)

lazy val plugin = (projectMatrix in (file("modules/plugin")))
  .enablePlugins(SbtPlugin, BuildInfoPlugin)
  .dependsOn(pluginCore)
  .settings(
    name := "sbt-snapshot4s",
    buildInfoSettings,
    pluginSettings,
    testFrameworks += new TestFramework("weaver.framework.CatsEffect"),
    mimaPreviousArtifacts := Set.empty,
    scriptedDependencies  := {
      scriptedDependencies.value
      publishLocal.all(scriptedScopeFilter).value
    }
  )
  .jvmPlatform(scalaVersions = Seq(sbt1PluginScalaVersion, sbt2PluginScalaVersion))

lazy val mill = (project in (file("modules/mill")))
  .enablePlugins(BuildInfoPlugin)
  .dependsOn(pluginCore.jvm(scalaVersion = scala3Version))
  .settings(
    name := "mill-snapshot4s",
    // Embed the Mill version into the artifact name, following Mill plugin conventions
    // This produces an artifact named mill-snapshot4s_mill1_3
    crossVersion := CrossVersion.binaryWith("mill1_", ""),
    buildInfoSettings,
    buildInfoKeys += BuildInfoKey
      .map(Test / resourceDirectory)(kv => ("testResourceDirectory", kv._2)),
    mimaPreviousArtifacts := Set.empty,
    // Mill is compiled using Scala 3.8.
    scalaVersion := millScalaVersion,
    // Scala 3.8 drops support of JDK 8 and 11.
    tlJdkRelease := Some(17),
    libraryDependencies ++= Seq(
      "com.lihaoyi"    %% "mill-libs"    % Versions.mill,
      "com.lihaoyi"    %% "mill-testkit" % Versions.mill   % Test,
      "org.typelevel" %%% "weaver-cats"  % Versions.weaver % Test
    ),
    excludeDependencies ++= {
      // mill-libs transitively pulls both _2.13 and _3 builds of
      // scala-collection-compat and scala-xml. Exclude the _2.13
      // libs.
      Seq(
        ExclusionRule(
          "org.scala-lang.modules",
          "scala-collection-compat_2.13"
        ),
        ExclusionRule("org.scala-lang.modules", "scala-xml_2.13")
      )
    },
    publishLocal := {
      // unit tests depend on the snapshot4s-weaver artifact
      (core.jvm(scala3Version) / publishLocal).value
      (hashing.jvm(scala3Version) / publishLocal).value
      (weaver.jvm(scala3Version) / publishLocal).value
      publishLocal.value
    },
    Test / test := (Test / test).dependsOn(publishLocal).value,
    // Separate the test classpath from SBT's classpath
    Test / fork := true
  )

// These scripted tests depend on plugins that do not yet support SBT 2 (scalajs and sbt-typelevel)
// Once their dependencies support SBT 2, these tests can be incorporated into the plugin module.
lazy val pluginTests = (project in (file("modules/plugin-sbt1-tests")))
  .enablePlugins(ScriptedPlugin)
  .dependsOn(hashing.jvm(sbt1PluginScalaVersion))
  .dependsOn(plugin.jvm(sbt1PluginScalaVersion))
  .settings(
    name         := "plugin-sbt1-tests",
    scalaVersion := sbt1PluginScalaVersion,
    pluginSettings,
    mimaPreviousArtifacts := Set.empty,
    scriptedDependencies  := {
      scriptedDependencies.value
      publishLocal.all(scriptedScopeFilter).value
    }
  )

// These scripted tests depend on Scala Native.
// They do not yet support SBT 2 and should not be run on Windows.
lazy val pluginNativeTests = (project in (file("modules/plugin-sbt1-native-tests")))
  .enablePlugins(ScriptedPlugin)
  .dependsOn(hashing.jvm(sbt1PluginScalaVersion))
  .dependsOn(plugin.jvm(sbt1PluginScalaVersion))
  .settings(
    name         := "plugin-sbt1-native-tests",
    scalaVersion := sbt1PluginScalaVersion,
    pluginSettings,
    mimaPreviousArtifacts := Set.empty,
    scriptedDependencies  := {
      scriptedDependencies.value
      publishLocal.all(scriptedScopeFilter).value
    }
  )

def latestStableVersion = {
  import scala.sys.process._
  "git -c versionsort.suffix=- tag --list --sort=-version:refname".!!.split("\n").toList
    .map(_.trim)
    .find(_.startsWith("v"))
    .map(_.replace("v", ""))
}

lazy val docs = project
  .in(file("docs"))
  .settings(
    tlMimaPreviousVersions := Set.empty,
    mdocIn                 := new File("docs/markdown/"),
    mdocOut                := new File("website/docs"),
    mdocVariables          := Map(
      "LATEST_STABLE_VERSION" -> latestStableVersion.getOrElse(version.value)
    ),
    fork := false, // Without this set to false mdoc would mess up it's paths and stop working
    libraryDependencies += "org.scalatest" %%% "scalatest" % Versions.scalatest
  )
  .dependsOn(
    core.jvm(scala3Version),
    weaver.jvm(scala3Version),
    munit.jvm(scala3Version),
    scalatest.jvm(scala3Version)
  )
  .enablePlugins(MdocPlugin, NoPublishPlugin)

addCommandAlias(
  "formatAll",
  List(
    "scalafmtAll",
    "scalafmtSbt",
    "scalafixAll"
  ).mkString(" ; ")
)

addCommandAlias(
  "validateFormatting",
  List(
    "scalafmtCheckAll",
    "scalafmtSbtCheck",
    "scalafixAll --check"
  ).mkString(" ; ")
)

addCommandAlias(
  "validate",
  List(
    "clean",
    "headerCheck",
    "Test/compile",
    "docs/mdoc --check",
    "hashing/test",
    "core/test",
    "munit/test",
    "weaver/test",
    "plugin/test",
    "docs/test",
    "scripted",
    "mimaReportBinaryIssues"
  ).mkString(" ; ")
)

addCommandAlias(
  "release",
  List(
    "package",
    "publish"
  ).mkString(" ; ")
)
