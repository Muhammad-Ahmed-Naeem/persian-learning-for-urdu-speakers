# Swing client packaging check

From the repository root on a desktop with a JDK and Maven, run these PowerShell commands.

```powershell
mvn clean package
$client = (Get-ChildItem target/*-client.jar).FullName
$probe = New-Item -Force -ItemType Directory target/client-probe
$teacher = (Get-ChildItem target/*-teacher.jar).FullName
javac -encoding UTF-8 -cp $client -d $probe.FullName verification/client/ClientJarSmoke.java
java -cp "$teacher;$($probe.FullName)" ClientJarSmoke admin
java -cp "$client;$($probe.FullName)" ClientJarSmoke learner
```

Each probe launches its packaged entry point directly. A temporary loopback RMI registry supplies a chapter and enables all five exercise types. The administrator probe opens each chapter and exercise tab. The learner probe selects the chapter and checks the reader requests. Keep server classes, JDBC drivers and the Maven classes directory off the probe classpath.

For a real server, configure `client.properties` and launch `java -jar $client`. WP-04 should also run the two-machine deployment checks against its packaged server.
