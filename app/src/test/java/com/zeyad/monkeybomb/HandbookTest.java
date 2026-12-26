package com.zeyad.monkeybomb;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

/** The book: every page has content, the module pages are the real rules, and none of
 *  them gives the answer away. */
public class HandbookTest {

    @Test
    public void everyPageHasATitleAndContent() {
        List<Handbook.Page> pages = Handbook.pages();
        assertTrue("the book needs a page per chapter", pages.size() >= 9);
        for (Handbook.Page page : pages) {
            assertTrue("a page without a title", page.title != null && !page.title.isEmpty());
            assertTrue(page.title + " is empty", !page.lines.isEmpty());
            for (String line : page.lines) {
                assertTrue(page.title + " has an empty line", line != null && !line.trim().isEmpty());
                assertTrue(page.title + " has a line that is too long: " + line, line.length() <= 160);
            }
        }
    }

    @Test
    public void theModulePagesUseTheSameRulesAsTheGame() {
        for (Handbook.Page page : Handbook.pages()) {
            if ("الأسلاك".equals(page.title)) {
                String text = String.join(" | ", page.lines);
                assertTrue(text.contains("أحمر غامق"));
                assertTrue(text.contains("أزرق فاتح"));
            }
        }
    }

    @Test
    public void theBookNeverPrintsTheAnswer() {
        for (Handbook.Page page : Handbook.pages()) {
            String text = String.join(" | ", page.lines);
            assertFalse(page.title + " gives the answer away", text.contains("كان المفروض"));
            assertFalse(page.title + " gives the answer away", text.contains("الحل الصح"));
        }
    }
}
