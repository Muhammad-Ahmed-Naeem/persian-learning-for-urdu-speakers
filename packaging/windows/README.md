# Windows installers

The Windows x64 student and server packages are built with `jpackage` and contain their own Java runtime. The server package also contains MySQL Community Server and a teacher launcher.

## Use the installers

1. Install **Persian Learning Server** on the computer that will host lessons. Open **Persian Learning Server** from the Start menu. The first launch initializes MySQL in the current Windows profile and loads the five demo chapters.
2. Keep the server window open. Wait for `Persian Learning RMI Server ready`.
3. Install **Persian Learning Student** on each student computer. At first launch, enter `localhost` for the same computer or the classroom server's address. Use **Configure Student Connection** to change it later.
4. On the server computer, open **Persian Learning Teacher** to manage lessons. The teacher connection stays on the server computer.

For a separate student computer, open **Configure Persian Learning Server** on the server PC before starting it. Set `rmi.server.hostname` to the address students will enter. MySQL runs on loopback with its own data folder and port. [Network setup and troubleshooting](../../docs/DEPLOYMENT_GUIDE.md#two-computers)

Close the server with **Ctrl+C** in its console to shut down the bundled MySQL process. The database and logs live under `%LOCALAPPDATA%\Persian Learning\Server` for the Windows account that launched it. A new installation starts with the demo curriculum. Existing MySQL installations keep their own data.

MySQL requires the Microsoft Visual C++ runtime. If MySQL cannot start because the runtime is missing, run the signed `app\mysql\VC_redist.x64.exe` from the server installation directory, then restart the server. The local MSI files were built unsigned.

## Build the packages

Use Windows x64, JDK 21, Maven, WiX 3.14.1, and the binaries from MySQL Community Server 8.0.46. The final Iteration 4 application source is commit `681bedebe0ba56cb41e62123490cd341d34dc0aa`. Package the student, teacher, and server JARs together using the same revision.

```powershell
mvn clean package
.\packaging\windows\Build.ps1 -MySqlDirectory 'C:\path\to\mysql-8.0.46' -WixDirectory 'C:\path\to\wix' -VCRedist 'C:\path\to\VC_redist.x64.exe'
```

The script writes the two MSIs and a SHA-256 manifest under `dist/`. The build uses only the MySQL program files, schema, and demo SQL. Each installed server creates its own data and credentials on first launch.

## Third-party components

The packages retain the bundled components' license files. The runtime is Eclipse Temurin 21.0.13.1+2. The server uses MySQL Community Server 8.0.46 and MySQL Connector/J 8.0.33. The Visual C++ Redistributable is provided by Microsoft.

Review the project license and corresponding-source requirements before redistributing the installers. [MySQL licensing](https://www.mysql.com/about/legal/licensing/oem/) · [Eclipse Temurin source and release files](https://github.com/adoptium/temurin21-binaries/releases) · [Microsoft Visual C++ Redistributable](https://learn.microsoft.com/en-us/cpp/windows/latest-supported-vc-redist)
