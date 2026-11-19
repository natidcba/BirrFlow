from pathlib import Path
ROOT = Path(__file__).resolve().parent
def edit(rel, old, new):
    p = ROOT / rel
    s = p.read_text()
    if old not in s: raise SystemExit(f"Patch anchor missing in {rel}: {old[:80]!r}")
    p.write_text(s.replace(old, new, 1))

edit("app/src/main/java/com/birrflow/app/core/Models.kt",
"""    SIINQEE("Siinqee", 0xFF58C7F3, "siinqee", "siinqeebank"),
    MPESA("M-PESA", 0xFF4CD964, "mpesa", "safaricom"),
    CASH("Cash", 0xFF9AA4B2),""",
"""    SIINQEE("Siinqee", 0xFF58C7F3, "siinqee", "siinqeebank"),
    MPESA("M-PESA", 0xFF4CD964, "mpesa", "safaricom"),
    OROMIA("Oromia", 0xFF4B9D72, "oromia", "oromiabank"),
    LION("Lion International", 0xFFDA8B38, "lion", "lionbank", "anbesa", "anbesabank"),
    DBE("Development Bank", 0xFF5377B8, "dbe", "developmentbankofethiopia"),
    DEBUB_GLOBAL("Debub Global", 0xFF3D9B8C, "debubglobal", "debubglobalbank"),
    GLOBAL("Global Bank", 0xFF5267A8, "globalbank"),
    ZAMZAM("ZamZam", 0xFF43A88A, "zamzam", "zamzambank"),
    HIJRA("Hijra", 0xFF3D8C7A, "hijra", "hijrabank"),
    GOH_BETOTCH("Goh Betoch", 0xFFB58A55, "gohbetoch", "gohbetochbank"),
    AMHARA("Amhara", 0xFFB94C55, "amhara", "amharabank"),
    AHADU("Ahadu", 0xFF4E87C8, "ahadu", "ahadubank"),
    TSEHAY("Tsehay", 0xFFE0A43A, "tsehay", "tsehaybank"),
    TSEDEY("Tsedey", 0xFF5B9B68, "tsedey", "tsedeybank"),
    SHABELLE("Shabelle", 0xFF4E9EAD, "shabelle", "shabellebank"),
    SIDAMA("Sidama", 0xFF8B68B2, "sidama", "sidamabank"),
    GADAA("Gadaa", 0xFFB07C42, "gadaa", "gadaabank"),
    OMO("Omo", 0xFF4A9A86, "omobank", "omo"),
    BERHAN("Berhan", 0xFFCC9A45, "berhan", "berhanbank"),
    RAMMIS("Rammis", 0xFF5585A8, "rammis", "rammisbank"),
    SIKET("Siket", 0xFF8C6C9F, "siket", "siketbank"),
    ADDIS("Addis Bank", 0xFF5C91B9, "addisbank", "addis"),
    ADDIS_INTERNATIONAL("Addis International", 0xFF6B8DA8, "addisinternational", "addisinternationalbank"),
    EBIRR("e-Birr", 0xFF53A86B, "ebirr", "e-birr"),
    HELLOCASH("HelloCash", 0xFFFFA34D, "hellocash", "hello cash"),
    MBIRR("M-Birr", 0xFF3E9A73, "mbirr", "m-birr"),
    KACHA("Kacha", 0xFF38A6B5, "kacha", "kachadfs"),
    YAYA("Yaya Wallet", 0xFF6C83C6, "yaya", "yayawallet"),
    GIZEPAY("GizePay", 0xFF7D69B4, "gizepay", "gize pay"),
    VITABIRR("VitaBirr (pilot)", 0xFF6A9A53, "vitabirr", "vita birr"),
    TOLOPAY("ToloPay (pilot)", 0xFF4D9AA0, "tolopay", "tolo pay"),
    FINPAY("FinPay (pilot)", 0xFF5388B7, "finpay", "fin pay"),
    ADMASPAY("AdmasPay (pilot)", 0xFF9A6AB0, "admaspay", "admas pay"),
    CASH("Cash", 0xFF9AA4B2),""")

