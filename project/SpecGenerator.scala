import _root_.io.github.birdofartemis.vat.speccompiler.SpecCompiler
import sbt.*

object SpecGenerator:

  /** Writes the Scala code for a folder of country YAML files. Fails the build,
    * listing every problem, when a file is wrong.
    */
  def generate(
      folder: File,
      outputFolder: File,
      objectName: String
  ): Seq[File] =
    SpecCompiler.compile(folder.toPath, objectName) match
      case Right(code) =>
        val output = outputFolder / s"$objectName.scala"
        IO.write(output, code)
        Seq(output)
      case Left(errors) =>
        throw new MessageOnlyException(
          errors.mkString("The country specs have errors:\n", "\n", "")
        )
