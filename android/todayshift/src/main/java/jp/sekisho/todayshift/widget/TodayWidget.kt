package jp.sekisho.todayshift.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.action.actionParametersOf
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import jp.sekisho.todayshift.MainActivity
import jp.sekisho.todayshift.ShiftRepository
import jp.sekisho.vertical.shift.ShiftParser
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

private val TITLE_H = 26.dp
private val DOW = arrayOf("月", "火", "水", "木", "金", "土", "日")
private fun cp(argb: Long) = ColorProvider(Color(argb))

/** ホーム画面ウィジェット：今日の全員のシフト */
class TodayWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { Content() }
    }
}

/** ウィジェットごとに表示している日（epochDay）と、それを選んだ時刻 */
private val ShownDayKey = longPreferencesKey("shownDay")
private val ShownAtKey = longPreferencesKey("shownAt")
private val KeyDelta = ActionParameters.Key<Int>("delta")

/** ‹ › で選んだ日は、1時間たつか日付が変わると今日に戻す */
private const val KEEP_MS = 60 * 60 * 1000L

private fun shownDate(prefs: Preferences, today: LocalDate): LocalDate {
    val day = prefs[ShownDayKey] ?: return today
    val at = prefs[ShownAtKey] ?: return today
    val setOn = java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    if (System.currentTimeMillis() - at > KEEP_MS || setOn != today) return today
    return LocalDate.ofEpochDay(day)
}

@Composable
private fun Content() {
    val context = LocalContext.current
    // 描き直すたびに、端末に保存してある最新のシフト表を読む
    val repo = ShiftRepository(context)
    val sheet = repo.cached()
    val myName = repo.myName
    val size = LocalSize.current
    val today = LocalDate.now()
    val now = LocalTime.now()
    val shown = shownDate(currentState<Preferences>(), today)
    val isToday = shown == today
    val day = sheet?.let { ShiftParser.day(it.grid, it.roster, shown) }
    val openApp = actionStartActivity<MainActivity>()
    val dowColor = when (shown.dayOfWeek.value) { 6 -> 0xFF3D7FD9; 7 -> 0xFFE0473D; else -> 0xFF2B2B2B }
    val label = when (shown) {
        today -> "今日のシフト"
        today.plusDays(1) -> "明日のシフト"
        today.minusDays(1) -> "昨日のシフト"
        else -> "のシフト"
    }

    Column(GlanceModifier.fillMaxSize().cornerRadius(12.dp).background(cp(0xFFFFFDF7))) {
        Row(
            GlanceModifier.fillMaxWidth().height(TITLE_H).background(cp(0xFFF1EEE6)).padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavButton("‹", -1)
            val title = "${shown.monthValue}/${shown.dayOfMonth}(${DOW[shown.dayOfWeek.value - 1]}) $label"
            Text(
                // 今日以外は「今日」ボタンを真ん中に置くので、日付は短く（「12/2(水) 明日」）
                if (isToday) title else title.removeSuffix("のシフト").trimEnd(),
                style = TextStyle(color = cp(dowColor), fontSize = 13.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight().padding(horizontal = 4.dp).clickable(openApp),
            )
            if (!isToday) {
                // 「今日」は ‹ › から離して真ん中に（押し間違い防止）
                Box(
                    GlanceModifier.width(52.dp).fillMaxHeight()
                        .clickable(actionRunCallback<ShowDayAction>(actionParametersOf(KeyDelta to 0))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("今日", style = TextStyle(color = cp(0xFFA8693F), fontSize = 12.sp, fontWeight = FontWeight.Medium))
                }
                Spacer(GlanceModifier.defaultWeight().fillMaxHeight().clickable(openApp))
            }
            NavButton("›", 1)
            Text(
                "⟳",
                style = TextStyle(color = cp(0xFF2B2B2B), fontSize = 16.sp),
                modifier = GlanceModifier.padding(horizontal = 6.dp).clickable(actionRunCallback<RefreshAction>()),
            )
        }
        val message = when {
            sheet == null -> "アプリを開いてシフト表を読み込んでください"
            day == null -> "シフト表にこの日がありません"
            day.rows.all { it.cells.isEmpty() } -> if (isToday) "今日はシフトがありません" else "この日はシフトがありません"
            else -> null
        }
        if (message != null || day == null) {
            Box(GlanceModifier.fillMaxSize().clickable(openApp), contentAlignment = Alignment.Center) {
                Text(message ?: "", style = TextStyle(color = cp(0xFF777777), fontSize = 12.sp))
            }
        } else {
            val bitmap = TableRenderer.render(
                day, myName, if (isToday) now.hour * 60 + now.minute else null,
                size.width.value, (size.height - TITLE_H).value.coerceAtLeast(40f),
                context.resources.displayMetrics.density,
            )
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = "${shown.monthValue}月${shown.dayOfMonth}日の全員のシフト",
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize().clickable(openApp),
            )
        }
    }
}

/** タイトル行の ‹ › ボタン（押しやすいよう幅を広めにとる） */
@Composable
private fun NavButton(text: String, delta: Int) {
    Box(
        GlanceModifier.width(30.dp).fillMaxHeight()
            .clickable(actionRunCallback<ShowDayAction>(actionParametersOf(KeyDelta to delta))),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = TextStyle(color = cp(0xFF2B2B2B), fontSize = 20.sp, fontWeight = FontWeight.Medium))
    }
}

/** ‹ ›：前の日・次の日を表示。delta = 0 は今日に戻す（ウィジェットごと） */
class ShowDayAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val delta = parameters[KeyDelta] ?: 0
        val today = LocalDate.now()
        updateAppWidgetState(context, glanceId) { prefs ->
            val target = if (delta == 0) today else shownDate(prefs, today).plusDays(delta.toLong())
            prefs[ShownDayKey] = target.toEpochDay()
            prefs[ShownAtKey] = System.currentTimeMillis()
        }
        TodayWidget().update(context, glanceId)
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        TodayRefreshWorker.schedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WorkManager.getInstance(context).cancelUniqueWork(TodayRefreshWorker.WORK)
    }
}

/** ⟳：シフト表を読み込み直して描き直す */
class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        runCatching { ShiftRepository(context).fetch() }
        TodayWidget().updateAll(context)
    }
}

/** 30分ごとにシフト表を読み込み直し、今の時間帯の色付け・日付の切り替わりも反映 */
class TodayRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repo = ShiftRepository(applicationContext)
        if (repo.url.isNotBlank()) runCatching { repo.fetch() }
        TodayWidget().updateAll(applicationContext)
        return Result.success()
    }

    companion object {
        const val WORK = "today-widget-refresh"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<TodayRefreshWorker>(30, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, req)
        }
    }
}