edit("app/src/main/java/com/birrflow/app/core/SmsParser.kt",
"""        "amole" to Bank.AMOLE,
        "m-pesa" to Bank.MPESA,
    )""",
"""        "amole" to Bank.AMOLE,
        "m-pesa" to Bank.MPESA,
        "zemen bank" to Bank.ZEMEN,
        "oromia bank" to Bank.OROMIA,
        "lion international bank" to Bank.LION,
        "anbesa bank" to Bank.LION,
        "development bank of ethiopia" to Bank.DBE,
        "debub global bank" to Bank.DEBUB_GLOBAL,
        "global bank" to Bank.GLOBAL,
        "zamzam bank" to Bank.ZAMZAM,
        "hijra bank" to Bank.HIJRA,
        "goh betoch bank" to Bank.GOH_BETOTCH,
        "amhara bank" to Bank.AMHARA,
        "ahadu bank" to Bank.AHADU,
        "tsehay bank" to Bank.TSEHAY,
        "tsedey bank" to Bank.TSEDEY,
        "shabelle bank" to Bank.SHABELLE,
        "sidama bank" to Bank.SIDAMA,
        "gadaa bank" to Bank.GADAA,
        "omo bank" to Bank.OMO,
        "berhan bank" to Bank.BERHAN,
        "rammis bank" to Bank.RAMMIS,
        "siket bank" to Bank.SIKET,
        "addis bank" to Bank.ADDIS,
        "e-birr" to Bank.EBIRR,
        "ebirr" to Bank.EBIRR,
        "hello cash" to Bank.HELLOCASH,
        "hellocash" to Bank.HELLOCASH,
        "m-birr" to Bank.MBIRR,
        "mbirr" to Bank.MBIRR,
        "kacha" to Bank.KACHA,
        "yaya wallet" to Bank.YAYA,
        "gizepay" to Bank.GIZEPAY,
        "vitabirr" to Bank.VITABIRR,
        "tolopay" to Bank.TOLOPAY,
        "finpay" to Bank.FINPAY,
        "admaspay" to Bank.ADMASPAY,
    )""")

edit("app/src/main/java/com/birrflow/app/core/FinanceMath.kt",
"""object Periods {
    fun range(p: Period, now: Long, zone: ZoneId = EAT): TimeRange {""",
"""object Periods {
    private fun ethiopianYearBounds(date: LocalDate): Pair<LocalDate, LocalDate> {
        val year = EthiopianCalendar.fromGregorian(date.year, date.monthValue, date.dayOfMonth).year
        var start = date
        var foundStart = false
        repeat(370) {
            if (!foundStart) {
                val e = EthiopianCalendar.fromGregorian(start.year, start.monthValue, start.dayOfMonth)
                if (e.year == year && e.month == 1 && e.day == 1) foundStart = true else start = start.minusDays(1)
            }
        }
        if (!foundStart) start = date.withDayOfYear(1)
        var end = start.plusDays(1)
        repeat(370) {
            val e = EthiopianCalendar.fromGregorian(end.year, end.monthValue, end.dayOfMonth)
            if (e.year == year + 1 && e.month == 1 && e.day == 1) return start to end
            end = end.plusDays(1)
        }
        return start to start.plusDays(365)
    }

    fun range(p: Period, now: Long, zone: ZoneId = EAT): TimeRange {""")
edit("app/src/main/java/com/birrflow/app/core/FinanceMath.kt",
"""            Period.YEAR -> { start = d.withDayOfYear(1); end = start.plusYears(1) }""",
"""            Period.YEAR -> {
                val bounds = ethiopianYearBounds(d)
                start = bounds.first
                end = bounds.second
            }""")
