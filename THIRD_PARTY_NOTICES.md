# Third-party notices

The CloudSimDS source release contains the extension, runner, tests and documentation. The runner downloads the dependencies below and checks their SHA-256 digests. The repository excludes the download cache and compiled classes. Keep the upstream notices with any separately redistributed third-party materials.

## CloudSim 3.0.3

CloudSimDS builds against [CloudSim 3.0.3](https://github.com/Cloudslab/cloudsim/tree/46c46604a021c4cbb54a4dac812e91f89d6c495c), developed at the University of Melbourne. The original power classes extended here carry the notice “Copyright (c) 2009-2012, The University of Melbourne, Australia”.

The release contains two forms of license information. Its [distribution license](https://github.com/Cloudslab/cloudsim/blob/46c46604a021c4cbb54a4dac812e91f89d6c495c/documentation/src/main/resources/license.txt) contains GNU LGPL version 3. The headers of [PowerDatacenter](https://github.com/Cloudslab/cloudsim/blob/46c46604a021c4cbb54a4dac812e91f89d6c495c/modules/cloudsim/src/main/java/org/cloudbus/cloudsim/power/PowerDatacenter.java), PowerHostUtilizationHistory and PowerVmAllocationPolicyAbstract refer to the GNU GPL without specifying a version. The CloudSimDS license applies to the extension and leaves upstream notices intact.

The VM profiles and historical SLA calculation follow the CloudSim power examples by Anton Beloglazov. CloudSimDS reorganizes the workload generation and metrics code and adds explicit handling of zero denominators. See the [research acknowledgments](README.md#dependencies-and-acknowledgments).

## PlanetLab workload traces

The PlanetLab runner reads CPU utilization traces from the CloudSim examples archive. The traces remain outside this source release. This project grants no separate rights to redistribute the data.

## Apache Commons Math 3.4.1

Copyright 2001-2015 The Apache Software Foundation. This product includes software developed at The Apache Software Foundation (http://www.apache.org/).

The runner obtains [Commons Math 3.4.1](https://repo.maven.apache.org/maven2/org/apache/commons/commons-math3/3.4.1/) under the [Apache License, Version 2.0](https://www.apache.org/licenses/LICENSE-2.0). The original JAR contains META-INF/LICENSE.txt and META-INF/NOTICE.txt, including notices for additional components.
