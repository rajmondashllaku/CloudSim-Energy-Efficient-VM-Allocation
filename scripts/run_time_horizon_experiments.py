#!/usr/bin/env python3
"""Run replicated THR+RS vs energy-aware simulations over multiple horizons."""

import csv
import re
import shutil
import statistics
import subprocess
import time
from collections import defaultdict
from pathlib import Path


PROJECT_ROOT = Path(__file__).resolve().parents[1]
JAVA = shutil.which("java") or r"C:\Program Files\JetBrains\PyCharm 2025.2.1.1\jbr\bin\java.exe"
CLASSPATH = ";".join(
    [
        str(PROJECT_ROOT / "modules" / "cloudsim" / "target" / "classes"),
        str(PROJECT_ROOT / "modules" / "cloudsim-examples" / "target" / "classes"),
    ]
)
OUTPUT_DIR = PROJECT_ROOT / "time-horizon-results"
HORIZONS_HOURS = [6, 12, 24, 48, 72]
TRIAL_SEEDS = [11, 22, 33]
THRESHOLD = 0.8

METRICS = {
    "energy_kwh": (r"Energy consumption: ([\d.]+) kWh", float),
    "migrations": (r"Number of VM migrations: (\d+)", int),
    "overall_sla_violation_pct": (r"Overall SLA violation: ([\d.]+)%", float),
    "completed_cloudlets": (r"Completed cloudlets: (\d+)/\d+", int),
    "mean_finished_cloudlet_time_sec": (
        r"Mean finished-cloudlet completion time: ([\d.]+) sec",
        float,
    ),
    "initial_allocation_failures": (r"Initial VM allocation failures: (\d+)", int),
    "mean_requested_cpu_pct": (r"Mean requested CPU utilization: ([\d.]+)%", float),
    "peak_requested_cpu_pct": (r"Peak requested CPU utilization: ([\d.]+)%", float),
    "host_utilization_cv": (
        r"Host mean-utilization coefficient of variation: ([\d.]+)",
        float,
    ),
}


def extract_metrics(output: str) -> dict:
    result = {}
    for name, (pattern, converter) in METRICS.items():
        match = re.search(pattern, output)
        if not match:
            raise RuntimeError(f"Missing metric {name!r} in simulation output")
        result[name] = converter(match.group(1))
    return result


def run_one(policy: str, horizon_hours: int, seed: int) -> tuple[dict, str, float]:
    main_class = (
        "org.cloudbus.cloudsim.examples.power.random.ThrRsBaselineQuiet"
        if policy == "THR+RS"
        else "org.cloudbus.cloudsim.examples.power.random.EnergyEfficientThrRs"
    )
    args = [
        JAVA,
        f"-Dcloudsim.simulation.limit.seconds={horizon_hours * 3600}",
        f"-Dcloudsim.cloudlet.seed={seed}",
        "-cp",
        CLASSPATH,
        main_class,
        str(THRESHOLD),
    ]
    started = time.perf_counter()
    process = subprocess.run(
        args,
        cwd=PROJECT_ROOT,
        check=True,
        capture_output=True,
        text=True,
        timeout=180,
    )
    wall_seconds = time.perf_counter() - started
    return extract_metrics(process.stdout), process.stdout, wall_seconds


def write_csv(path: Path, rows: list[dict]) -> None:
    if not rows:
        raise RuntimeError(f"No rows to write to {path}")
    with path.open("w", newline="", encoding="utf-8-sig") as file:
        writer = csv.DictWriter(file, fieldnames=list(rows[0]))
        writer.writeheader()
        writer.writerows(rows)


def main() -> None:
    if not Path(JAVA).is_file():
        raise FileNotFoundError(f"Java executable not found: {JAVA}")
    for target in (
        PROJECT_ROOT / "modules" / "cloudsim" / "target" / "classes",
        PROJECT_ROOT / "modules" / "cloudsim-examples" / "target" / "classes",
    ):
        if not target.exists():
            raise FileNotFoundError(f"Compiled CloudSim classes not found: {target}")

    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    trial_rows = []
    log_lines = [
        "Replicated time-horizon experiment",
        f"Horizons (hours): {', '.join(map(str, HORIZONS_HOURS))}",
        f"Trials per policy/horizon: {len(TRIAL_SEEDS)}",
        f"Workload seeds: {', '.join(map(str, TRIAL_SEEDS))}",
        f"New policy threshold: {THRESHOLD}",
        "Cloudlet length remains fixed at 216,000,000 MI.",
        "",
    ]
    total_runs = len(HORIZONS_HOURS) * len(TRIAL_SEEDS) * 2
    run_number = 0
    for horizon in HORIZONS_HOURS:
        for seed in TRIAL_SEEDS:
            for policy in ("THR+RS", "Energy-efficient"):
                run_number += 1
                print(
                    f"[{run_number}/{total_runs}] {policy}, {horizon} h, seed {seed}",
                    flush=True,
                )
                metrics, output, wall_seconds = run_one(policy, horizon, seed)
                trial_rows.append(
                    {
                        "policy": policy,
                        "threshold": THRESHOLD,
                        "horizon_hours": horizon,
                        "trial_seed": seed,
                        **metrics,
                        "wall_runtime_seconds": round(wall_seconds, 4),
                    }
                )
                log_lines.extend(
                    [
                        f"=== {policy} | {horizon} h | seed {seed} ===",
                        output.rstrip(),
                        "",
                    ]
                )

    write_csv(OUTPUT_DIR / "CloudSim_Time_Horizon_Trials.csv", trial_rows)
    (OUTPUT_DIR / "CloudSim_Time_Horizon_Run_Log.txt").write_text(
        "\n".join(log_lines), encoding="utf-8"
    )

    grouped = defaultdict(list)
    for row in trial_rows:
        grouped[(row["policy"], row["horizon_hours"])].append(row)

    numeric_metrics = [
        "energy_kwh",
        "migrations",
        "overall_sla_violation_pct",
        "completed_cloudlets",
        "initial_allocation_failures",
        "mean_requested_cpu_pct",
        "peak_requested_cpu_pct",
        "host_utilization_cv",
        "wall_runtime_seconds",
    ]
    summary_rows = []
    for (policy, horizon), rows in sorted(grouped.items(), key=lambda item: (item[0][1], item[0][0])):
        summary = {
            "policy": policy,
            "threshold": THRESHOLD,
            "horizon_hours": horizon,
            "n_trials": len(rows),
        }
        for metric in numeric_metrics:
            values = [float(row[metric]) for row in rows]
            summary[f"{metric}_mean"] = round(statistics.mean(values), 6)
            summary[f"{metric}_sd"] = round(statistics.stdev(values), 6) if len(values) > 1 else 0
        completed_total = sum(int(row["completed_cloudlets"]) for row in rows)
        if completed_total:
            pooled_finish = sum(
                float(row["mean_finished_cloudlet_time_sec"]) * int(row["completed_cloudlets"])
                for row in rows
            ) / completed_total
        else:
            pooled_finish = ""
        summary["finished_cloudlet_time_pooled_mean_sec"] = (
            round(pooled_finish, 4) if pooled_finish != "" else "NA"
        )
        summary_rows.append(summary)

    write_csv(OUTPUT_DIR / "CloudSim_Time_Horizon_Summary.csv", summary_rows)
    print(f"Saved {len(trial_rows)} trial rows to {OUTPUT_DIR}")


if __name__ == "__main__":
    main()
