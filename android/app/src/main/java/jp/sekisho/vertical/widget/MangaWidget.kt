package jp.sekisho.vertical.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import jp.sekisho.vertical.MainActivity
import jp.sekisho.vertical.data.Manga
import jp.sekisho.vertical.data.MangaRepository
import jp.sekisho.vertical.ui.Palette

/** アプリを開いたときにする操作（ウィジェットから渡す） */
const val EXTRA_MANGA = "manga"          // 漫画リストを表示
const val EXTRA_MANGA_ID = "mangaId"     // この作品の編集画面を開く
const val EXTRA_MANGA_ADD = "mangaAdd"   // 作品の追加画面を開く

/** 漫画リストのウィジェット：作品名と、どの巻・号まで読んだか */
class MangaWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val items = MangaRepository(context).list()
        provideContent { MangaContent(items) }
    }

    companion object {
        suspend fun refresh(context: Context) = runCatching { MangaWidget().updateAll(context) }
    }
}

class MangaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MangaWidget()
}

private fun cp(argb: Int) = ColorProvider(Color(argb))

@Composable
private fun MangaContent(items: List<Manga>) {
    val size = LocalSize.current
    // 広いウィジェット（タブレット・Fold の内側画面）では文字を大きく
    val ts = (size.width.value / 260f).coerceIn(1f, 1.5f)
    val openList = actionStartActivity<MainActivity>(actionParametersOf(ActionParameters.Key<Boolean>(EXTRA_MANGA) to true))

    Column(GlanceModifier.fillMaxSize().cornerRadius(8.dp).background(cp(Palette.PAPER))) {
        Row(
            GlanceModifier.fillMaxWidth().height((30f * ts).dp).background(cp(Palette.BG)).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "漫画リスト",
                style = TextStyle(color = cp(Palette.INK), fontSize = (13f * ts).sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight().clickable(openList),
            )
            Text(
                "＋",
                style = TextStyle(color = cp(Palette.COPPER), fontSize = (18f * ts).sp, fontWeight = FontWeight.Medium),
                modifier = GlanceModifier.padding(horizontal = 8.dp).clickable(
                    actionStartActivity<MainActivity>(actionParametersOf(ActionParameters.Key<Boolean>(EXTRA_MANGA_ADD) to true)),
                ),
            )
        }
        if (items.isEmpty()) {
            Box(GlanceModifier.fillMaxSize().clickable(openList), contentAlignment = Alignment.Center) {
                Text("＋ から読んでいる漫画を追加", style = TextStyle(color = cp(Palette.SUB), fontSize = (12f * ts).sp))
            }
        } else {
            LazyColumn(GlanceModifier.fillMaxSize()) {
                items(items, itemId = { it.id.hashCode().toLong() }) { m ->
                    Column(GlanceModifier.fillMaxWidth()) {
                        Row(
                            GlanceModifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = (7f * ts).dp).clickable(
                                actionStartActivity<MainActivity>(actionParametersOf(ActionParameters.Key<String>(EXTRA_MANGA_ID) to m.id)),
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                m.title,
                                style = TextStyle(color = cp(Palette.INK), fontSize = (13f * ts).sp, fontWeight = FontWeight.Medium),
                                maxLines = 2,
                                modifier = GlanceModifier.defaultWeight(),
                            )
                            Text(
                                m.progress.ifEmpty { "—" },
                                style = TextStyle(color = cp(Palette.COPPER), fontSize = (13f * ts).sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                modifier = GlanceModifier.padding(start = 8.dp),
                            )
                        }
                        Box(GlanceModifier.fillMaxWidth().height(1.dp).background(cp(Palette.LINE_SOFT))) {}
                    }
                }
            }
        }
    }
}
