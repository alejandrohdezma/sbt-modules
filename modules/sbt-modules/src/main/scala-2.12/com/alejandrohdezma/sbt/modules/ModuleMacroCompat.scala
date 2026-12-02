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

import scala.language.experimental.macros
import scala.reflect.macros._

import sbt._

import com.alejandrohdezma.sbt.modules.ModulesPlugin.autoImport.packageIsModule
import sbtcrossproject.CrossProject
import sbtcrossproject.Platform

trait ModuleMacroCompat {

  /** Creates a new Project with `modules` as base directory.
    *
    * This is a macro that expects to be assigned directly to a `val`.
    *
    * The name of the val is used as the project ID and the name of its base directory inside `modules`.
    */
  def module: Project = macro Macros.projectMacroImpl

  /** Creates a new cross-project for the given platforms with `modules` as base directory.
    *
    * This is a macro that expects to be assigned directly to a `val`.
    *
    * The name of the val is used as the ID of the JVM project and the name of its base directory inside `modules`. See
    * [[CrossModule.apply]] for the layout.
    */
  def crossModule(platforms: Platform*): CrossProject = macro Macros.crossProjectMacroImpl

}

private[modules] class Macros(val c: blackbox.Context) {

  import c.universe._

  def projectMacroImpl: c.Expr[Project] = {

    val enclosingValName =
      KeyMacro.definingValName(
        c,
        n => s"""$n must be directly assigned to a val, such as `val x = $n`."""
      )

    val name = c.Expr[String](Literal(Constant(enclosingValName)))

    reify {
      Project(name.splice, file("modules") / name.splice).settings(packageIsModule := true)
    }
  }

  def crossProjectMacroImpl(platforms: c.Expr[Platform]*): c.Expr[CrossProject] = {

    val enclosingValName =
      KeyMacro.definingValName(
        c,
        n => s"""$n must be directly assigned to a val, such as `val x = $n(JVMPlatform)`."""
      )

    c.Expr[CrossProject](
      q"_root_.com.alejandrohdezma.sbt.modules.CrossModule($enclosingValName, _root_.scala.collection.Seq(..$platforms))"
    )
  }

}
