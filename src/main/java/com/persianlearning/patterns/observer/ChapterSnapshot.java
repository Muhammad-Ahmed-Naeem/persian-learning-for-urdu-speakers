package com.persianlearning.patterns.observer;

import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterDTO;
import java.util.List;

/** Chapter data already published to local observers. */
public interface ChapterSnapshot {
    List<Chapter> currentChapters();
    List<ChapterDTO> currentChapterDTOs();
}
