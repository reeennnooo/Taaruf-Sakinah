package id.sakinah.taaruf.domain

data class ContactDetectionResult(
    val detected: Boolean,
    val reason: String = ""
)

/**
 * Mendeteksi pengiriman nomor telepon atau WhatsApp dalam obrolan, baik yang ditulis
 * menggunakan angka, huruf/kata (Indonesia, Inggris, Jawa/slang), campuran angka + huruf,
 * kata angka tanpa spasi, huruf substitusi (o/l), maupun tautan WhatsApp.
 */
object ContactInfoDetector {

    private val waLinkRegex = Regex(
        """(wa\.me/|api\.whatsapp\.com|whatsapp\.com/|chat\.whatsapp\.com|tel:\s*\+?\d)""",
        RegexOption.IGNORE_CASE
    )

    private val innerApostropheRegex = Regex("""(?<=[a-z])['’`ʼ](?=[a-z])""", RegexOption.IGNORE_CASE)

    private val contactKeywordRegex = Regex(
        """\b(wa|w\.a|whatsapp|whatsap|wasap|watsap|whtsapp|telp|telfon|telepon|tlp|tlpn|hp|hape|nomor|nomer|no\s*hp|no\s*wa|kontak|hubungi|japri|call|chat\s*pribadi)\b""",
        RegexOption.IGNORE_CASE
    )

    private val spacedWaRegex = Regex("""\bw\s+a\b""", RegexOption.IGNORE_CASE)

    private val nonAlphaRegex = Regex("""[^a-z]+""")

    private val concatSixWordsRegex = Regex(
        """(?:kosong|sembilan|delapan|tujuh|empat|enam|lima|tiga|satu|lapan|zero|seven|eight|nine|four|five|three|two|one|dua|nol|six){6,}""",
        RegexOption.IGNORE_CASE
    )

    private val tokenSplitRegex = Regex("""[\s\-\._/()+:,;|*#]+""")
    private val digitsOnlyRegex = Regex("""^\d+$""")
    private val leetTokenRegex = Regex("""^[0-9ol]+$""", RegexOption.IGNORE_CASE)
    private val hasDigitRegex = Regex("""\d""")
    private val mixedWordDigitRegex = Regex(
        """^(?:kosong|sembilan|delapan|tujuh|empat|enam|lima|tiga|satu|lapan|dua|nol|\d)+$""",
        RegexOption.IGNORE_CASE
    )
    private val wordChunkRegex = Regex(
        """kosong|sembilan|delapan|tujuh|empat|enam|lima|tiga|satu|lapan|zero|seven|eight|nine|four|five|three|two|one|dua|nol|six""",
        RegexOption.IGNORE_CASE
    )

    private val wordToDigit: Map<String, String> = mapOf(
        "nol" to "0", "kosong" to "0", "zero" to "0",
        "satu" to "1", "siji" to "1", "one" to "1", "saatu" to "1",
        "dua" to "2", "loro" to "2", "two" to "2", "duaa" to "2",
        "tiga" to "3", "telu" to "3", "three" to "3", "tga" to "3",
        "empat" to "4", "papat" to "4", "four" to "4", "mpat" to "4",
        "lima" to "5", "limo" to "5", "five" to "5", "lma" to "5",
        "enam" to "6", "nem" to "6", "six" to "6", "nam" to "6",
        "tujuh" to "7", "tuju" to "7", "pitu" to "7", "seven" to "7",
        "delapan" to "8", "lapan" to "8", "wolu" to "8", "eight" to "8", "dlapan" to "8",
        "sembilan" to "9", "songo" to "9", "nine" to "9", "smbln" to "9",
        "sepuluh" to "10", "sebelas" to "11",
        "duabelas" to "12", "tigabelas" to "13", "empatbelas" to "14", "limabelas" to "15",
        "enambelas" to "16", "tujuhbelas" to "17", "delapanbelas" to "18", "sembilanbelas" to "19",
        "duapuluh" to "20", "tigapuluh" to "30", "empatpuluh" to "40", "limapuluh" to "50",
        "enampuluh" to "60", "tujuhpuluh" to "70", "delapanpuluh" to "80", "sembilanpuluh" to "90"
    )

