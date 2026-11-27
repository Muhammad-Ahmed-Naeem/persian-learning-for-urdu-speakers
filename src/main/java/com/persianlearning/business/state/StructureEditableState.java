package com.persianlearning.business.state;

public class StructureEditableState extends StructureState {

    @Override
    public boolean listsEnabled() {
        return true;
    }

    @Override
    public boolean canAdd(boolean availableSelected) {
        return availableSelected;
    }

    @Override
    public boolean canRemove(boolean selected, boolean glossary) {
        return selected && !glossary;
    }

    @Override
    public boolean canMoveUp(int index) {
        return index > 0;
    }

    @Override
    public boolean canMoveDown(int index, int size) {
        return index >= 0 && index < size - 1;
    }

    @Override
    public boolean canSave(boolean dirtyOrNew) {
        return dirtyOrNew;
    }
}
