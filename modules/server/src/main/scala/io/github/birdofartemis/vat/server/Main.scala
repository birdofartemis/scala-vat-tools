package io.github.birdofartemis.vat.server

import ox.ExitCode
import ox.Ox
import ox.OxApp
import ox.never

/** Starts the server, and stops it cleanly when the process is told to end. */
object Main extends OxApp:

  def run(args: Vector[String])(using Ox): ExitCode =
    Config.from(sys.env) match
      case Left(problem) =>
        System.err.println(problem)
        ExitCode.Failure(1)
      case Right(config) =>
        Server(config).start()
        never
