"""Compares our verdicts with those of the python-stdnum library.

A difference is a hint that one of the two is wrong. The official source
decides which one, so differences are reported as warnings and never fail.

Usage: compare_with_stdnum.py verdicts.csv
"""

import csv
import sys
from collections import defaultdict

from stdnum import get_cc_module

MAX_SHOWN = 10


def main(path):
    verdicts = defaultdict(list)
    with open(path, newline="") as file:
        for country, number, valid in csv.reader(file):
            verdicts[country].append((number, valid == "true"))

    for country, numbers in sorted(verdicts.items()):
        module = get_cc_module(country.lower(), "vat")
        if module is None:
            print(f"::notice::{country}: python-stdnum doesn't support it")
            continue
        different = [
            (number, ours)
            for number, ours in numbers
            if module.is_valid(number) != ours
        ]
        print(f"{country}: {len(numbers)} numbers, {len(different)} differences")
        for number, ours in different[:MAX_SHOWN]:
            verdict = "valid" if ours else "invalid"
            print(f"::warning::{country} {number}: only we say it is {verdict}")


if __name__ == "__main__":
    main(sys.argv[1])
