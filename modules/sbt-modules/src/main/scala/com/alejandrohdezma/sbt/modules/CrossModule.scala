/*
 * Copyright 2020-2026 Alejandro Hernández <https://github.com/alejandrohdezma>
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

package com.alejandrohdezma.sbt.modules

import sbt._

import com.alejandrohdezma.sbt.modules.ModulesPlugin.autoImport.packageIsModule
import sbtcrossproject.CrossPlugin.autoImport._
import sbtcrossproject.CrossProject
import sbtcrossproject.Platform

/** Builds the cross-project returned by the [[ModulesPlugin.autoImport.crossModule crossModule]] macro. */
object CrossModule {

  /** Creates a `Pure` cross-project with `modules/<name>` as base directory.
    *
    * The JVM project (or the first platform if JVM is not among `platforms`) keeps `name` as its ID. Every other
    * platform gets the usual sbt-crossproject suffix (for example `<name>Native`).
    *
    * Every platform project has `packageIsModule := true`, so [[ModulesPlugin]] also adds its
    * `src/<config>/scala-<platform>` directory. To pick other `CrossProject.Builder` options, use sbt-crossproject's
    * `crossProject` directly, place it in `modules/<name>` and add `packageIsModule := true` to its settings.
    */
  def apply(name: String, platforms: Seq[Platform]): CrossProject =
    CrossProject(name, file("modules") / name)(platforms *)
      .crossType(CrossType.Pure)
      .withoutSuffixFor(if (platforms.contains(JVMPlatform)) JVMPlatform else platforms.head)
      .build()
      .settings(packageIsModule := true)

}
