package com.persianlearning.business.state;

public class TypeGate {

    private final boolean open;

    private TypeGate(boolean open) {
        this.open = open;
    }

    public static TypeGate open() {
        return new OpenType();
    }

    public static TypeGate closed() {
        return new ClosedType();
    }

    public boolean allowsOpen() {
        return open;
    }

    private static class OpenType extends TypeGate {
        private OpenType() {
            super(true);
        }
    }

    private static class ClosedType extends TypeGate {
        private ClosedType() {
            super(false);
        }
    }
}
