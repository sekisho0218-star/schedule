package jp.sekisho.vertical.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.sekisho.vertical.data.Manga

/** 漫画リスト：作品名と、どの巻・号まで読んだか */
@Composable
fun MangaScreen(items: List<Manga>, onAdd: () -> Unit, onEdit: (Manga) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(c(Palette.PAPER))
                    .clickable(onClick = onAdd).padding(14.dp),
                contentAlignment = Alignment.Center,
            ) { Text("＋ 作品を追加", color = c(Palette.COPPER), fontSize = 15.sp, fontWeight = FontWeight.Medium) }
        }
        if (items.isEmpty()) item {
            Text(
                "読んでいる漫画を追加すると、どの巻・号まで読んだかをここに残せます。\nホーム画面に「漫画リスト」ウィジェットも置けます。",
                color = c(Palette.SUB), fontSize = 13.sp, modifier = Modifier.padding(8.dp),
            )
        }
        items(items, key = { it.id }) { m ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(c(Palette.PAPER))
                    .clickable { onEdit(m) }.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    m.title, color = c(Palette.INK), fontSize = 16.sp, fontWeight = FontWeight.Medium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                Text(
                    m.progress.ifEmpty { "—" }, color = c(Palette.COPPER), fontSize = 16.sp, fontWeight = FontWeight.Medium,
                    maxLines = 1, modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
    }
}

/** 作品の追加・編集（manga が null なら追加） */
@Composable
fun MangaEditDialog(
    manga: Manga?,
    onDismiss: () -> Unit,
    onSave: (title: String, progress: String) -> Unit,
    onDelete: () -> Unit,
) {
    var title by remember { mutableStateOf(manga?.title ?: "") }
    var progress by remember { mutableStateOf(manga?.progress ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (manga == null) "作品を追加" else "読んだところ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title, onValueChange = { title = it }, label = { Text("作品名") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = progress, onValueChange = { progress = it }, label = { Text("どこまで読んだか") },
                    placeholder = { Text("例：12巻／2027年3号") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = { onSave(title, progress); onDismiss() }) { Text("保存") }
        },
        dismissButton = {
            Row {
                if (manga != null) TextButton(onClick = { confirmDelete = true }) { Text("削除", color = c(Palette.SUN)) }
                TextButton(onClick = onDismiss) { Text("キャンセル") }
            }
        },
    )
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        text = { Text("「${manga?.title}」をリストから削除しますか？") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete(); onDismiss() }) { Text("削除", color = c(Palette.SUN)) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("キャンセル") } },
    )
}
