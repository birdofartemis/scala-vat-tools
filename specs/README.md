# Country specs

One YAML file per country, named after its ISO country code (`PT.yaml`). The
same file is used to validate and to generate numbers. The build checks every
file and turns it into Scala code, so a mistake in a file stops the build.

## Example

This country is made up:

```yaml
country: XB
prefix: XP                   # optional, the country code by default
name: Example VAT number
format:                      # the parts of the number, without the prefix
  - digits: 4
  - check: weighted-mod-11
    weights: [5, 4, 3, 2]
    ten: invalid
holders:                     # optional
  - type: person
    startsWith: [1, 2]
  - type: company
    startsWith: [5, 27]
sources:
  - title: Name of the official document
    url: https://example.com/law
    read: 2026-12-27
```

## Format

| Part | Meaning |
| --- | --- |
| `literal: U` | Exactly this text |
| `digits: 4` | This many digits |
| `letters: 2` | This many letters, A to Z |
| `check: ...` | One check digit, calculated from all the digits before it |

A country without an official check digit calculation has no `check`. Its
numbers are then reported with the confidence `Format` instead of `Checksum`.

### Check digit algorithms

**`weighted-mod-11`** multiplies each digit by its weight and adds the results.
The check digit is 11 minus the remainder of dividing the sum by 11, and 11
becomes 0. `ten` says what happens when the result is 10: `0` turns it into 0,
and `invalid` means that such numbers don't exist.

## Holders

| Type | Use it for |
| --- | --- |
| `person` | Individuals |
| `sole_trader` | Individuals registered as a business |
| `company` | Companies only |
| `public_body` | Public administration |
| `legal_entity` | Organisations in general, when the number doesn't tell companies from associations or public bodies |
| `other` | Anything else that the source describes |
| `unknown` | Valid numbers that no official source explains |

- When a file has `holders`, a number that matches none of them is invalid. Use
  `unknown` for starts that are valid but that no official source explains.
- When several starts match, the longest one wins. Above, 27 is a company even
  though 2 is a person.
- Leave `holders` out when the number doesn't say who it belongs to.

## Sources

At least one official source is required. Explain which rule comes from which
source in `docs/countries/<country>.md`.
