# Windows installers

The installers support Windows 10 and 11 on x64. Each contains its own Java 21 runtime. The server package also includes MySQL Community Server and a teacher launcher.

## Install and run

1. Run **Persian-Learning-Server-4.0.0-Setup.exe** on the PC that will host your lessons. Accept the default install folder, type a full path, or use the Windows folder picker to select a parent folder.
2. On the final page, choose whether to create a desktop shortcut and open the app. You can also start **Persian Learning Server** from the Start menu.
3. Wait for **Online** in the server window. First launch initializes the database and loads the five demo chapters.
4. Run **Persian-Learning-Student-4.0.0-Setup.exe** on the student PC. Open the app and enter the server name and registry port shown in the server window. Use `localhost` and `1099` for the default one-PC setup.
5. Open **Persian Learning Teacher** from the Start menu on the server PC to manage lessons.

The installer uses a per-user program directory. If you installed the previous MSI draft, stop its server and uninstall its program entry in Windows Settings before running the new setup. The database and saved connection settings live under `%LOCALAPPDATA%\Persian Learning` and remain available to the new version.

The server setup checks that bundled MySQL can read the selected path using the Windows system code page. If the path is rejected, choose a folder with characters supported by your system language settings.

## Run the server

The server window shows the current status, the student connection address, MySQL status, and the activity log. Use **Stop server** to shut down RMI and MySQL. Closing the window also stops the server.

If a port is already in use, stop the other server or use **Connection settings** to change the RMI ports. If you change the registry port, update it in **Configure Student Connection**. For a classroom setup, use a hostname or IP students can reach and open the configured registry and service ports on the server's firewall. [Network setup](../../docs/DEPLOYMENT_GUIDE.md#firewall)

The bundled MySQL instance listens on loopback and keeps its data in the current Windows profile. **Open log folder** opens the directory containing `server.log` and `mysql.log`. If Windows is missing the Microsoft Visual C++ runtime required by MySQL, run the signed `app\mysql\VC_redist.x64.exe` from the installed server folder and restart the server. The installer executables are unsigned.

## Build the packages

Use Windows x64, JDK 21, Maven, Inno Setup 6.7.4, a Windows SDK, and the program files from MySQL Community Server 8.0.46. The Windows folder picker builds with the C# compiler included in the .NET Framework. The build uses the Windows SDK manifest tool to support non-ASCII installation paths. Build the JARs and installers from the same revision.

```powershell
mvn clean package
.\packaging\windows\Build.ps1 -MySqlDirectory 'C:\path\to\mysql-8.0.46' -InnoCompiler 'C:\path\to\ISCC.exe' -VCRedist 'C:\path\to\VC_redist.x64.exe'
```

The script creates app images with `jpackage`, then packages each image into a setup executable with Inno Setup. The two executables and `SHA256SUMS.txt` are written to `dist/`. Each installed server initializes its own database and credentials.

## Third-party components

The packages retain the bundled components' license files. The runtime is Eclipse Temurin 21.0.13.1+2. The server uses MySQL Community Server 8.0.46 and MySQL Connector/J 8.0.33. The Visual C++ Redistributable is provided by Microsoft.

Review the project license and corresponding-source requirements before redistributing the installers. [MySQL licensing](https://www.mysql.com/about/legal/licensing/oem/) · [Eclipse Temurin source and release files](https://github.com/adoptium/temurin21-binaries/releases) · [Inno Setup](https://jrsoftware.org/inno-setup) · [Microsoft Visual C++ Redistributable](https://learn.microsoft.com/en-us/cpp/windows/latest-supported-vc-redist)
