import sbt.Keys._
import sbt._

import sbtcrossproject.Platform

object DummyPlatform extends Platform {
  def identifier: String = "dummy"
  def sbtSuffix: String  = "Dummy"

  def enable(project: Project): Project = project.settings(target := baseDirectory.value / "target")
}
