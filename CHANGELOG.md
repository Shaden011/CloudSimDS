# CloudSimDS change log

## 2026-12-22

- Reorganized the Java packages under `cloudsimds` and updated the build and test entry points.
- Moved distributed host and datacenter behavior into `DistributedHost` and `DistributedDatacenter`.
- Separated `HostSchedulingPolicy` from the CloudSim adapter and moved LACE thresholds and VM selection to `algorithms.lace`.
- Added two checks for independent scheduling callbacks alongside the 40 existing regression checks.
- Linked the project to the conference paper, thesis and journal article in [CITATION.cff](CITATION.cff).
