# Deployment guide

This guide starts the Persian learning server before any Swing client. The client talks to the server through Java RMI. It does not open the database.

Build the artifacts from the project folder:

```text
mvn -q package
```

The build writes:

| Artifact | File |
|---|---|
| Teacher (server computer only) | `target/persian-learning-app-1.0-SNAPSHOT-teacher.jar` |
| Student | `target/persian-learning-app-1.0-SNAPSHOT-client.jar` |
| Server | `target/persian-learning-app-1.0-SNAPSHOT-server.jar` |
| Shared contract | `target/persian-learning-app-1.0-SNAPSHOT-contract.jar` |
| MySQL driver used by the server | `target/lib/mysql-connector-j-8.0.33.jar` |

The client jar contains the Swing screens, the RMI gateway, and the shared contracts. It does not contain the DAL, business objects, evaluation code, or database settings. The contract jar contains the remote interface and the DTOs. The server jar contains the RMI service, business logic, evaluation, and database access.

## Configuration

Copy the examples and edit the copies. Do not put a real password in the example files or in the client file.

Client file `client.properties`, copied from `src/main/resources/client.properties.example`:

```properties
rmi.server.hostname=localhost
rmi.registry.port=1099
rmi.service.name=PersianLearningFacade
```

Server file `server.properties`, copied from `src/main/resources/server.properties.example`:

```properties
rmi.server.hostname=localhost
rmi.registry.port=1099
rmi.service.port=1100
rmi.service.name=PersianLearningFacade
db.url=jdbc:mysql://localhost:3306/persian_learning?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC
db.username=root
db.password=YOUR_PASSWORD_HERE
```

Replace `YOUR_PASSWORD_HERE` with the database password on the server machine only. The client file must not contain `db.url`, `db.username`, or `db.password`.

`rmi.server.hostname` is the name clients use to reach the server. `rmi.registry.port` is the RMI registry port. `rmi.service.port` is the port of the exported service. `rmi.service.name` must be the same in both files. The usual name is `PersianLearningFacade`.

The startup scripts reject a missing file, a port outside 1 to 65535, a blank service name, a placeholder password, and a client file that contains database keys. The message says what is wrong and which file to fix. It does not print a stack trace or the password.

## One computer

1. Create the MySQL database `persian_learning` and apply the project migration scripts.
2. Copy `server.properties.example` to `server.properties` in the project folder and set the database password.
3. Copy `client.properties.example` to `client.properties`. Leave the host as `localhost` and the registry port as `1099`.
4. Start the server first:

```text
powershell -ExecutionPolicy Bypass -File scripts\start-server.ps1
```

5. Wait until the server log says `Persian Learning RMI Server ready` and shows the host, registry port, service port, and binding. The log does not print the database password.
6. In a second terminal, start the client:

```text
powershell -ExecutionPolicy Bypass -File scripts\start-client.ps1
```

7. The library loads chapters after the registry lookup and contract version check succeed.

To check connectivity before opening the window, run the config check and then confirm the server log shows the same host, port, and service name that are in `client.properties`.

## Run and test from Eclipse

1. Check out `iteration-4`. In Eclipse, choose **File → Import → Maven → Existing Maven Projects** and select the repository folder containing `pom.xml`. If the project is already imported, use **Maven → Update Project**. JDK 21 was used to verify this build. The POM targets Java 8.
2. For a fresh local installation, connect to MySQL 8 in Workbench and execute the whole [database/schema.sql](../database/schema.sql) script. It creates the `persian_learning` schema and the exercise tables. For an existing installation from an earlier iteration, select its application schema and run the [chapter version migration](../database/migrations/iteration-4-chapter-version.sql).
3. Copy [server.properties.example](../src/main/resources/server.properties.example) to `server.properties` alongside `pom.xml`. Set `db.url`, `db.username` and `db.password` for your local MySQL instance and keep the credentials out of Git. Both desktop apps use the default local RMI settings for this walkthrough.
4. Under `src/main/java`, right-click each class below and choose **Run As → Java Application**. Keep the server running while you use the two windows. If you customized the launch working directory, set it back to the project root in **Run Configurations → Arguments**.

| Launch order | Main class | What to expect |
|---|---|---|
| 1 | `com.persianlearning.server.ServerMain` | The Eclipse Console prints `Persian Learning RMI Server ready`. |
| 2 | `com.persianlearning.client.AdminWorkspaceMain` | The local teacher workspace opens. Create the sample chapter before starting the student. |
| 3 | `com.persianlearning.client.ClientMain` | The student library opens and loads the chapter list from the running server. |

