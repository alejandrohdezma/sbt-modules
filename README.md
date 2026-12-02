# SBT plugin that simplifies modules creation

```diff
- publish / skip := true
- 
lazy val docs = project
-  .settings(publish / skip := true)
-  .dependsOn(allProjects: _*)
+  .dependsOn(allModules)
  .in(file("docs"))

+ lazy val `my-library-core` = module
- lazy val core = project
-   .in(file("modules/core"))
-   .settings(name := "my-library-core")

+ lazy val `my-library-plugin` = module 
- lazy val plugin = project
-   .in(file("modules/plugin"))
-   .settings(name := "my-library-plugin")
-   .dependsOn(core)
+   .dependsOn(`my-library-core`)
-
- lazy val allProjects: Seq[ClasspathDep[ProjectReference]] = Seq(
-   core,
-   plugin
- )
```

## Installation

Add the following line to your `plugins.sbt` file:

```sbt
addSbtPlugin("com.alejandrohdezma" % "sbt-modules" % "0.7.0")
```

The same coordinate is published for both **sbt 1.x** (Scala 2.12) and **sbt 2.x** (Scala 3).

## Usage

Use `module` instead of `project` to create your SBT modules. Unlike `project`, `module` expects your modules to live in `modules` folder and uses the name of the variable for the project's ID and base folder (just like `project` does).

For example, the following SBT configuration:

```sbt
lazy val `my-library-core` = module

lazy val `my-library-plugin` = module.dependsOn(`my-library-core`) 
```

Would expect the following directory structure:

```
.
+-- modules
|   +-- my-library-core
|       +-- src
|   +-- my-library-plugin
|       +-- src
+-- build.sbt
+-- project
```

### Cross-building modules for other platforms with `crossModule`

