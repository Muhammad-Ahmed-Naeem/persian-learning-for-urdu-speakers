package com.persianlearning.business.state;

public class StructureContext {

    private StructureState editing = new StructureLockedState();
    private ScreenState reloadNav = new NavigationBusyState();
    private ScreenState cancelNav = new NavigationBusyState();

    public void editable() {
        editing = new StructureEditableState();
    }

    public void locked() {
        editing = new StructureLockedState();
    }

    public void allowReload() {
        reloadNav = new NavigationReadyState();
    }

    public void blockReload() {
        reloadNav = new NavigationBusyState();
    }

    public void allowCancel() {
        cancelNav = new NavigationReadyState();
    }

    public void blockCancel() {
        cancelNav = new NavigationBusyState();
    }

    public boolean listsEnabled() {
        return editing.listsEnabled();
    }

    public boolean canAdd(boolean availableSelected) {
        return editing.canAdd(availableSelected);
    }

    public boolean canRemove(boolean selected, boolean glossary) {
        return editing.canRemove(selected, glossary);
    }

    public boolean canMoveUp(int index) {
        return editing.canMoveUp(index);
    }

    public boolean canMoveDown(int index, int size) {
        return editing.canMoveDown(index, size);
    }

    public boolean canSave(boolean dirtyOrNew) {
        return editing.canSave(dirtyOrNew);
    }

    public boolean canReload() {
        return reloadNav.canReload();
    }

    public boolean canCancel() {
        return cancelNav.canCancel();
    }
}
