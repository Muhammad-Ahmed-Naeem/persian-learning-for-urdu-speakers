package com.persianlearning.business.state;

public class EditingState extends ScreenState {

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public boolean canWrite() {
        return true;
    }

    @Override
    public boolean canCancel() {
        return true;
    }

    @Override
    public boolean canReload() {
        return true;
    }

    @Override
    public boolean canAddChild() {
        return true;
    }

    @Override
    public boolean fieldsEnabled() {
        return true;
    }

    @Override
    public boolean canUpdateChild(int index) {
        return index >= 0;
    }

    @Override
    public boolean canRemoveChild(int index) {
        return index >= 0;
    }

    @Override
    public boolean canMoveChildUp(int index) {
        return index > 0;
    }

    @Override
    public boolean canMoveChildDown(int index, int count) {
        return index >= 0 && index + 1 < count;
    }

    @Override
    public boolean listEnabled() {
        return false;
    }
}
