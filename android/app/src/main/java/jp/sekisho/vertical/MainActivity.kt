package jp.sekisho.vertical

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import jp.sekisho.vertical.data.Prefs
import jp.sekisho.vertical.shift.ShiftWorker
import jp.sekisho.vertical.ui.Fonts
import jp.sekisho.vertical.ui.MainScreen
import androidx.compose.ui.unit.dp
import jp.sekisho.vertical.ui.MainViewModel
import jp.sekisho.vertical.ui.Palette
import jp.sekisho.vertical.ui.c
import jp.sekisho.vertical.widget.EXTRA_MANGA
import jp.sekisho.vertical.widget.EXTRA_MANGA_ADD
import jp.sekisho.vertical.widget.EXTRA_MANGA_ID
import jp.sekisho.vertical.widget.WeekWidgetReceiver
import jp.sekisho.vertical.widget.WidgetUpdater

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 明るい上部バーに合わせて、ステータスバーのアイコンを濃い色にする
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(Palette.BG, Palette.BG))

        if (WeekWidgetReceiver.hasAnyWidget(this)) WidgetUpdater.schedule(this)
        if (Prefs(this).shiftEnabled) ShiftWorker.schedule(this)
        handleIntent(intent)

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = c(Palette.COPPER),
                    onPrimary = c(Palette.PAPER),
                    secondary = c(Palette.SUB),
                    background = c(Palette.BG),
                    surface = c(Palette.PAPER),
                    surfaceContainerHigh = c(Palette.PAPER),
                    onSurface = c(Palette.INK),
                    outline = c(Palette.LINE),
                ),
                typography = Fonts.typography(),
                shapes = androidx.compose.material3.Shapes(
                    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(2.dp),
                    small = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                    medium = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
                    large = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                ),
            ) {
                MainScreen(vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** シフト表の通知から開いたときは確認画面を出す */
    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(ShiftWorker.EXTRA_OPEN_SHIFT, false) == true) vm.openShiftDialog()
        // 漫画リストのウィジェットから開いたとき
        val i = intent ?: return
        val mangaId = i.getStringExtra(EXTRA_MANGA_ID)
        when {
            i.getBooleanExtra(EXTRA_MANGA_ADD, false) -> vm.openManga(add = true)
            mangaId != null -> vm.openManga(id = mangaId)
            i.getBooleanExtra(EXTRA_MANGA, false) -> vm.openManga()
        }
        // 同じ操作を画面の回転などで繰り返さない
        i.removeExtra(EXTRA_MANGA_ADD); i.removeExtra(EXTRA_MANGA_ID); i.removeExtra(EXTRA_MANGA)
    }
}
