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

### What the first digits say about the holder

| Starts with | Holder | Type | Source |
| --- | --- | --- | --- |
| 1 to 4 | Individuals | `person` | [DL 14/2013][nif], article 4(2) |
| 45 | Individuals who don't live in Portugal, and whose income there is only taxed by final withholding | `person` | [DL 14/2013][nif], article 4(3) |
| 5 | *Pessoa coletiva*: companies, associations and other organisations | `legal_entity` | [Tax authority manual][at], page 7 |
| 6 | Central, regional and local public administration | `public_body` | [Tax authority manual][at], page 7 |
| 7 | Undivided estates, funds, and other entities that get their number from the tax authority | `other` | [DL 14/2013][nif], articles 11(2), 11(3) and 16(2) |
| 8 | Sole traders. This range is discontinued | `sole_trader` | [Banco de Portugal manual][bdp], page 7 |
| 90 or 91 | Condominiums and irregular companies | `other` | [Tax authority manual][at], page 7 |
| 98 | Non-residents, with or without a permanent establishment | `other` | [Tax authority manual][at], page 7 |
| 99 | Civil companies without legal personality | `other` | [Tax authority manual][at], page 7 |
| Any other 9 | Not explained | `unknown` | [DL 129/98][rnpc], article 13(2), allows 9 |

No number starts with 0.

## Where the meaning of 5, 6, 8 and 9 comes from

Article 13 of [DL 129/98][rnpc] says that numbers in the register of legal
entities start with 5, 6, 8 or 9. It leaves the meaning of each digit to a table
approved by an order of the Minister of Justice. We didn't find that order in
the official journal, so we use documents of public authorities that describe
the ranges:

- **The tax authority**, in its [manual for starting an activity][at], by the
  department that registers taxpayers, updated in September 2012. The copy we
  link to is on the site of an accountants' association, because we didn't find
  it on the tax authority's own site. It covers every range except 8.
- **Banco de Portugal**, the central bank, in its [credit register manual][bdp]
  of June 2014. It gives the same meanings for 5, 6, 90, 91 and 99, and is the
  source for 8. For 98 it says foreign entities and representations of
  international ones.
- **The OECD**, in its page about [Portuguese tax numbers][oecd]. We read it in a
  [document by the Argentine tax authority][afip] that reproduces it. It agrees
  on 5, 6, 90, 91, 98 and 99, and doesn't mention 8.

## What to keep in mind

- **5 doesn't mean a company.** It covers any *pessoa coletiva*. The official
  journal shows public bodies with it, such as the [municipality of
  Albufeira][albufeira], 503539473. That is why the type is `legal_entity`.
- **Sole traders now use their personal number.** Article 4(5) of
  [DL 14/2013][nif] says that starting a business doesn't give an individual a
  new number. A number that starts with 1 to 4 can belong to a sole trader, but
  we report it as `person`.

[nif]: https://diariodarepublica.pt/dr/legislacao-consolidada/decreto-lei/2013-108043706
[rnpc]: https://diariodarepublica.pt/dr/legislacao-consolidada/decreto-lei/1998-34526475
[tin]: https://taxation-customs.ec.europa.eu/document/download/d416448b-e055-472d-b0e0-4ffc07a7a407_en
[albufeira]: https://files.diariodarepublica.pt/gratuitos/2s/2012/03/2S055A0000S00.pdf
[at]: https://www.apeca.pt/docs/apeca-documentos/manual_oper_IA_2012.pdf
[bdp]: https://bplim.bportugal.pt/sites/default/files/manualdeprocedimentosdacrc.pdf
[oecd]: https://www.oecd.org/content/dam/oecd/en/topics/policy-issue-focus/aeoi/portugal-tin.pdf
[afip]: https://www.afip.gob.ar/InformacionFinancieradeSujetosnoResidentes/documentos/Estructuras-TIN-por-Pais.pdf