    private val connectors: Set<String> = setOf(
        "dan", "terus", "trus", "lalu", "sama", "spasi", "strip", "plus", "kode",
        "belas", "puluh", "ratus"
    )

    fun detect(content: String): ContactDetectionResult {
        val lower = content.trim().lowercase()
        if (lower.isEmpty()) return ContactDetectionResult(false)

        // 1. Tautan langsung WhatsApp atau tautan tel:
        if (waLinkRegex.containsMatchIn(lower)) {
            return ContactDetectionResult(true, "Terdeteksi tautan WhatsApp/telepon.")
        }

        // Normalisasi tanda petik dalam kata agar "wa'alaikumsalam" tidak memicu kata kunci "wa"
        val normalizedForKeywords = innerApostropheRegex.replace(lower, "")
        val hasContactKeyword = contactKeywordRegex.containsMatchIn(normalizedForKeywords) ||
            spacedWaRegex.containsMatchIn(normalizedForKeywords)

        // 2. Deteksi rangkaian kata angka yang digabung tanpa spasi (mis. kosongdelapansatuduatigaempat)
        val alphaOnly = nonAlphaRegex.replace(lower, "")
        if (concatSixWordsRegex.containsMatchIn(alphaOnly)) {
            return ContactDetectionResult(true, "Terdeteksi nomor telepon/WA ditulis dengan huruf.")
        }

        // 3. Tokenisasi angka, kata angka, substitusi huruf (o/l), dan campuran
        val tokens = tokenSplitRegex.split(lower).filter { it.isNotBlank() }
        val clusters = mutableListOf<String>()
        var currentCluster = StringBuilder()
        var totalExtractedDigits = 0

        for (tok in tokens) {
            val digitChunk: String? = when {
                digitsOnlyRegex.matches(tok) -> tok
                wordToDigit.containsKey(tok) -> wordToDigit[tok]
                tok == "o" && currentCluster.isNotEmpty() -> "0"
                leetTokenRegex.matches(tok) && hasDigitRegex.containsMatchIn(tok) -> {
                    tok.replace('o', '0').replace('l', '1')
                }
                mixedWordDigitRegex.matches(tok) -> {
                    val converted = wordChunkRegex.replace(tok) { match ->
                        wordToDigit[match.value.lowercase()].orEmpty()
                    }
                    if (digitsOnlyRegex.matches(converted)) converted else null
                }
                else -> null
            }

            if (digitChunk != null) {
                currentCluster.append(digitChunk)
                totalExtractedDigits += digitChunk.length
            } else if (tok in connectors && currentCluster.isNotEmpty()) {
                continue
            } else {
                if (currentCluster.isNotEmpty()) {
                    clusters.add(currentCluster.toString())
                    currentCluster = StringBuilder()
                }
            }
        }
        if (currentCluster.isNotEmpty()) {
            clusters.add(currentCluster.toString())
        }

        for (cluster in clusters) {
            val len = cluster.length
            if (len >= 8) {
                return ContactDetectionResult(true, "Terdeteksi nomor telepon/WA dalam pesan.")
            }
            if (len >= 7 && (cluster.startsWith("08") || cluster.startsWith("628") || cluster.startsWith("6208"))) {
                return ContactDetectionResult(true, "Terdeteksi nomor HP/WhatsApp Indonesia.")
            }
            if (hasContactKeyword && len >= 5) {
                return ContactDetectionResult(true, "Terdeteksi nomor kontak/WhatsApp dalam pesan.")
            }
        }

        if (hasContactKeyword && totalExtractedDigits >= 6) {
            return ContactDetectionResult(true, "Terdeteksi potongan nomor kontak/WhatsApp dalam pesan.")
        }

        return ContactDetectionResult(false)
    }
}
