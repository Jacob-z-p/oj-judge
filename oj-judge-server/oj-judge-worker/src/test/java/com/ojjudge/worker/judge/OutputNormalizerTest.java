package com.ojjudge.worker.judge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * 输出规范化：换行、行末空白和末尾空行。
 *
 * @author jacobzp
 */
class OutputNormalizerTest {

    @Test
    void unifiesWindowsNewlinesAndDropsTrailingBlankLines() {
        assertEquals("3", OutputNormalizer.normalize("3\r\n"));
        assertEquals("3", OutputNormalizer.normalize("3\n\n"));
        assertEquals("3\n4", OutputNormalizer.normalize("3\n4\n"));
    }

    @Test
    void stripsTrailingSpacesAndTabsButKeepsLeadingAndInnerWhitespace() {
        assertEquals("3", OutputNormalizer.normalize("3  \t"));
        assertEquals("  3", OutputNormalizer.normalize("  3"));
        assertEquals("3 4", OutputNormalizer.normalize("3 4"));
        assertEquals("A", OutputNormalizer.normalize("A"));
        assertEquals("a", OutputNormalizer.normalize("a"));
    }

    @Test
    void treatsNullAndBlankAsEmpty() {
        assertEquals("", OutputNormalizer.normalize(null));
        assertEquals("", OutputNormalizer.normalize(""));
        assertEquals("", OutputNormalizer.normalize("\n\n"));
        assertEquals("", OutputNormalizer.normalize("  \t\n"));
    }
}
