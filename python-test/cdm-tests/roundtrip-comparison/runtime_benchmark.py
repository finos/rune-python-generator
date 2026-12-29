#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""Time reading, writing and validating CDM samples with one rune.runtime, and compare runs.

    python runtime_benchmark.py run <samples.tsv> <input-root> <passes> <result.json>
    python runtime_benchmark.py compare <summary.md> --base-label <label> \
        --base <result.json>... --other-label <label> --other <result.json>...

`run` is run with the interpreter of the environment the CDM wheel and the runtime under test
are installed in. It imports `finos`, then processes every sample in <samples.tsv> <passes>
times. In each pass, a sample is:

- read with `finos.rune_deserialize(..., validate_model=False)`;
- written with `rune_serialize(validate_model=False)`;
- validated with `validate_model(check_rune_constraints=True, raise_exc=False)`.

A sample that fails to read isn't written or validated, and its read time covers only the part
before the error. The first pass includes building the pydantic schemas. The result file holds
each sample's times for each pass and its outcome: the read result, a hash of the written JSON
and the number of validation errors.

`compare` reads the result files of two runtimes, each from one or more rounds, and writes a
markdown summary. It needs only the standard library.
"""
import argparse
import hashlib
import json
import logging
import platform
import resource
import statistics
import sys
import time
from importlib import metadata
from pathlib import Path

PHASES = ('read', 'write', 'validate')


def peak_memory_mb() -> float:
    peak = resource.getrusage(resource.RUSAGE_SELF).ru_maxrss
    # bytes on macOS, kilobytes on Linux
    return peak / 1e6 if sys.platform == 'darwin' else peak / 1e3


def run(samples: str, in_root: str, passes: int, result_file: str) -> None:
    # The runtime logs each failed condition, with the whole object
    logging.disable(logging.CRITICAL)
    start = time.perf_counter()
    import finos  # pylint: disable=import-outside-toplevel
    import_seconds = time.perf_counter() - start

    texts = {}
    with open(samples, encoding='utf-8') as rows:
        for line in rows:
            sample = line.rstrip('\n').split('\t')[1]
            source = Path(in_root) / sample
            if source.exists():
                texts[sample] = source.read_text(encoding='utf-8')

    times = {sample: {phase: [] for phase in PHASES} for sample in texts}
    outcomes = {}
    pass_seconds = []
    for _ in range(passes):
        pass_start = time.perf_counter()
        for sample, text in texts.items():
            outcome = {}
            start = time.perf_counter()
            try:
                model = finos.rune_deserialize(text, validate_model=False)
                outcome['read'] = 'ok'
            except Exception as error:  # pylint: disable=broad-except
                times[sample]['read'].append(time.perf_counter() - start)
                outcome['read'] = type(error).__name__
                outcomes[sample] = outcome
                continue
            times[sample]['read'].append(time.perf_counter() - start)

            start = time.perf_counter()
            try:
                written = model.rune_serialize(validate_model=False)
                outcome['write'] = hashlib.sha1(written.encode('utf-8')).hexdigest()
            except Exception as error:  # pylint: disable=broad-except
                outcome['write'] = type(error).__name__
            times[sample]['write'].append(time.perf_counter() - start)

            start = time.perf_counter()
            try:
                errors = model.validate_model(check_rune_constraints=True, raise_exc=False,
                                              strict=False)
                outcome['validate'] = len(errors)
            except Exception as error:  # pylint: disable=broad-except
                outcome['validate'] = type(error).__name__
            times[sample]['validate'].append(time.perf_counter() - start)
            outcomes[sample] = outcome
        pass_seconds.append(time.perf_counter() - pass_start)

    result = {
        'environment': {
            'rune.runtime': metadata.version('rune.runtime'),
            'pydantic': metadata.version('pydantic'),
            'python': platform.python_version(),
            'platform': platform.platform(),
        },
        'passes': passes,
        'import_seconds': import_seconds,
        'pass_seconds': pass_seconds,
        'peak_memory_mb': peak_memory_mb(),
        'times': times,
        'outcomes': outcomes,
    }
    Path(result_file).write_text(json.dumps(result), encoding='utf-8')
    print(f"rune.runtime {result['environment']['rune.runtime']}: {len(texts)} samples, "
          f"{passes} passes, {sum(pass_seconds):.1f} s, "
          f"peak memory {result['peak_memory_mb']:.0f} MB")


def phase_totals(result: dict, phase: str) -> list:
    '''The time a phase took in each pass, summed over the samples.'''
    totals = [0.0] * result['passes']
    for sample_times in result['times'].values():
        for index, seconds in enumerate(sample_times[phase]):
            totals[index] += seconds
    return totals


def fastest(results: list, phase: str) -> float:
    '''Each sample's fastest time over all passes and rounds, summed over the samples.'''
    total = 0.0
    for sample in results[0]['times']:
        values = [s for r in results for s in r['times'][sample][phase]]
        total += min(values) if values else 0.0
    return total


def span(values: list, unit: str, digits: int = 2) -> str:
    low, high = min(values), max(values)
    if round(low, digits) == round(high, digits):
        return f'{low:.{digits}f} {unit}'
    return f'{low:.{digits}f}–{high:.{digits}f} {unit}'


def change(base: list, other: list) -> str:
    if not statistics.mean(base):
        return ''
    ratio = statistics.mean(other) / statistics.mean(base) - 1
    return 'none' if abs(ratio) < 0.02 else f'{ratio:+.0%}'


def percentile(values: list, fraction: float) -> float:
    ordered = sorted(values)
    return ordered[min(len(ordered) - 1, int(fraction * len(ordered)))]


def describe(results: list) -> str:
    versions = sorted({r['environment']['rune.runtime'] for r in results})
    return ', '.join(versions)


def compare(summary: str, labels: tuple, base_files: list, other_files: list) -> None:
    base = [json.loads(Path(f).read_text(encoding='utf-8')) for f in base_files]
    other = [json.loads(Path(f).read_text(encoding='utf-8')) for f in other_files]
    samples = sorted(base[0]['times'])
    if any(sorted(r['times']) != samples for r in base + other):
        raise SystemExit('The result files cover different samples')

    rows = []

    def row(label: str, base_values: list, other_values: list, unit: str, digits: int = 2):
        rows.append(f'| {label} | {span(base_values, unit, digits)} | '
                    f'{span(other_values, unit, digits)} | {change(base_values, other_values)} |')

    row('Import of `finos`', [r['import_seconds'] for r in base],
        [r['import_seconds'] for r in other], 's')
    row('Whole run', [sum(r['pass_seconds']) for r in base],
        [sum(r['pass_seconds']) for r in other], 's', 1)
    row('Peak memory', [r['peak_memory_mb'] for r in base],
        [r['peak_memory_mb'] for r in other], 'MB', 0)
    row('Read, first pass (includes the schema build)',
        [phase_totals(r, 'read')[0] for r in base], [phase_totals(r, 'read')[0] for r in other],
        's', 1)
    for phase in PHASES:
        later = [t for r in base for t in phase_totals(r, phase)[1:]]
        later_other = [t for r in other for t in phase_totals(r, phase)[1:]]
        if later and later_other:
            row(f'{phase.capitalize()}, each later pass', later, later_other, 's')
    for phase in PHASES:
        row(f'{phase.capitalize()}, fastest time of each sample, summed',
            [fastest(base, phase)], [fastest(other, phase)], 's')

    read_fully = [s for s in samples
                  if all(r['outcomes'][s]['read'] == 'ok' for r in base + other)]
    ratios = []
    for sample in read_fully:
        base_best = min(t for r in base for t in r['times'][sample]['read'])
        other_best = min(t for r in other for t in r['times'][sample]['read'])
        if base_best:
            ratios.append(other_best / base_best)

    differences = [s for s in samples
                   if len({json.dumps(r['outcomes'][s], sort_keys=True)
                           for r in base + other}) > 1]
    read_counts = {}
    for sample in samples:
        kind = base[0]['outcomes'][sample]['read']
        read_counts[kind] = read_counts.get(kind, 0) + 1

    environment = base[0]['environment']
    lines = [
        '# rune.runtime benchmark',
        '',
        f'- Base: `{labels[0]}` (rune.runtime {describe(base)}), {len(base)} round(s)',
        f'- Other: `{labels[1]}` (rune.runtime {describe(other)}), {len(other)} round(s)',
        f"- Samples: {len(samples)}; {base[0]['passes']} passes per round",
        f"- Python {environment['python']}, pydantic {environment['pydantic']}, "
        f"{environment['platform']}",
        '',
        'A range is the lowest and highest value over the rounds (and, for a later pass, over '
        'the passes). The change compares the means.',
        '',
        '| | Base | Other | Change |',
        '|---|---|---|---|',
        *rows,
        '',
    ]
    if ratios:
        lines.append(f'Read time per sample, for the {len(ratios)} samples both runtimes read '
                     f'fully (fastest time, other / base): median '
                     f'×{statistics.median(ratios):.2f}, 90th percentile '
                     f'×{percentile(ratios, 0.9):.2f}.')
        lines.append('')
    lines.append('Read results on the base runtime: ' + ', '.join(
        f'{kind} {count}' for kind, count in sorted(read_counts.items(),
                                                    key=lambda item: -item[1])) + '.')
    lines.append('')
    if differences:
        lines.append(f'Samples whose outcome differs (read result, written JSON hash or number '
                     f'of validation errors): {len(differences)}.')
        lines.append('')
        lines.extend(f'- `{s}`' for s in differences[:50])
        if len(differences) > 50:
            lines.append(f'- and {len(differences) - 50} more')
    else:
        lines.append('Every sample has the same outcome on both runtimes and in every round: '
                     'the read result, a hash of the written JSON and the number of validation '
                     'errors.')
    Path(summary).write_text('\n'.join(lines) + '\n', encoding='utf-8')
    print('\n'.join(lines))


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.split('\n', 1)[0])
    commands = parser.add_subparsers(dest='command', required=True)
    run_command = commands.add_parser('run')
    run_command.add_argument('samples')
    run_command.add_argument('input_root')
    run_command.add_argument('passes', type=int)
    run_command.add_argument('result')
    compare_command = commands.add_parser('compare')
    compare_command.add_argument('summary')
    compare_command.add_argument('--base-label', default='base')
    compare_command.add_argument('--base', nargs='+', required=True)
    compare_command.add_argument('--other-label', default='other')
    compare_command.add_argument('--other', nargs='+', required=True)
    arguments = parser.parse_args()
    if arguments.command == 'run':
        run(arguments.samples, arguments.input_root, arguments.passes, arguments.result)
    else:
        compare(arguments.summary, (arguments.base_label, arguments.other_label), arguments.base,
                arguments.other)


if __name__ == '__main__':
    main()
