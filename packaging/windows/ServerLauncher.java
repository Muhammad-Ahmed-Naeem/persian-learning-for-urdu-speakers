package com.persianlearning.packaging;

import com.persianlearning.server.ServerMain;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class ServerLauncher {
    private final Path app;
    private final Path home;
    private final Path log;
    private final Path data;

    private ServerLauncher(Path app, Path home) {
        this.app = app;
        this.home = home;
        log = home.resolve("mysql.log");
        data = home.resolve("mysql-data");
    }

    public static void main(String[] args) {
        try {
            Path app = Path.of(ServerLauncher.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent();
            Path home = Path.of(System.getenv("LOCALAPPDATA"), "Persian Learning", "Server");
            Files.createDirectories(home);
            try (FileChannel channel = FileChannel.open(home.resolve("server.lock"),
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 FileLock lock = channel.tryLock()) {
                if (lock == null) throw new IOException("Persian Learning Server is already running for this user.");
                new ServerLauncher(app, home).run(args);
            }
        } catch (Exception failure) {
            System.err.println("Persian Learning Server could not start. " + failure.getMessage());
            System.err.println("Database and startup logs are in %LOCALAPPDATA%\\Persian Learning\\Server.");
            System.exit(1);
        }
    }

    private void run(String[] args) throws Exception {
        Path config = home.resolve("server.properties");
        if (Files.notExists(config)) {
            Files.writeString(config, "rmi.server.hostname=localhost\nrmi.registry.port=1099\n"
                    + "rmi.service.port=1100\nrmi.service.name=PersianLearningFacade\n");
        }
        if (args.length == 1 && "--configure".equals(args[0])) {
            new ProcessBuilder("notepad.exe", config.toString()).start();
            return;
        }

        String rootPassword = password("mysql-root.secret");
        String appPassword = password("mysql-app.secret");
        if (Files.notExists(data)) {
            System.out.println("Preparing the local MySQL database...");
            Process init = mysqlServer("--initialize-insecure");
            if (!init.waitFor(90, TimeUnit.SECONDS) || init.exitValue() != 0) {
                init.destroyForcibly();
                throw new IOException("Database initialization failed. See " + log);
            }
        }

        int port;
        try (ServerSocket probe = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            port = probe.getLocalPort();
        }
        Path ready = home.resolve("schema-ready");
        Path setup = home.resolve("mysql-setup.sql");
        List<String> options = new ArrayList<>(List.of("--bind-address=127.0.0.1", "--port=" + port, "--mysqlx=OFF"));
        if (Files.notExists(ready)) {
            Files.writeString(setup, "ALTER USER 'root'@'localhost' IDENTIFIED BY '" + rootPassword + "';\n"
                    + "CREATE USER IF NOT EXISTS 'persian_app'@'127.0.0.1' IDENTIFIED BY '" + appPassword + "';\n");
            options.add("--init-file=" + setup);
        }
        Process mysql = mysqlServer(options.toArray(String[]::new));
        Thread shutdown = new Thread(() -> stop(mysql, port, rootPassword), "stop-bundled-mysql");
        Runtime.getRuntime().addShutdownHook(shutdown);
        try {
            waitForMySql(mysql, port, rootPassword);
            Files.deleteIfExists(setup);
            if (Files.notExists(ready)) {
                importSql(port, rootPassword, app.resolve("database/schema.sql"));
                importSql(port, rootPassword, app.resolve("database/demo-lessons.sql"));
                runSql(port, rootPassword, "GRANT SELECT, INSERT, UPDATE, DELETE ON persian_learning.* "
                        + "TO 'persian_app'@'127.0.0.1'");
                Files.createFile(ready);
            }
            Path effective = home.resolve("database.properties");
            Files.writeString(effective, Files.readString(config) + "\ndb.url=jdbc:mysql://127.0.0.1:" + port
                    + "/persian_learning?sslMode=DISABLED&allowPublicKeyRetrieval=true&characterEncoding=UTF-8"
                    + "\ndb.username=persian_app\ndb.password=" + appPassword + "\n");
            System.setProperty("persian.server.config", effective.toString());
            System.out.println("Database ready. Keep this window open while the apps are in use.");
            ServerMain.main(args);
        } finally {
            stop(mysql, port, rootPassword);
            Runtime.getRuntime().removeShutdownHook(shutdown);
        }
    }

    private String password(String file) throws IOException {
        Path path = home.resolve(file);
        if (Files.notExists(path)) {
            byte[] bytes = new byte[24];
            new SecureRandom().nextBytes(bytes);
            Files.writeString(path, HexFormat.of().formatHex(bytes), StandardOpenOption.CREATE_NEW);
        }
        return Files.readString(path).trim();
    }

    private Process mysqlServer(String... options) throws IOException {
        Path mysql = app.resolve("mysql");
        List<String> command = new ArrayList<>(List.of(mysql.resolve("bin/mysqld.exe").toString(),
                "--no-defaults", "--basedir=" + mysql, "--datadir=" + data));
        command.addAll(List.of(options));
        return new ProcessBuilder(command).redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.appendTo(log.toFile())).start();
    }

    private ProcessBuilder mysqlClient(String exe, int port, String password, String... options) {
        List<String> command = new ArrayList<>(List.of(app.resolve("mysql/bin").resolve(exe).toString(),
                "--no-defaults", "--protocol=TCP", "--host=127.0.0.1", "--port=" + port,
                "--user=root", "--connect-timeout=2"));
        command.addAll(List.of(options));
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.environment().put("MYSQL_PWD", password);
        return builder.redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.appendTo(log.toFile()));
    }

    private void waitForMySql(Process process, int port, String password) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(45);
        while (process.isAlive() && System.nanoTime() < deadline) {
            Process probe = mysqlClient("mysql.exe", port, password, "--execute=SELECT 1").start();
            if (probe.waitFor(3, TimeUnit.SECONDS) && probe.exitValue() == 0) return;
            if (probe.isAlive()) probe.destroyForcibly();
            Thread.sleep(250);
        }
        throw new IOException("The bundled MySQL server did not become ready. See " + log);
    }

    private void importSql(int port, String password, Path script) throws Exception {
        Process importProcess = mysqlClient("mysql.exe", port, password, "--default-character-set=utf8mb4")
                .redirectInput(script.toFile()).start();
        requireSuccess(importProcess, "Import of " + script.getFileName());
    }

    private void runSql(int port, String password, String sql) throws Exception {
        requireSuccess(mysqlClient("mysql.exe", port, password, "--execute=" + sql).start(), "Database access setup");
    }

    private void requireSuccess(Process process, String message) throws Exception {
        if (!process.waitFor(60, TimeUnit.SECONDS) || process.exitValue() != 0) {
            if (process.isAlive()) process.destroyForcibly();
            throw new IOException(message + " failed. See " + log);
        }
    }

    private void stop(Process process, int port, String password) {
        if (!process.isAlive()) return;
        try {
            Process request = mysqlClient("mysqladmin.exe", port, password, "shutdown").start();
            if (!request.waitFor(12, TimeUnit.SECONDS)) request.destroyForcibly();
            if (process.waitFor(12, TimeUnit.SECONDS)) return;
        } catch (IOException failure) {
            System.err.println("MySQL shutdown command failed. " + failure.getMessage());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        process.destroy();
    }
}
