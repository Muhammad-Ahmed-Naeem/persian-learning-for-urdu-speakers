package com.persianlearning.presentation.view;

import com.persianlearning.dto.ChapterDTO;
import org.junit.jupiter.api.Test;

import javax.swing.JList;
import javax.swing.JViewport;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.util.Arrays;

import static com.persianlearning.presentation.view.NavigationTestSupport.named;
import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChapterTitleLayoutTest {
    @Test
    void longUrduTitleWrapsAtTheViewportWidthAndKeepsItsFullTooltip() throws Exception {
        onEdt(() -> {
            String title = "درس اول: بنیادی الفاظ اور فقرات (فارسی میں تعارف اور روزمرہ گفتگو)";
            ChapterView view = new ChapterView();
            view.displayChapterList(Arrays.asList(new ChapterDTO("long", title),
                    new ChapterDTO("short", "سلام")));
            JList<?> list = named(view.getChapterPanel(), "chapter.list", JList.class);
            JViewport viewport = (JViewport) list.getParent();
            viewport.setExtentSize(new Dimension(170, 300));
            list.setSize(170, 300);
            Rectangle longRow = list.getCellBounds(0, 0);
            assertEquals(170, longRow.width);
            assertTrue(longRow.height > list.getCellBounds(1, 1).height);
            MouseEvent hover = new MouseEvent(list, MouseEvent.MOUSE_MOVED, 0, 0,
                    12, longRow.y + 10, 0, false);
            assertEquals(title, list.getToolTipText(hover));

            viewport.setExtentSize(new Dimension(330, 300));
            list.setSize(330, 300);
            assertTrue(list.getCellBounds(0, 0).height < longRow.height);
            return null;
        });
    }
}
