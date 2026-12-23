package com.novaid.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvExportUtilTest {

    @Test
    void neutralizesSpreadsheetFormulasAndEscapesQuotesAndNewlines() {
        byte[] bytes = CsvExportUtil.toUtf8Csv(
                List.of("id", "actor", "detail"),
                List.of(
                        List.of("1", "admin@novaid.io", "=CMD('calc')"),
                        List.of("2", "  +evil@novaid.io", "Quoted \"text\"\nwith newline")));

        String csv = new String(bytes, StandardCharsets.UTF_8);
        assertThat(csv).contains("\"id\",\"actor\",\"detail\"\r\n");
        assertThat(csv).contains("\"'=CMD('calc')\"");
        assertThat(csv).contains("\"'  +evil@novaid.io\"");
        assertThat(csv).contains("\"Quoted \"\"text\"\" with newline\"");
    }
}
