# CloudSim Energy-Efficient VM Allocation

This folder collects the current report, data, and source files in one place.

## Main files

- `CloudSim_Energy_Efficient_VM_Allocation_Master.docx` — current expanded Word report, revised for academic rigor and reviewed in Word.
- `CloudSim_Energy_Efficient_VM_Allocation.md` — editable report source corresponding to the current report.
- `CloudSim_Energy_Efficient_VM_Allocation.docx` — earlier report version retained for reference; use the `Master` file as the current version.
- `CloudSim_Energy_Efficient_VM_Allocation.csv` — exploratory threshold-sensitivity results.
- `time-horizon-results/CloudSim_Time_Horizon_Summary.csv` — means and sample standard deviations (n=3) for each policy and horizon.
- `time-horizon-results/CloudSim_Time_Horizon_Trials.csv` — all 30 individual simulation results.
- `time-horizon-results/CloudSim_Time_Horizon_Run_Log.txt` — captured outputs from the simulations.
- `time-horizon-results/CloudSim_Time_Horizon_Chart.png` — energy and SLA chart by horizon.
- `scripts/run_time_horizon_experiments.py` — reruns the 30-simulation comparison.

## Source code

The Java sources are arranged by their package path under `src/main/java/...`. They are review copies. The build-integrated source of truth remains in `cloudsim/modules/cloudsim-examples/src/main/java/...`; the experiment script runs from that repository because the Java classes depend on CloudSim 3.0.3.

The experiment keeps each cloudlet at 216,000,000 MI and varies the simulation horizon across 6, 12, 24, 48, and 72 hours. Each algorithm/horizon combination is repeated with workload seeds 11, 22, and 33.

The statistical comparison reports three repetitions per cell and describes the baseline's random VM selection as unseeded. Treat the results as an exploratory simulation study; the report documents its assumptions and validity limits.
