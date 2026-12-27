package io.github.birdofartemis.vat.core

import java.util.Locale

/** A two-letter ISO 3166 country code, always in upper case. */
opaque type CountryCode = String

object CountryCode:

  /** Any text is accepted. Codes without a spec are reported as unsupported
    * when they are used.
    */
  def apply(code: String): CountryCode = code.trim.toUpperCase(Locale.ROOT)

  extension (code: CountryCode) def value: String = code
