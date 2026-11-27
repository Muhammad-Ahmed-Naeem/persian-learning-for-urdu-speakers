package com.persianlearning.business.state;

public class ScreenContext {

    private ScreenState state = new NoSelectionState();
    private int index = -1;
    private int count;
    private int childIndex = -1;
    private int childCount;

    public void select(int index, int count) {
        this.index = index;
        this.count = count;
        this.childIndex = -1;
        this.childCount = 0;
        state = state.selected();
    }

    public void clear() {
        this.index = -1;
        this.count = 0;
        this.childIndex = -1;
        this.childCount = 0;
        state = state.cleared();
    }

    public void ready() {
        this.index = -1;
        this.count = 0;
        this.childIndex = -1;
        this.childCount = 0;
        state = state.ready();
    }

    public void unavailable() {
        this.index = -1;
        this.count = 0;
        this.childIndex = -1;
        this.childCount = 0;
        state = state.unavailable();
    }

    public void edit() {
        state = state.editing();
    }

    public void busy() {
        state = state.busy();
    }

    public void confirmDelete() {
        state = state.confirmDelete();
    }

    public void glossary() {
        this.childIndex = -1;
        this.childCount = 0;
        state = state.glossary();
    }

    public void holdCreate() {
        state = new HoldCreateState(state);
    }

    public void child(int childIndex, int childCount) {
        this.childIndex = childIndex;
        this.childCount = childCount;
    }

    public boolean canCreate() {
        return state.canCreate();
    }

    public boolean canEdit() {
        return state.canEdit();
    }

    public boolean canDelete() {
        return state.canDelete();
    }

    public boolean canSave() {
        return state.canSave();
    }

    public boolean canWrite() {
        return state.canWrite();
    }

    public boolean canClear() {
        return state.canClear();
    }

    public boolean canCancel() {
        return state.canCancel();
    }

    public boolean canConfirm() {
        return state.canConfirm();
    }

    public boolean canReload() {
        return state.canReload();
    }

    public boolean canAddChild() {
        return state.canAddChild();
    }

    public boolean canUseGlossary() {
        return state.canUseGlossary();
    }

    public boolean canUpdateChild() {
        return state.canUpdateChild(childIndex);
    }

    public boolean canRemoveChild() {
        return state.canRemoveChild(childIndex);
    }

    public boolean canRemoveExtra() {
        return state.canRemoveExtra(childCount);
    }

    public boolean canMoveChildUp() {
        return state.canMoveChildUp(childIndex);
    }

    public boolean canMoveChildDown() {
        return state.canMoveChildDown(childIndex, childCount);
    }

    public boolean canMoveUp() {
        return state.canMoveUp(index);
    }

    public boolean canMoveDown() {
        return state.canMoveDown(index, count);
    }

    public boolean fieldsEnabled() {
        return state.fieldsEnabled();
    }

    public boolean listEnabled() {
        return state.listEnabled();
    }

    public boolean canGoBack() {
        return state.canGoBack();
    }
}
