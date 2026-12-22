# Recovery notes

The file names below refer to the historical workspace. See the [code guide](README.md#code-guide) for current class names.

**LACE research and original simulation work by Shaden M. Alismail.**
The April 2016 MSc thesis is the algorithm reference. The surviving Eclipse workspace
is an intermediate implementation. This repository is a reconstruction. It cannot
establish which code, seeds or workload samples produced the published plots.

## Baseline check

All 134 Java files in the bundled cloudsim-3.0.3-sources.jar matched the CloudSim
3.0.3 tag under modules/cloudsim/src/main/java byte for byte. In contrast, the
cloudsimwork/sources tree held 141 Java files. Comparing whitespace-separated
tokens found 25 altered upstream files and seven additions. The separate src
tree also held examples, experiments and LACE classes. Neither BA nor test1 is
required for the LACE entry point (planetlab/MyTest1.java).

A clean compile of cloudsimwork/src and cloudsimwork/sources using the supplied
Commons Math 3.4.1 failed with six diagnostics under JDK 21 with Java 8 source
and target. Five involve my_L.java (policy reference and incompatible Host
constructors). The sixth is a visibility conflict between the altered
CloudletScheduler and NetworkCloudletSpaceSharedScheduler. Existing .class files
are insufficient evidence of a working source build.

## Findings in the surviving source

| Location | Finding and consequence |
| --- | --- |
| ShadenHost.processVmMigrate, lines 104-109 | The guard returns for nonpositive capacity. The loop immediately requires that same condition, so it cannot start. The datacenter also has a separate migration path. |
| ShadenHost.allocateVm and ShadenAllocationPolicy, lines 243 and 217 in the respective allocation paths | A successful PowerVmAllocationPolicyAbstract.allocateHostForVm(vm, host) already calls host.vmCreate(vm). A second call risks duplicate membership and accounting errors. |
| ShadenAllocationPolicy.getMostUnderUtilizedHost | One overload may return an empty host. Neither enforces the full LIGHT interval. A missing victim can reach logging and selection. |
| ShadenAllocationPolicy.getDatacenterFreeSpace | Includes non-HELP hosts and checks only CPU. Equations 3.10 and 3.11 require HELP resources and independent CPU, RAM and bandwidth checks. |
| ShadenAllocationPolicy.PlanForHostmigrationPhase | Checks one VM and may allocate a different one. Failed attempts can advance past an unplaced VM. Temporary destruction and global restoration also mutate unrelated hosts. |
| ShadenDatacenter.updateCloudletProcessing | Multiple overlapping plans may be produced before refreshing utilization. |
| ShadenDatacenterBroker.submitCloudlets | Duplicates the standard broker loop. The upstream power broker also exits the JVM with status zero on rejection. |
| ShadenConstants.getMIPS | 100 + nextInt(1000) produces 100 to 1099. Table 4.1 ends at 1000. |
| Shaden_Helper.createVmList | Three loops skip type zero. The four MIPS constants differ from Table 4.2. |
| PlanetLabHelper | Overrides the caller's directory with a local desktop path. Loops of 800, 800 and 100 reuse the start of the same file array. |
| HostDynamicWorkload.getCompletedVms (upstream) | A zero CPU sample can remove a VM whose cloudlet is still running. |

## Reference points for review

* Chapter 3, pp. 41-46 defines PS, WS, HELP, LLS and CSR.
* Equations 3.7, 3.11 and 3.12 and Algorithms 2-7 specify the migration rules.
* Pages 50 and 52 describe weakest-first wake-up and periodic polling separately.
* Page 59 and Figure 3.9 put the scheduling decision on the host.
* Chapter 4, Tables 4.1 and 4.2 specify the experimental resources.
* Chapter 5 discusses deferred sleep and failed evacuation attempts as future work.
