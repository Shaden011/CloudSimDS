# CloudSimDS: A CloudSim Extension for Distributed VM Scheduling

**Shaden M. Alismail** · [Repository](https://github.com/Shaden011/CloudSimDS) · [Citation](CITATION.cff) · [Research publications](#research-publications) · [Validation](VALIDATION.md)

CloudSimDS is an open-source extension of CloudSim 3.0.3 for simulating distributed virtual machine (VM) scheduling in heterogeneous cloud datacenters. Each host makes local decisions about VM placement and migration. A centralized registry maintains the resource information that hosts need to coordinate these decisions.

The host scheduling interface lets researchers define local admission and migration rules. The included experiments evaluate **LACE**, a locust-inspired policy that consolidates VMs so empty hosts can sleep.

This repository reconstructs the research implementation from the [surviving source code](REVIEW.md) and the MSc thesis. The original final revision, random seeds, and trace selection remain unverified.

> **Reproducibility note:** Bug fixes and changes to the simulation setup may lead to differences from the results reported in the associated publications. The [validation results](VALIDATION.md) document runs of this reconstruction.

## Quick start

Install **JDK 21** and **Python 3.10 or later**. Make sure `java` is on your PATH. From the repository root, run the tests and a small simulation.

```sh
python run.py test
python run.py demo FIXED
```

On Windows, use `py -3` in place of `python` if needed. The first run downloads CloudSim 3.0.3 and Apache Commons Math 3.4.1, verifies their SHA-256 checksums, and caches them in `.cache/`. The build compiles the original CloudSim core alongside CloudSimDS. No Maven or third-party Python packages are required.

The tests should end with `PASS 42 checks`. The demo submits three VM requests. Two fit, and the third deliberately exceeds host capacity. One VM migrates, leaving its source host asleep.

## Run a PlanetLab experiment

```sh
python run.py planetlab DYNAMIC 200 500 42 20110303
```

This command simulates one day with 200 hosts, 500 VM requests, random seed 42, and CPU traces from 3 March 2011. To compare the two consolidation thresholds (CT), repeat the command with `FIXED` and keep the other arguments unchanged.

| Required mode | Consolidation threshold |
| --- | --- |
| `DYNAMIC` | 100 × resident VM count ÷ total host count, in MIPS (Eq. 3.7). The registry publishes the initial value and updates it when it changes by at least 20% from the last broadcast. |
| `FIXED` | 300 MIPS (Table 4.1). |

The loader assigns one distinct trace file to each request. If a day contains too few files, supply additional dates in the desired order.

```sh
python run.py planetlab FIXED 200 3700 42 20110303,20110306,20110309,20110322
```

Multiple dates contribute workloads to **one simulated day**. The loader sorts filenames within each date and rejects requests for more traces than are available. Each file supplies 288 five-minute CPU samples. RAM and bandwidth demand remain constant. The seed controls the random selection of host models, core speeds (100–1000 MIPS), and VM types.

## How LACE scheduling works

1. **Placement.** Active hosts check available CPU capacity, RAM, bandwidth, and storage in host-list order. If none accepts the request, the weakest suitable sleeping host wakes immediately. A rejected request remains unserved.
2. **Consolidation.** Every 300 seconds, a powerful host with at least 1,000 MIPS of total capacity checks the local migration rule. It may request work if its CPU usage reaches CT and it has spare CPU, RAM, and bandwidth.
3. **Global check.** The Centralized System Registry identifies the host with the lowest positive CPU usage below CT. It checks whether the combined free resources of heavily loaded powerful hosts cover that source host’s usage.
4. **Migration.** The source offers the VM with the largest current CPU demand that fits the requesting host. CloudSim schedules the transfer. If free resources are spread across hosts and no single destination can accommodate a VM, it stays on the source.

CloudSim executes host decisions on one event thread. The model uses shared registry state and immediate wake-up. It excludes periodic wake-up polling, registry communication delays, and physical network deployment.

## Code guide

| Source | Responsibility |
| --- | --- |
| [DistributedHost](src/cloudsimds/core/DistributedHost.java) | Local capacity checks, admission, scheduling callbacks and VM offers |
| [DistributedDatacenter](src/cloudsimds/core/DistributedDatacenter.java) | Migration events and measurement window |
| [CentralizedSystemRegistry](src/cloudsimds/core/CentralizedSystemRegistry.java) | Candidate hosts, resource totals and migration reservations |
| [ResourceCapacity](src/cloudsimds/core/ResourceCapacity.java) | CPU, RAM, bandwidth and storage accounting |
| [HostSchedulingPolicy](src/cloudsimds/policies/HostSchedulingPolicy.java) | Contract for host scheduling decisions |
| [DistributedVmAllocationPolicy](src/cloudsimds/policies/DistributedVmAllocationPolicy.java) | CloudSim callbacks, host ordering and VM ownership |
| [LaceSchedulingPolicy](src/cloudsimds/algorithms/lace/LaceSchedulingPolicy.java) | LACE host roles, threshold broadcasts and consolidation |
| [LaceVmSelectionPolicy](src/cloudsimds/algorithms/lace/LaceVmSelectionPolicy.java) | Largest fitting VM by current CPU demand |
| [LaceConstants](src/cloudsimds/algorithms/lace/LaceConstants.java) | Fixed and dynamic threshold settings |
| [WorkloadGenerator](src/cloudsimds/workloads/WorkloadGenerator.java) and [PlanetLabWorkload](src/cloudsimds/workloads/PlanetLabWorkload.java) | Server models, VM profiles and trace loading |
| [SimulationMetrics](src/cloudsimds/metrics/SimulationMetrics.java) | Archived SLA calculation |
| [LaceExperiment](src/cloudsimds/examples/LaceExperiment.java) | Simulation setup, experiments and CSV output |

To test a different scheduling policy, implement `HostSchedulingPolicy` and pass it to `DistributedVmAllocationPolicy`. The `independentPolicy()` test in [DistributedSchedulingTest](test/cloudsimds/tests/DistributedSchedulingTest.java) shows how to supply custom admission rules. The adapter retains active-first placement and weakest-first wake-up. The registry orders eligible sources by CPU usage.

## Interpret the results

**Check admission counts before comparing energy.** Each 1 Gbit/s host can accommodate at most ten simultaneous 100 Mbit/s VM reservations. With 200 hosts, at least 1,700 of 3,700 simultaneous requests must therefore be rejected even if CPU and memory are sufficient.

| CSV fields | Meaning |
| --- | --- |
| `requested`, `admitted`, `rejected` | VM requests and their outcomes |
| `migrations_started`, `migrations_completed` | Transfers initiated and completed within the simulation window |
| `peak_active`, `mean_peak_cpu_pct` | Maximum concurrent active hosts and mean of individual peak CPU percentages across hosts with nonzero utilization |
| `cloudsim_kwh`, `seconds` | Modeled datacenter energy and simulated duration |
| `archive_sla_pct` | SLA violation percentage using the weighting in the surviving code |

CloudSim assigns zero energy to intervals starting at zero CPU utilization. It does not separately model sleeping RAM power or wake-up costs. The archived SLA metric multiplies the fraction of active host time with insufficient CPU allocation by the fraction of requested MIPS-seconds lost during migration, then converts the product to a percentage. A zero denominator produces `NaN`. This weighting may differ from the averages in thesis Eq. 4.4.

## Research publications

The research behind CloudSimDS spans two papers and an MSc thesis. The conference paper presents the earlier energy-aware scheduling work. The thesis describes the host-level design and migration rules. The journal article presents and evaluates LACE.

1. **Journal article** — Kurdi, H. A., Alismail, S. M., & Hassan, M. M. (2018). [LACE: A Locust-Inspired Scheduling Algorithm to Reduce Energy Consumption in Cloud Datacenters](https://doi.org/10.1109/ACCESS.2018.2839028). *IEEE Access, 6*, 35435–35448.
2. **MSc thesis** — Alismail, S. (2017). *LACE: Locust-Inspired Scheduling Algorithm to Reduce Consumed Energy in Cloud Datacenters*. Imam Mohammad Ibn Saud Islamic University (IMSIU).
3. **Conference paper** — Alismail, S. M., & Kurdi, H. A. (2016, July). [Green Algorithm to Reduce the Energy Consumption in Cloud Computing Data Centres](https://doi.org/10.1109/SAI.2016.7556035). In *2016 SAI Computing Conference (SAI)* (pp. 557–561). IEEE.

## How to cite

If you use CloudSimDS, cite the software using [CITATION.cff](CITATION.cff) and record the commit identifier for the version you ran. If you use the LACE algorithm, also cite the 2018 journal article. For reproducibility, report the CT mode, host and VM counts, seed, and ordered trace dates.

## License

CloudSimDS is licensed under the [GNU General Public License, version 3 only](LICENSE) (`GPL-3.0-only`). This license covers the original CloudSimDS source code, tests, build script and accompanying documentation. The software is provided without warranty, to the extent permitted by law.

See [Third-party notices](THIRD_PARTY_NOTICES.md) for CloudSim, Apache Commons Math and the PlanetLab traces. The research citations above are requests for academic attribution.

## Dependencies and acknowledgments

- [CloudSim 3.0.3](https://github.com/Cloudslab/cloudsim/tree/cloudsim-3.0.3), University of Melbourne, including the power models and PlanetLab workloads.
- Anton Beloglazov and Rajkumar Buyya (2012). “Optimal Online Deterministic Algorithms and Adaptive Heuristics for Energy and Performance Efficient Dynamic Consolidation of Virtual Machines in Cloud Data Centers.” *Concurrency and Computation: Practice and Experience*, 24(13), 1397–1420.
- [Apache Commons Math 3.4.1](https://commons.apache.org/proper/commons-math/).
