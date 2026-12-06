package com.persianlearning.deploy;

import java.io.IOException;
import java.nio.file.Paths;

import com.persianlearning.business.exception.ConfigurationException;

// Prints a startup configuration error without a stack trace or secret values.
public final class ConfigCheckMain {

    private ConfigCheckMain() {
    }

    public static void main(String[] args) {
        if (args.length != 2 || (!"client".equals(args[0]) && !"server".equals(args[0]))) {
            System.err.println("Usage: ConfigCheckMain client|server <properties-file>");
            System.exit(2);
            return;
        }
        try {
            if ("client".equals(args[0])) {
                DeploymentSettings.checkClient(Paths.get(args[1]));
            } else {
                DeploymentSettings.checkServer(Paths.get(args[1]));
            }
            System.out.println("Configuration is valid.");
        } catch (ConfigurationException ex) {
            System.err.println(ex.getMessage());
            System.exit(1);
        } catch (IOException ex) {
            System.err.println("Could not read the configuration file. Check the path and permissions, then try again.");
            System.exit(1);
        }
    }
}
