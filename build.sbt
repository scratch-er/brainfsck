name := "brainfsck"
version := "0.1.0"
scalaVersion := "2.13.16"

libraryDependencies ++= Seq(
  "org.chipsalliance" %% "chisel" % "7.0.0-RC2",
  "org.scalatest" %% "scalatest" % "3.2.19" % "test"
)

addCompilerPlugin("org.chipsalliance" % "chisel-plugin" % "7.0.0-RC2" cross CrossVersion.full)
