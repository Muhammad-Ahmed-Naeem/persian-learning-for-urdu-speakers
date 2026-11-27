package com.persianlearning.business.state;

public class HoldCreateState extends ScreenState {

    private final ScreenState inner;

    public HoldCreateState(ScreenState inner) {
        this.inner = inner;
    }

    @Override
    public boolean canCreate() {
        return false;
    }

    @Override
    public boolean canEdit() {
        return inner.canEdit();
    }

    @Override
    public boolean canDelete() {
        return inner.canDelete();
    }

    @Override
    public boolean canSave() {
        return inner.canSave();
    }

    @Override
    public boolean canWrite() {
        return inner.canWrite();
    }

    @Override
    public boolean canClear() {
        return inner.canClear();
    }

    @Override
    public boolean canCancel() {
        return inner.canCancel();
    }

    @Override
    public boolean canConfirm() {
        return inner.canConfirm();
    }

    @Override
    public boolean canReload() {
        return inner.canReload();
    }

    @Override
    public boolean canAddChild() {
        return inner.canAddChild();
    }

    @Override
    public boolean canUseGlossary() {
        return inner.canUseGlossary();
    }

    @Override
    public boolean canUpdateChild(int index) {
        return inner.canUpdateChild(index);
    }

    @Override
    public boolean canRemoveChild(int index) {
        return inner.canRemoveChild(index);
    }

    @Override
    public boolean canRemoveExtra(int count) {
        return inner.canRemoveExtra(count);
    }

    @Override
    public boolean canMoveChildUp(int index) {
        return inner.canMoveChildUp(index);
    }

    @Override
    public boolean canMoveChildDown(int index, int count) {
        return inner.canMoveChildDown(index, count);
    }

    @Override
    public boolean canMoveUp(int index) {
        return inner.canMoveUp(index);
    }

    @Override
    public boolean canMoveDown(int index, int count) {
        return inner.canMoveDown(index, count);
    }

    @Override
    public boolean fieldsEnabled() {
        return inner.fieldsEnabled();
    }

    @Override
    public boolean listEnabled() {
        return inner.listEnabled();
    }

    @Override
    public boolean canGoBack() {
        return inner.canGoBack();
    }
}
