package com.persianlearning.server;

import com.persianlearning.contract.RemoteLearnerFacade;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ChapterComponentDTO;
import com.persianlearning.dto.GlossaryEntryDTO;
import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import java.rmi.RemoteException;
import java.util.List;

/** The exported public object implements only the learner contract. */
final class LearnerRmiService implements RemoteLearnerFacade {
    private final RemoteLearnerFacade delegate;

    LearnerRmiService(RemoteLearnerFacade delegate) {
        this.delegate = delegate;
    }

    @Override
    public String getContractVersion() throws RemoteException {
        return delegate.getContractVersion();
    }

    @Override
    public List<ChapterDTO> getLearnerChapters() throws RemoteException {
        return delegate.getLearnerChapters();
    }

    @Override
    public ChapterDTO getLearnerChapter(String chapterId) throws RemoteException {
        return delegate.getLearnerChapter(chapterId);
    }

    @Override
    public List<ChapterComponentDTO> getLearnerChapterComponents(String chapterId) throws RemoteException {
        return delegate.getLearnerChapterComponents(chapterId);
    }

    @Override
    public List<GlossaryEntryDTO> getLearnerChapterGlossary(String chapterId) throws RemoteException {
        return delegate.getLearnerChapterGlossary(chapterId);
    }

    @Override
    public boolean canAttemptExercise(String chapterId) throws RemoteException {
        return delegate.canAttemptExercise(chapterId);
    }

    @Override
    public ExercisePresentationDTO getExercisePresentation(String chapterId) throws RemoteException {
        return delegate.getExercisePresentation(chapterId);
    }

    @Override
    public ExerciseResultDTO submitExercise(ExerciseSubmissionDTO submission) throws RemoteException {
        return delegate.submitExercise(submission);
    }
}
