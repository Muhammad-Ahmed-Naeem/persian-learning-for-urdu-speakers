package com.persianlearning;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterContentBO;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.facade.IBusinessFacade;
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
import com.persianlearning.presentation.controller.GlossaryController;
import com.persianlearning.presentation.view.AdminView;
import com.persianlearning.presentation.view.AppTheme;
import com.persianlearning.presentation.view.ChapterContentView;
import com.persianlearning.presentation.view.ChapterStructureView;
import com.persianlearning.presentation.view.ChapterView;
import com.persianlearning.presentation.view.GlossaryView;

import javax.swing.SwingUtilities;

public class AppMain {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AppTheme.apply();
            // 1. DAL Layer initialization (Abstract Factory + Facade)
            IDAOFactory factory = AbstractDAOFactory.getInstance();

            IChapterDAO chapterDAO = factory.createChapterDAO();
            IChapterComponentDAO componentDAO = factory.createChapterComponentDAO();
            IGlossaryEntryDAO glossaryDAO = factory.createGlossaryEntryDAO();

            // DAL Facade (retained between BLL and DAL)
            IDALFacade dalFacade = new DALFacade(chapterDAO, componentDAO, glossaryDAO);

            // 2. Business Objects
            ChapterBO chapterBO = new ChapterBO(dalFacade);
            ChapterStructureBO structureBO = new ChapterStructureBO(dalFacade);
            ChapterContentBO contentBO = new ChapterContentBO(dalFacade);
            GlossaryBO glossaryBO = new GlossaryBO(dalFacade);

            // 3. Business Facade (between Presentation and Business layers)
            IBusinessFacade businessFacade = new BusinessFacade(chapterBO, structureBO, contentBO, glossaryBO);

            // 4. Views
            AdminView adminView = new AdminView();
            ChapterView chapterView = new ChapterView();
            ChapterStructureView structureView = new ChapterStructureView();
            ChapterContentView contentView = new ChapterContentView();
            GlossaryView glossaryView = new GlossaryView();

            // Wire views
            adminView.setChapterBO(chapterBO);
            adminView.setChapterView(chapterView);
            adminView.setStructureView(structureView);
            adminView.setContentView(contentView);
            adminView.setGlossaryView(glossaryView);

            // Wire ChapterView to BusinessFacade and register as Observer (Pull model)
            chapterView.setBusinessFacade(businessFacade);
            businessFacade.addChapterObserver(chapterView);

            // Wire controllers (retained for backward compatibility across use cases)
            ChapterController chapterController = new ChapterController(chapterBO, chapterView);
            ChapterStructureController structureController = new ChapterStructureController(structureBO, structureView);
            ChapterContentController contentController = new ChapterContentController(contentBO, contentView);
            GlossaryController glossaryController = new GlossaryController(glossaryBO, glossaryView);

            // Initial load of chapter list via BusinessFacade DTOs
            chapterView.displayChapterList(businessFacade.getAllChapters());

            adminView.wireBackNavigation();
            adminView.showMainMenu();
        });
    }
}
