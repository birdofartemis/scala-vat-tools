# Portugal

Portugal uses the tax number, the *Número de Identificação Fiscal* (NIF), as
the VAT number, with the prefix `PT`. Companies and other registered entities
use their *Número de Identificação de Pessoa Coletiva* (NIPC) as their NIF.

| | |
| --- | --- |
| Example | `PT 299999998` |
| Confidence | `Checksum` |
| Spec | [`specs/PT.yaml`](../../specs/PT.yaml) |
| Sources read | 2026-12-27 |

## Rules

### Nine digits, and the last one is a check digit

> O NIF a atribuir às pessoas singulares, sejam cidadãos nacionais ou
> estrangeiros, é um número composto por nove dígitos, sendo os oito primeiros
> sequenciais e o último um dígito de controlo.

Source: [DL 14/2013][nif], article 4(1), for individuals. Article 11(3) applies
the same rule to numbers that start with 7. For registered entities, article
13(2) of [DL 129/98][rnpc] says that the NIPC has nine digits.

### How the check digit is calculated

1. Multiply the first eight digits by 9, 8, 7, 6, 5, 4, 3 and 2, and add the
   results.
2. Divide the sum by 11 and take the remainder.
3. The check digit is 11 minus the remainder. If that gives 10 or 11, it is 0.

The source gives `299999998` as an example. The sum is 333, the remainder is 3
and the check digit is 8.

Source: European Commission, [TIN Algorithms (Public)][tin], version 7.00 of 22
November 2024, section 2.22. The Portuguese laws mention the check digit, but
don't explain how to calculate it.

### What the first digit says about the holder

| Starts with | Holder | Type | Source |
| --- | --- | --- | --- |
| 1 to 4 | Individuals | `person` | [DL 14/2013][nif], article 4(2) |
| 45 | Individuals who don't live in Portugal, and whose income there is only taxed by final withholding | `person` | [DL 14/2013][nif], article 4(3) |
| 7 | Undivided estates, funds, and other entities that get their number from the tax authority | `other` | [DL 14/2013][nif], articles 11(2), 11(3) and 16(2) |
| 5, 6, 8 or 9 | Entities in the register of legal entities (RNPC) | `unknown` | [DL 129/98][rnpc], article 13(2) |

No number starts with 0.

## Why 5, 6, 8 and 9 are `unknown`

Many websites say that 5 means a company, 6 a public body, 8 a sole trader and 9
other entities. We don't use that list, for two reasons:

- **No official source was found.** Article 13(3) of [DL 129/98][rnpc] says that
  the meaning is in a table approved by an order of the Minister of Justice. The
  official journal lists the acts that implement this law, and none of them
  is about that table.
- **It isn't reliable.** The official journal shows public bodies whose number
  starts with 5, such as the [municipality of Albufeira][albufeira], 503539473.

If you find the table, please open an issue.

[nif]: https://diariodarepublica.pt/dr/legislacao-consolidada/decreto-lei/2013-108043706
[rnpc]: https://diariodarepublica.pt/dr/legislacao-consolidada/decreto-lei/1998-34526475
[tin]: https://taxation-customs.ec.europa.eu/document/download/d416448b-e055-472d-b0e0-4ffc07a7a407_en
[albufeira]: https://files.diariodarepublica.pt/gratuitos/2s/2012/03/2S055A0000S00.pdf
