ThisBuild / scalaVersion := "2.13.18"

lazy val core = crossModule(JVMPlatform, DummyPlatform)

lazy val plugin = crossModule(JVMPlatform, DummyPlatform).dependsOn(core)

lazy val custom = crossProject(JVMPlatform, DummyPlatform)
  .crossType(CrossType.Pure)
  .withoutSuffixFor(DummyPlatform)
  .in(file("modules/custom"))
  .settings(packageIsModule := true)

lazy val outside = crossProject(JVMPlatform).in(file("outside"))

lazy val `jvm-only` = module.dependsOn(core.jvm)

lazy val docs = project.dependsOn(allModules)

TaskKey[Unit]("check", "Checks the projects created by crossModule") := {
  assert(core.jvm.id == "core", core.jvm.id)
  assert(core.projects(DummyPlatform).id == "coreDummy", core.projects(DummyPlatform).id)

  assert((core.jvm / packageIsModule).value)
  assert((core.projects(DummyPlatform) / packageIsModule).value)
  assert(!(core.jvm / publish / skip).value)
  assert(!(core.projects(DummyPlatform) / publish / skip).value)

  assert(custom.projects(DummyPlatform).id == "custom", custom.projects(DummyPlatform).id)
  assert((custom.jvm / packageIsModule).value)
  assert((custom.projects(DummyPlatform) / packageIsModule).value)

  assert(!(outside.jvm / packageIsModule).value)
  assert((outside.jvm / publish / skip).value)

  val metadata = moduleMetadata.value

  assert(metadata.keySet == Set("core", "plugin", "custom", "jvm-only"), metadata.keySet)
  assert(metadata("plugin").dependencies.map(_.name) == Set("core"), metadata("plugin"))
  assert(metadata("core").dependents.map(_.name) == Set("plugin", "jvm-only"), metadata("core"))
}