Use `crossModule` instead of `module` to build a module for several platforms (JVM, Scala Native, Scala.js) with [sbt-crossproject](https://github.com/portable-scala/sbt-crossproject). Add the plugin for each non-JVM platform to your `plugins.sbt`, for example:

```sbt
addSbtPlugin("org.portable-scala" % "sbt-scala-native-crossproject" % "1.4.0")
```

Then create the module with the platforms it targets:

```sbt
lazy val `my-library-core` = crossModule(JVMPlatform, NativePlatform)
  .settings(libraryDependencies += "org.typelevel" %%% "cats-core" % "2.13.0")

lazy val `my-library-http4s` = crossModule(JVMPlatform, NativePlatform)
  .dependsOn(`my-library-core`)

lazy val `my-library-circe` = module.dependsOn(`my-library-core`.jvm)
```

`crossModule` uses the `Pure` layout, so the sources stay where `module` expects them. Code that only compiles on one platform goes in a `scala-<platform>` directory:

```
.
+-- modules
|   +-- my-library-core
|       +-- src
|           +-- main
|               +-- scala          # shared by every platform
|               +-- scala-jvm      # JVM only
|               +-- scala-native   # Scala Native only
```

The JVM project keeps the name of the variable as its ID (`my-library-core`). The other platforms get a suffix (`my-library-coreNative`). Every platform project has `packageIsModule := true`, so all of them are published. In [`moduleMetadata`](#modulemetadata-task-key), they appear as one module.

`crossModule` always uses the `Pure` layout and keeps the plain ID for the JVM project. To pick another `crossType` or `withoutSuffixFor`, use sbt-crossproject's `crossProject` directly, place it inside `modules` and set `packageIsModule := true`. It then gets the same `scala-<platform>` directories and publishing behavior as `crossModule`:

```sbt
lazy val `my-library-core` = crossProject(JVMPlatform, NativePlatform)
  .crossType(CrossType.Full)
  .withoutSuffixFor(NativePlatform)
  .in(file("modules/my-library-core"))
  .settings(packageIsModule := true)
```

### Retrieveing all modules created with `module`

`sbt-modules` creates a special variable called `allModules` that aggregates all the modules created with `module`, so you can pass it along as a dependency to other projects in your build, like:

```sbt
lazy val documentation = project.dependsOn(allModules)

lazy val `my-library-core` = module

lazy val `my-library-plugin` = module.dependsOn(`my-library-core`)
```

> Important ‼️ The `allModules` variable is created by listing all the directories in the `modules` directory so ensure: (1) that all your modules have a corresponding directory inside `modules` and (2) that there are no directories inside `modules` that aren't a module.

### `packageIsModule` setting

Every project created with `module` has an `packageIsModule` setting key automatically set to `true`. Regular projects and the root project have it set to `false`. This can be used by other plugins to detect which projects are modules.

### Auto-`publish / skip`

Forget about setting `publish / skip := true` again. Adding this plugin to your build will disable publishing for all the projects in the build (including the auto-generated root plugin), except for those created with `module`.

The behavior is driven by the `packageIsModule` setting: projects with `packageIsModule := true` will have `publish / skip := false` (i.e., they will be published), while all others will have `publish / skip := true`. Other plugins that depend on `ModulesPlugin` can override `publish / skip` based on `packageIsModule` to implement custom publishing logic.

If you want to exclude any module from publishing you can always add `.settings(publish / skip := true)`.

Example:

```sbt
// Will not be published
lazy val documentation = project.dependsOn(allModules)

// Will be published
lazy val `my-library-plugin` = module.dependsOn(`my-library-core`)

// Will be published
lazy val `my-library-core` = module

// Will not be published
lazy val `my-library-util` = module.settings(publish / skip := true)
```

### `moduleMetadata` task key

The `moduleMetadata` task key provides a `Map[String, ModuleMetadata]` containing metadata for all modules in the build. Each `ModuleMetadata` includes:

- `version`: the module's version (from the SBT `version` setting)
- `dependencies`: the modules this module directly depends on, each a `ModuleDependency` carrying the `dependsOn` edge's configuration (e.g. `"compile"`, `"test"`)
- `dependents`: the modules that directly depend on this module, each a `ModuleDependency` with the incoming edge's configuration
- `transitiveDependencies`: names of all modules this module transitively depends on
- `transitiveDependents`: names of all modules that transitively depend on this module

This is useful for plugins that need to inspect the module dependency graph, for example to implement cascading version bumps or detect affected modules.

You can also call `ModuleMetadata.from(state)` directly in SBT commands where `State` is available.

[github-action]: https://github.com/alejandrohdezma/sbt-modules/actions
[github-action-badge]: https://img.shields.io/endpoint.svg?url=https%3A%2F%2Factions-badge.atrox.dev%2Falejandrohdezma%2Fsbt-modules%2Fbadge%3Fref%3Dmaster&style=flat

[maven]: https://search.maven.org/search?q=g:%20com.alejandrohdezma%20AND%20a:sbt-modules
[maven-badge]: https://maven-badges.herokuapp.com/maven-central/com.alejandrohdezma/sbt-modules/badge.svg?kill_cache=1

[steward]: https://scala-steward.org
[steward-badge]: https://img.shields.io/badge/Scala_Steward-helping-brightgreen.svg?style=flat&logo=data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAA4AAAAQCAMAAAARSr4IAAAAVFBMVEUAAACHjojlOy5NWlrKzcYRKjGFjIbp293YycuLa3pYY2LSqql4f3pCUFTgSjNodYRmcXUsPD/NTTbjRS+2jomhgnzNc223cGvZS0HaSD0XLjbaSjElhIr+AAAAAXRSTlMAQObYZgAAAHlJREFUCNdNyosOwyAIhWHAQS1Vt7a77/3fcxxdmv0xwmckutAR1nkm4ggbyEcg/wWmlGLDAA3oL50xi6fk5ffZ3E2E3QfZDCcCN2YtbEWZt+Drc6u6rlqv7Uk0LdKqqr5rk2UCRXOk0vmQKGfc94nOJyQjouF9H/wCc9gECEYfONoAAAAASUVORK5CYII=
