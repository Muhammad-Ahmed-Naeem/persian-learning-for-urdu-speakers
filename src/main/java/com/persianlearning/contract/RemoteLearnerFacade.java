package com.persianlearning.contract;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ChapterComponentDTO;
import com.persianlearning.dto.GlossaryEntryDTO;
import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;

/** Operations available to a student computer. */
public interface RemoteLearnerFacade extends Remote {
    String getContractVersion() throws RemoteException;

    // UC-10: Browse, Select, and Read a Chapter
    List<ChapterDTO> getLearnerChapters() throws RemoteException;
    ChapterDTO getLearnerChapter(String chapterId) throws RemoteException;
    List<ChapterComponentDTO> getLearnerChapterComponents(String chapterId) throws RemoteException;
    List<GlossaryEntryDTO> getLearnerChapterGlossary(String chapterId) throws RemoteException;
    boolean canAttemptExercise(String chapterId) throws RemoteException;

    // UC-11 & UC-12: Exercise Delivery & Evaluation
    ExercisePresentationDTO getExercisePresentation(String chapterId) throws RemoteException;
    ExerciseResultDTO submitExercise(ExerciseSubmissionDTO submission) throws RemoteException;
}
