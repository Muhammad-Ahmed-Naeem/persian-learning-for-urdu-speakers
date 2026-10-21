package com.persianlearning;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterContentBO;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.dal.dao.IChapterComponentDAO;
import com.persianlearning.dal.dao.IChapterDAO;
import com.persianlearning.dal.dao.IGlossaryEntryDAO;
import com.persianlearning.dal.facade.DALFacade;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dal.factory.AbstractDAOFactory;
import com.persianlearning.dal.factory.IDAOFactory;
import com.persianlearning.presentation.controller.ChapterContentController;
import com.persianlearning.presentation.controller.ChapterController;
import com.persianlearning.presentation.controller.ChapterStructureController;
import com.persianlearning.presentation.controller.ChapterStructureSelectionController;
import com.persianlearning.presentation.controller.GlossaryController;
import com.persianlearning.presentation.view.AdminView;
import com.persianlearning.presentation.view.ChapterContentView;
import com.persianlearning.presentation.view.ChapterStructureView;
import com.persianlearning.presentation.view.ChapterStructureSelectionView;
import com.persianlearning.presentation.view.ChapterView;
import com.persianlearning.presentation.view.GlossaryView;

import javax.swing.SwingUtilities;

public class AppMain {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            // initialize DAO factory and DAOs
            IDAOFactory factory = AbstractDAOFactory.getInstance();
            
            IChapterDAO chapterDAO = factory.createChapterDAO();
            IChapterComponentDAO componentDAO = factory.createChapterComponentDAO();
            IGlossaryEntryDAO glossaryDAO = factory.createGlossaryEntryDAO();

            // Facade
            IDALFacade dalFacade = new DALFacade(chapterDAO, componentDAO, glossaryDAO);

            // all business objects
            ChapterBO chapterBO = new ChapterBO(dalFacade);
            ChapterStructureBO structureBO = new ChapterStructureBO(dalFacade);
            ChapterContentBO contentBO = new ChapterContentBO(dalFacade);
            GlossaryBO glossaryBO = new GlossaryBO(dalFacade);

            // all views
            AdminView adminView = new AdminView();
            ChapterView chapterView = new ChapterView();
            ChapterStructureView structureView = new ChapterStructureView();
            ChapterStructureSelectionView structureSelectionView = new ChapterStructureSelectionView(structureView);
            ChapterContentView contentView = new ChapterContentView();
            GlossaryView glossaryView = new GlossaryView();

            // Keep uc1 management and uc2 chapter selection separate.
            adminView.setChapterView(chapterView);
            adminView.setStructureSelectionView(structureSelectionView);

            // controllers
            ChapterController chapterController = new ChapterController(chapterBO, chapterView);
            ChapterStructureController structureController = new ChapterStructureController(structureBO, structureView);
            new ChapterStructureSelectionController(chapterBO, structureSelectionView);
            ChapterContentController contentController = new ChapterContentController(contentBO, contentView);
            GlossaryController glossaryController = new GlossaryController(glossaryBO, glossaryView);

            // Load initial chapter list
            chapterController.showChapterList();

            // showing the main window
            adminView.showMainMenu();
        });
    }
}
