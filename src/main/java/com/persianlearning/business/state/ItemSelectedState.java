package com.persianlearning.business.state;

public class ItemSelectedState extends ScreenState {

    @Override
    public boolean canCreate() {
        return true;
    }

    @Override
    public boolean canEdit() {
        return true;
    }

    @Override
    public boolean canDelete() {
        return true;
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public boolean canWrite() {
        return true;
    }

    @Override
    public boolean canClear() {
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
    public boolean canUseGlossary() {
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
    public boolean canRemoveExtra(int count) {
        return count > 2;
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
    public boolean canMoveUp(int index) {
        return index > 0;
    }

    @Override
    public boolean canMoveDown(int index, int count) {
        return index >= 0 && index + 1 < count;
    }
}
