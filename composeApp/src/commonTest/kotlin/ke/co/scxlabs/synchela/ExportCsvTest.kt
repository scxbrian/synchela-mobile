package ke.co.scxlabs.synchela

import ke.co.scxlabs.synchela.data.repository.ExportRepository
import kotlin.test.Test
import kotlin.test.assertEquals

class ExportCsvTest {
    @Test
    fun shillingsKeepTwoDecimalsAndSign() {
        assertEquals("1450.00", ExportRepository.shillings(145_000))
        assertEquals("-0.05", ExportRepository.shillings(-5))
    }

    @Test
    fun cellsWithCommasOrQuotesAreQuoted() {
        assertEquals("\"Naivas, Westlands\"", ExportRepository.cell("Naivas, Westlands"))
        assertEquals("\"Say \"\"hi\"\"\"", ExportRepository.cell("Say \"hi\""))
        assertEquals("plain", ExportRepository.cell("plain"))
    }

    @Test
    fun formulasAreDefusedButNegativeNumbersAreNot() {
        assertEquals("'=HYPERLINK(1)", ExportRepository.cell("=HYPERLINK(1)"))
        assertEquals("'@SUM", ExportRepository.cell("@SUM"))
        assertEquals("-70.00", ExportRepository.cell("-70.00"))
    }
}
