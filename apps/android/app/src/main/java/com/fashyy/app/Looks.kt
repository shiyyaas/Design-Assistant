package com.fashyy.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*

fun slot(category: String) = when (category) {
    "bottoms" -> "bottom"
    "outerwear", "shoes" -> category
    else -> "top"
}

@Composable
fun Looks(app: AppState) {
    val pieces = app.garments.associateBy { it.id }
    if (app.page == PageId.Looks) {
        Column(Modifier.padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Header(app,"Wardrobe","New look", refresh = true) {
                app.draft = Look("","",emptyList())
                app.open(PageId.Builder)
            }
            Tabs(app)
            if (app.looks.isEmpty()) Text("No saved looks yet. Combine pieces from your wardrobe.")
            app.looks.forEach { look ->
                val missing = look.items.count { it.id !in pieces }
                Section(look.name) {
                    if (missing > 0) Hint("$missing unavailable · Needs fix")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        look.items.forEach { piece ->
                            pieces[piece.id]?.let { Photo(app,it,Modifier.size(100.dp)) }
                                ?: Box(Modifier.size(100.dp).background(Panel),contentAlignment = Alignment.Center) { Label("Missing") }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Action(if (missing > 0) "Resolve" else "Edit", Modifier.weight(1f)) {
                            app.draft = look
                            app.open(if (missing > 0) PageId.Repair else PageId.Builder)
                        }
                        Action("Delete",enabled = !app.busy) {
                            app.ask("Delete look?", "Remove ${look.name} from saved looks?", "Delete") {
                                app.task({ app.studio.deleteLook(look.id) }) { app.refresh() }
                            }
                        }
                    }
                }
            }
        }
        return
    }
    val draft = app.draft ?: return
    val repair = app.page == PageId.Repair
    var selected by remember { mutableStateOf(draft.items.firstOrNull { it.id !in pieces }?.slot ?: "top") }
    var undo by remember { mutableStateOf<Look?>(null) }
    var name by remember { mutableStateOf(draft.name) }
    fun change(items: List<Piece>) {
        undo = draft
        app.draft = draft.copy(items = items)
        app.dirty = true
    }
    val missing = draft.items.filter { it.id !in pieces }
    Page(if (repair) draft.name else "Look builder", app::back) {
        if (missing.isNotEmpty()) {
            Hint("${missing.size} of ${draft.items.size} pieces unavailable")
            Text("Replace or remove unavailable pieces to restore the outfit.")
        }
        Field(name,"Look name") { name = it; app.dirty = true }
        if (!repair) Choices(listOf("top","bottom","shoes","outerwear"),selected) { selected = it }
        draft.items.forEachIndexed { index, piece ->
            val item = pieces[piece.id]
            Section(piece.slot + if (piece.pinned) " · pinned" else "") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item != null) Photo(app,item,Modifier.size(80.dp))
                    Text(item?.let { app.data!!.name(it) } ?: "Missing garment",Modifier.weight(1f).padding(8.dp))
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (item == null || !piece.pinned) {
                        Action("Replace",filled = selected == piece.slot) { selected = piece.slot }
                        Action("Remove") { change(draft.items - piece) }
                    }
                    if (item != null && !repair) {
                        Action(if (piece.pinned) "Unpin" else "Pin") {
                            change(draft.items.map { if (it == piece) it.copy(pinned = !it.pinned) else it })
                        }
                        if (index > 0) Action("Move up") {
                            change(draft.items.toMutableList().apply { add(index-1,removeAt(index)) })
                        }
                        if (item.eligible) Action("Preview") { app.mirrorSelection = item; app.open(PageId.Permission) }
                    }
                }
            }
        }
        if (missing.isNotEmpty()) Action("Remove all missing items") { change(draft.items - missing.toSet()) }
        val chosen = draft.items.find { it.slot == selected }
        if (chosen?.pinned != true || chosen.id !in pieces) {
            val choices = app.garments.filter { slot(it.category) == selected && draft.items.none { p -> p.id == it.id } }
            Label("Choose $selected")
            if (choices.isEmpty()) Text("No other pieces in this category.")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                choices.forEach { garment ->
                    Column(Modifier.width(114.dp).clickable {
                        val newPiece = Piece(garment.id,selected)
                        change(if (chosen == null) draft.items + newPiece else draft.items.map { if (it == chosen) newPiece else it })
                        missing.firstOrNull { it != chosen }?.let { selected = it.slot }
                    }) {
                        Photo(app,garment,Modifier.size(114.dp))
                        Text(app.data!!.name(garment))
                    }
                }
            }
        }
        ActionRow {
        Action("Undo",Modifier.weight(1f),enabled = undo != null) { app.draft = undo; undo = null }
        Action("Save look",Modifier.weight(1f),true, name.isNotBlank() && name.length <= 120 && missing.isEmpty() && !app.busy) {
            app.task({ app.studio.saveLook(draft.copy(name = name.trim())) }) {
                app.root(PageId.Looks)
                app.refresh()
            }
        }
        }
    }
}
