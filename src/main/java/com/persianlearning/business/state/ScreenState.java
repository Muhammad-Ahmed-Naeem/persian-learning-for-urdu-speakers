package com.persianlearning.business.state;

public abstract class ScreenState {

    public ScreenState selected() {
        return new ItemSelectedState();
    }

    public ScreenState cleared() {
        return new NoSelectionState();
    }

    public ScreenState ready() {
        return new NoSelectionState();
    }

    public ScreenState unavailable() {
        return new UnavailableState();
    }

    public ScreenState editing() {
        return new EditingState();
    }

    public ScreenState busy() {
        return new BusyState();
    }

    public ScreenState confirmDelete() {
        return new ConfirmDeleteState();
    }

    public ScreenState glossary() {
        return new GlossaryLockedState();
    }

    public boolean canCreate() {
        return false;
    }

    public boolean canEdit() {
        return false;
    }

    public boolean canDelete() {
        return false;
    }

    public boolean canSave() {
        return false;
    }

    public boolean canWrite() {
        return false;
    }

    public boolean canClear() {
        return false;
    }

    public boolean canCancel() {
        return false;
    }

    public boolean canConfirm() {
        return false;
    }

    public boolean canReload() {
        return false;
    }

    public boolean canAddChild() {
        return false;
    }

    public boolean canUseGlossary() {
        return false;
    }

    public boolean canUpdateChild(int index) {
        return false;
    }

    public boolean canRemoveChild(int index) {
        return false;
    }

    public boolean canRemoveExtra(int count) {
        return false;
    }

    public boolean canMoveChildUp(int index) {
        return false;
    }

    public boolean canMoveChildDown(int index, int count) {
        return false;
    }

    public boolean canMoveUp(int index) {
        return false;
    }

    public boolean canMoveDown(int index, int count) {
        return false;
    }

    public boolean fieldsEnabled() {
        return false;
    }

    public boolean listEnabled() {
        return true;
    }

    public boolean canGoBack() {
        return true;
    }
}
