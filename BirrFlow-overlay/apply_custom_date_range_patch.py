from pathlib import Path
p = Path("app/src/main/java/com/birrflow/app/ui/screens/InsightsScreen.kt")
s = p.read_text()

def add_after(old, new):
    global s
    if old not in s: raise SystemExit("Patch anchor missing: " + old[:100])
    s = s.replace(old, new, 1)

add_after("import com.birrflow.app.ui.theme.LocalHide\n",
"""import com.birrflow.app.ui.theme.LocalHide
import android.app.DatePickerDialog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import java.time.LocalDate
""")

add_after("    val hideAmounts = LocalHide.current\n",
"""    val hideAmounts = LocalHide.current
    val context = LocalContext.current
    var customMode by remember { mutableStateOf(false) }
    var customStart by remember { mutableStateOf(LocalDate.now(EAT).minusMonths(1)) }
    var customEnd by remember { mutableStateOf(LocalDate.now(EAT)) }
    var datePickerTarget by remember { mutableStateOf<Int?>(null) }
""")

add_after("    val range = remember(period, now) { Periods.range(period, now) }\n",
"""    val range = remember(period, now, customMode, customStart, customEnd) {
        if (customMode) {
            TimeRange(
                customStart.atStartOfDay(EAT).toInstant().toEpochMilli(),
                customEnd.plusDays(1).atStartOfDay(EAT).toInstant().toEpochMilli()
            )
        } else Periods.range(period, now)
    }
""")

add_after("    val dayLabels = if (am) listOf(\"ሰኞ\", \"ማክ\", \"ረቡ\", \"ሐሙ\", \"ዓር\", \"ቅዳ\", \"እሑ\") else listOf(\"Mon\", \"Tue\", \"Wed\", \"Thu\", \"Fri\", \"Sat\", \"Sun\")\n",
"""    val dayLabels = if (am) listOf("ሰኞ", "ማክ", "ረቡ", "ሐሙ", "ዓር", "ቅዳ", "እሑ") else listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    LaunchedEffect(datePickerTarget) {
        val target = datePickerTarget ?: return@LaunchedEffect
        val initial = if (target == 0) customStart else customEnd
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val chosen = LocalDate.of(year, month + 1, day)
                if (target == 0) {
                    customStart = chosen
                    if (customEnd.isBefore(chosen)) customEnd = chosen
                    datePickerTarget = 1
                } else {
                    customEnd = chosen
                    if (customStart.isAfter(chosen)) customStart = chosen
                    datePickerTarget = null
                }
            },
            initial.year, initial.monthValue - 1, initial.dayOfMonth
        ).apply {
            setOnCancelListener { datePickerTarget = null }
            show()
        }
    }
""")

add_after("            PeriodChips(period, { vm.period = it; selSlice = null })\n",
"""            PeriodChips(period, { vm.period = it; customMode = false; selSlice = null })
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                com.birrflow.app.ui.components.BfChip(
                    tr("Custom dates", "ብጁ ቀናት"),
                    customMode,
                    { customMode = true; datePickerTarget = 0 },
                    color = c.violet
                )
                if (customMode) {
                    Column(Modifier.weight(1f)) {
                        Text("${customStart}  –  ${customEnd}", style = Tx.small, color = c.text)
                        Text(tr("Tap Custom dates to change", "ለመቀየር ብጁ ቀናትን ይጫኑ"), style = Tx.small, color = c.textFaint)
                    }
                }
            }
""")

# Add the model import required by the custom range.
add_after("import com.birrflow.app.core.Periods\n", "import com.birrflow.app.core.Periods\nimport com.birrflow.app.core.TimeRange\n")
# Show a clear total for exactly the active period/range.
add_after("""            GlassCard(Modifier.fillMaxWidth().cascadeIn(0)) {
                SectionHeader(tr("Banks & e-money providers", "Baankii fi tajaajila maallaqa elektirooniksii"))""",
"""            GlassCard(Modifier.fillMaxWidth().cascadeIn(0)) {
                SectionHeader(tr("Totals for this range", "Waliigala yeroo kanaa"))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Money in", "Galii"), style = Tx.small, color = c.income)
                        MoneyText(sum.incomeMinor, Tx.num, c.income, hideAmounts)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(tr("Money out", "Baasi"), style = Tx.small, color = c.expense)
                        MoneyText(sum.expenseMinor, Tx.num, c.expense, hideAmounts)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(tr("Net", "Haftee"), style = Tx.small, color = c.textDim)
                        MoneyText(sum.profitMinor, Tx.num, c.text, hideAmounts)
                    }
                }
                Text("${sum.count} ${tr("transactions in selected dates", "daldala guyyaa filatame keessatti")}", style = Tx.small, color = c.textDim)
            }

            GlassCard(Modifier.fillMaxWidth().cascadeIn(1)) {
                SectionHeader(tr("Banks & e-money providers", "Baankii fi tajaajila maallaqa elektirooniksii"))""")

p.write_text(s)
