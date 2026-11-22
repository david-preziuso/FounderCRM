package com.foundercrm.prospect;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvLineTest {

    @Test
    void quotedCommasStayInsideAField() {
        List<String> fields = ProspectService.parseCsvLine("\"Chen, Olivia\",\"Northstar, Labs\",\"hello \"\"there\"\"\"");
        assertEquals(List.of("Chen, Olivia", "Northstar, Labs", "hello \"there\""), fields);
    }
}
