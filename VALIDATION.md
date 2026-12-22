# Validation of the reconstructed implementation

Tested with OpenJDK 21 and Python 3.12. The baseline source archive reports
commit 46c46604a021c4cbb54a4dac812e91f89d6c495c. The build pins the archive
and Commons Math by SHA-256. No legacy Eclipse bytecode is on the classpath.

## Regression checks

Run `python run.py test`. The expected final line is `PASS 42 checks`.
Two checks exercise an independent policy with custom admission and scheduling callbacks.
The remaining 40 checks cover duplicate creation, release, capacity boundaries, CT publication,
GMR, LMR, source eligibility, largest fitting current demand, multiple HELP hosts,
fragmented resources, non-destructive planning, in-flight exclusion and a running
cloudlet with a zero CPU sample. Both CT modes execute a synthetic migration
through the CloudSim event queue with an intentionally rejected third request.

## PlanetLab runs

These are single-seed software checks, not estimates of research performance.
Each row covers 86,400 simulated seconds. All started migrations completed.
The experiment checks VM ownership against host, datacenter and policy records.

| Hosts | Requests | CT | Admitted | Rejected | Completed moves | Peak active |
| ---: | ---: | --- | ---: | ---: | ---: | ---: |
| 200 | 500 | DYNAMIC | 500 | 0 | 195 | 111 |
| 200 | 500 | FIXED | 500 | 0 | 194 | 111 |
| 200 | 3700 | FIXED | 866 | 2834 | 260 | 194 |
| 1000 | 3700 | DYNAMIC | 3201 | 499 | 1036 | 634 |

Run each scenario in its own process.

```sh
python run.py planetlab DYNAMIC 200 500 42 20110303
python run.py planetlab FIXED 200 500 42 20110303
python run.py planetlab FIXED 200 3700 42 20110303,20110306,20110309,20110322
python run.py planetlab DYNAMIC 1000 3700 42 20110303,20110306,20110309,20110322
```

The following output records the measurements from these runs.

```text
CT=DYNAMIC hosts=200 VMs=500 seed=42 days=20110303
requested,admitted,rejected,migrations_started,migrations_completed,peak_active,mean_peak_cpu_pct,cloudsim_kwh,archive_sla_pct,seconds
500,500,0,195,195,111,34.931126,166.196185686,0.000146344,86400.00
CT=FIXED hosts=200 VMs=500 seed=42 days=20110303
requested,admitted,rejected,migrations_started,migrations_completed,peak_active,mean_peak_cpu_pct,cloudsim_kwh,archive_sla_pct,seconds
500,500,0,194,194,111,34.044244,164.061907872,0.000160874,86400.00
CT=FIXED hosts=200 VMs=3700 seed=42 days=20110303,20110306,20110309,20110322
requested,admitted,rejected,migrations_started,migrations_completed,peak_active,mean_peak_cpu_pct,cloudsim_kwh,archive_sla_pct,seconds
3700,866,2834,260,260,194,34.331223,281.202459324,0.000167404,86400.00
CT=DYNAMIC hosts=1000 VMs=3700 seed=42 days=20110303,20110306,20110309,20110322
requested,admitted,rejected,migrations_started,migrations_completed,peak_active,mean_peak_cpu_pct,cloudsim_kwh,archive_sla_pct,seconds
3700,3201,499,1036,1036,634,36.615518,1039.312935492,0.000242353,86400.00
```
