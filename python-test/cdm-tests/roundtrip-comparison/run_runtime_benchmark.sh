#!/bin/bash
#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

# Time reading, writing and validating CDM samples with two rune.runtime versions, using the
# CDM Python wheel and the sample list of a round-trip comparison run.
#
# Usage (from the project root):
#   python-test/cdm-tests/roundtrip-comparison/run_runtime_benchmark.sh \
#       <work-dir> <base-runtime> <other-runtime> [<passes> [<rounds>]]
#
#   <work-dir>       the <work-dir> of a finished run_roundtrip_comparison.sh run
#   <base-runtime>   the runtime to compare against, as a pip requirement: a release
#                    (rune.runtime==3.2.0), a git ref
#                    (git+https://github.com/finos/rune-python-runtime@main) or a local checkout
#   <other-runtime>  the runtime under test, in the same form
#   <passes>         how many times each round processes every sample (default 3)
#   <rounds>         how many times each runtime is run, alternating between them (default 2)
#
# Each runtime is installed in its own virtual environment, with the CDM wheel installed
# without its dependencies, so both use the same generated CDM Python.
#
# Writes <work-dir>/benchmark/summary.md, with one result-<base|other>-<round>.json per run.
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
if [[ $# -lt 3 || $# -gt 5 ]]; then
    sed -n '/^# Usage/,/^# Writes/p' "$0" | sed 's/^# \{0,1\}//' >&2
    exit 1
fi
WORK="$(cd "$1" && pwd)"; BASE="$2"; OTHER="$3"; PASSES="${4:-3}"; ROUNDS="${5:-2}"
WHEEL="$(ls "$WORK"/wheel/*.whl 2>/dev/null | head -1)"
[[ -n "$WHEEL" && -f "$WORK/samples.tsv" ]] || {
    echo "$WORK has no CDM wheel or samples.tsv: run run_roundtrip_comparison.sh first" >&2
    exit 1
}
if [[ -d "$WORK/function-documents" ]]; then
    INPUT="$WORK/function-documents"
else
    INPUT="$WORK/cdm/rosetta-source/src/main/resources"
fi
BENCH="$WORK/benchmark"
rm -rf "$BENCH"; mkdir -p "$BENCH"

# A Python without any active virtual environment, so the new ones are clean
PYEXE="$(env -u VIRTUAL_ENV PATH="$(echo "$PATH" | sed -E 's|[^:]*/\.?[a-z]*pyenv/bin:?||g')" \
    bash -c 'command -v python3')"
for SIDE in base other; do
    if [[ "$SIDE" == base ]]; then REQUIREMENT="$BASE"; else REQUIREMENT="$OTHER"; fi
    echo "***** installing $REQUIREMENT ($SIDE)"
    "$PYEXE" -m venv "$BENCH/venv-$SIDE"
    "$BENCH/venv-$SIDE/bin/python" -m pip -q install --upgrade pip
    "$BENCH/venv-$SIDE/bin/python" -m pip -q install "$REQUIREMENT"
    "$BENCH/venv-$SIDE/bin/python" -m pip -q install --no-deps "$WHEEL"
    "$BENCH/venv-$SIDE/bin/python" -m pip freeze > "$BENCH/requirements-$SIDE.txt"
done

for ROUND in $(seq 1 "$ROUNDS"); do
    for SIDE in base other; do
        echo "***** round $ROUND, $SIDE"
        (cd "$BENCH" && "$BENCH/venv-$SIDE/bin/python" -I "$HERE/runtime_benchmark.py" run \
            "$WORK/samples.tsv" "$INPUT" "$PASSES" "$BENCH/result-$SIDE-$ROUND.json")
    done
done

echo "***** comparing"
python3 -I "$HERE/runtime_benchmark.py" compare "$BENCH/summary.md" \
    --base-label "$BASE" --base "$BENCH"/result-base-*.json \
    --other-label "$OTHER" --other "$BENCH"/result-other-*.json
echo "***** results in $BENCH"
