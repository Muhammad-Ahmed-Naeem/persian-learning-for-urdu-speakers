package com.persianlearning.contract;

import java.io.Serializable;

public final class ContractVersion implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int CURRENT_MAJOR = 1;
    public static final int CURRENT_MINOR = 0;
    public static final String CURRENT = CURRENT_MAJOR + "." + CURRENT_MINOR;

    private final int major;
    private final int minor;

    public ContractVersion(int major, int minor) {
        if (major < 0 || minor < 0) {
            throw new IllegalArgumentException("Contract version numbers cannot be negative.");
        }
        this.major = major;
        this.minor = minor;
    }

    public static ContractVersion current() {
        return new ContractVersion(CURRENT_MAJOR, CURRENT_MINOR);
    }

    public static ContractVersion parse(String versionText) {
        if (versionText == null || versionText.trim().isEmpty()) {
            throw new IllegalArgumentException("Contract version string cannot be blank.");
        }
        String[] parts = versionText.trim().split("\\.");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Expected contract version format '<major>.<minor>', got: " + versionText);
        }
        try {
            int parsedMajor = Integer.parseInt(parts[0].trim());
            int parsedMinor = Integer.parseInt(parts[1].trim());
            return new ContractVersion(parsedMajor, parsedMinor);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid numeric contract version: " + versionText, ex);
        }
    }

    public int getMajor() {
        return major;
    }

    public int getMinor() {
        return minor;
    }

    public String asString() {
        return major + "." + minor;
    }

    public boolean isCompatibleWith(ContractVersion other) {
        return other != null && this.major == other.major;
    }

    public static boolean isCompatible(String clientVersion, String serverVersion) {
        if (clientVersion == null || serverVersion == null) {
            return false;
        }
        try {
            return parse(clientVersion).isCompatibleWith(parse(serverVersion));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    @Override
    public String toString() {
        return asString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ContractVersion)) {
            return false;
        }
        ContractVersion other = (ContractVersion) obj;
        return this.major == other.major && this.minor == other.minor;
    }

    @Override
    public int hashCode() {
        return 31 * major + minor;
    }
}