### Try a lesson in both windows

1. In the teacher **Overview**, enter a new chapter title such as **سلام و احوال پرسی**, click **Create Chapter** and select that chapter in the list.
2. Under **Structure**, add **Persian Reading** and click **Save Structure**. Under **Content**, select that component, enter **سلام بر شما** and click **Save Content**.
3. Open **Exercises → Settings**, enable **Multiple choice** and click **Save settings**. Open **MCQ** and enter **درود کا اردو معنی کیا ہے؟**. Fill the four option rows with **سلام**, **پانی**, **کتاب** and **رات**. Mark **سلام** as correct and click **Save Question**.
4. Launch the student, select the chapter and click **سبق کھولیں**. Read the passage, click **مشق شروع کریں**, select **سلام**, then click **مشق جمع کریں** and confirm **جمع کریں**. The result for this one-question chapter should be **۱۰۰٪**. Reopen the teacher workspace and select **Exercises → Settings** to check that **Multiple choice** is still enabled.

### Run the automated tests

Use a local development or test database with the project schema. The integration tests create and delete fixture records. Stop the three Java launches before running the tests and keep MySQL running.

- For the full Maven build, right-click the project, choose **Run As → Maven build…**, set the project root as the base directory and enter `clean package` in **Goals**. The build runs the database tests, uses headless mode for Swing and writes the distributable JARs to `target/`.
- For the DAL fix specifically, right-click `ExerciseConfigTransactionTest` in `src/test/java` and choose **Run As → JUnit Test**. Its three cases cover commit, explicit rollback, and a failed write after an earlier successful save.
- To exercise the desktop tests, create a second Maven build with goals `test -Djava.awt.headless=false -Dtest=GlossaryViewTest,ExerciseAttemptViewTest,ExerciseResultViewTest,UC02NavigationTest`. Keep the desktop unlocked and the test window in focus for the keyboard test.

## Two computers

Use the same build on both machines. The server machine also needs MySQL and `target/lib/mysql-connector-j-8.0.33.jar` beside the server jar.

1. On the server machine, set `rmi.server.hostname` to the name or address the client can reach, for example `172.16.1.20`. Set `db.url` to the MySQL instance on that machine and set `db.password` only in `server.properties`.
2. Start the server and wait for the ready line.
3. On the client machine, set `rmi.server.hostname` to that same server address. Set `rmi.registry.port` and `rmi.service.name` to the same values as the server. Do not copy `server.properties` to the client.
4. Start the client. It should show the chapter list from the server, not from a local database.

## Teacher workspace

Run `scripts/start-teacher.ps1` on the trusted server computer after the server starts. The student JAR opens the library and contains only learner screens. The server publishes learner operations on the configured LAN registry. A separate registry on loopback port 1101 serves teacher operations through a loopback-only service socket. Keep local OS access to the server limited to trusted staff. The teacher launcher needs no database configuration. To override port 1101, set the JVM property `persian.teacher.registry.port` to the same free port on the server and teacher JVM.

## Firewall

Allow inbound TCP on the server for both configured ports:

- registry port, default `1099`
- service port, default `1100`

If either port is blocked, the client reports that it cannot reach the registry or that the connection was lost. Change both files together when you choose different ports, then restart the server before the clients.

## Troubleshooting

| What you see | What to do |
|---|---|
| Configuration file was not found | Copy the matching example file and fill in the values. |
| `rmi.registry.port` must be a whole number | Use a port from 1 to 65535. |
| Set `db.password` in the server configuration file | Replace the placeholder in `server.properties` only. |
| The client file contains database settings | Remove `db.url`, `db.username`, and `db.password` from `client.properties`. |
| Cannot reach the RMI registry | Start the server first. Check the host and registry port. Open both firewall ports. |
| Service is missing from the registry | Make `rmi.service.name` identical in both files, then restart the server. |
| Connection lost while reading from the server | The read did not finish. Reconnect. Data already on screen may be stale. |
| The server refused the connection | The change was not sent. Reconnect, then send it again yourself. |
| Connection lost. The outcome of this change is unknown. | Do not send the same submission automatically. Check the server, then submit again only if you still want that change. |
| Another administrator changed this item | Reload the chapter and edit the new version. |
| Request rejected | Fix the field named in the message. The server did not save an invalid change. |
| A server data error occurred | The server rolled back the failed change. Retry after the database is reachable. Learner answers already typed stay on the client. |

A failed or unknown submission is not shown as a completed result. The client does not send that submission again by itself.
