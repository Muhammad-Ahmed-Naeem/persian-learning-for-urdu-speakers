package com.persianlearning.business.state;

public abstract class StructureState {

    public boolean listsEnabled() {
        return false;
    }

    public boolean canAdd(boolean availableSelected) {
        return false;
    }

    public boolean canRemove(boolean selected, boolean glossary) {
        return false;
    }

    public boolean canMoveUp(int index) {
        return false;
    }

    public boolean canMoveDown(int index, int size) {
        return false;
    }

    public boolean canSave(boolean dirtyOrNew) {
        return false;
    }
}