edit("app/src/main/java/com/birrflow/app/core/FinanceMath.kt", "            a[1] += 1\n", "            a[1] += 1L\n")
edit("app/src/main/java/com/birrflow/app/core/FinanceMath.kt",
"""data class MerchantStat(val key: String, val name: String, val totalMinor: Long, val count: Int)

object FinanceMath {""",
"""data class MerchantStat(val key: String, val name: String, val totalMinor: Long, val count: Int)
data class ProviderStat(val bank: Bank, val incomeMinor: Long, val expenseMinor: Long, val count: Int) {
    val netMinor: Long get() = incomeMinor - expenseMinor
}

object FinanceMath {""")
edit("app/src/main/java/com/birrflow/app/core/FinanceMath.kt",
"""    /** Most recent balance reported by each bank's SMS. Cash and manual entries have none. */
    fun latestBalances(list: List<Txn>): Map<Bank, Long> {""",
"""    /** Income, expenses and count by bank or wallet for the selected period. */
    fun byProvider(list: List<Txn>, range: TimeRange, ledger: Ledger?): List<ProviderStat> {
        val sums = LinkedHashMap<Bank, LongArray>()
        Bank.entries.filter { it != Bank.CASH && it != Bank.OTHER }.forEach { sums[it] = LongArray(3) }
        for (t in filter(list, range, ledger)) {
            if (t.bank == Bank.CASH || t.bank == Bank.OTHER) continue
            val a = sums.getOrPut(t.bank) { LongArray(3) }
            if (t.type == TxType.INCOME) a[0] += t.totalMinor else a[1] += t.totalMinor
            a[2] += 1L
        }
        return sums.map { (bank, a) -> ProviderStat(bank, a[0], a[1], a[2].toInt()) }
    }

    /** Most recent balance reported by each bank's SMS. Cash and manual entries have none. */
    fun latestBalances(list: List<Txn>): Map<Bank, Long> {""")

p = ROOT / "app/src/main/java/com/birrflow/app/ui/screens/InsightsScreen.kt"
s = p.read_text()
if "import androidx.compose.ui.text.style.TextAlign" not in s:
    s = s.replace("package com.birrflow.app.ui.screens\n", "package com.birrflow.app.ui.screens\n\nimport androidx.compose.ui.text.style.TextAlign\n", 1)
anchor = """    val sum = remember(txns, range, ledger) { FinanceMath.summarize(txns, range, ledger) }
"""
if anchor not in s: raise SystemExit("Insights stats state anchor missing")
s = s.replace(anchor, anchor + """    val providerStats = remember(txns, range, ledger) { FinanceMath.byProvider(txns, range, ledger) }
""", 1)
ui_anchor = """            PeriodChips(period, { vm.period = it; selSlice = null })

            if (sum.count == 0 && txns.isEmpty()) {"""
ui = """            PeriodChips(period, { vm.period = it; selSlice = null })

            GlassCard(Modifier.fillMaxWidth().cascadeIn(0)) {
                SectionHeader(tr("Banks & e-money providers", "Baankii fi tajaajila maallaqa elektirooniksii"))
                Text(tr("Statistics for the selected period · amounts in ETB", "Istaatistiksii yeroo filatameef · hanga ETB"), style = Tx.small, color = c.textDim)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Provider", "Tajaajila"), style = Tx.small, color = c.textDim, modifier = Modifier.weight(1.25f))
                    Text(tr("In", "Galii"), style = Tx.small, color = c.income, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                    Text(tr("Out", "Baasi"), style = Tx.small, color = c.expense, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                    Text(tr("Net", "Haftee"), style = Tx.small, color = c.textDim, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                }
                providerStats.forEach { stat ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1.25f)) {
                            Text(stat.bank.display, style = Tx.small, color = c.text, maxLines = 1)
                            Text(if (stat.count == 0) tr("No transactions", "Daldalli hin jiru") else "${stat.count} ${tr("transactions", "daldala")}", style = Tx.small, color = c.textFaint, maxLines = 1)
                        }
                        Text(Fmt.compact(stat.incomeMinor), style = Tx.small, color = c.income, modifier = Modifier.weight(1f), textAlign = TextAlign.End, maxLines = 1)
                        Text(Fmt.compact(stat.expenseMinor), style = Tx.small, color = c.expense, modifier = Modifier.weight(1f), textAlign = TextAlign.End, maxLines = 1)
                        Text(Fmt.compact(stat.netMinor), style = Tx.small, color = if (stat.netMinor >= 0) c.income else c.expense, modifier = Modifier.weight(1f), textAlign = TextAlign.End, maxLines = 1)
                    }
                }
            }

            if (sum.count == 0 && txns.isEmpty()) {"""
if ui_anchor not in s: raise SystemExit("Insights provider UI anchor missing")
s = s.replace(ui_anchor, ui, 1)
p.write_text(s)
