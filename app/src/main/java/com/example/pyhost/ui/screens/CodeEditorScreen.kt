package com.example.pyhost.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pyhost.ui.EditorDocument
import com.example.pyhost.ui.components.LtrText
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.ServerEmeraldBright
import com.example.ui.theme.TerminalBg
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalPrompt
import com.example.ui.theme.TerminalText

@Composable
fun CodeEditorScreen(
    document: EditorDocument,
    fontSizeSp: Int,
    onContentChange: (String) -> Unit,
    onCheckSyntax: () -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val lineCount = remember(document.content) {
        document.content.count { it == '\n' } + 1
    }
    val snippets = listOf("import ", "def ", "class ", "print()", "if __name__ == '__main__':", "try:\n    ", "    ")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TerminalBg)
    ) {
        // Editor Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("editor_close_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                    Column {
                        LtrText(
                            text = document.fileName,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoCodeFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = "$lineCount سطر • UTF-8",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(end = 6.dp)) {
                    if (document.fileName.endsWith(".py", ignoreCase = true)) {
                        OutlinedButton(
                            onClick = onCheckSyntax,
                            modifier = Modifier.testTag("editor_syntax_btn"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("فحص")
                        }
                    }
                    Button(
                        onClick = onSave,
                        modifier = Modifier.testTag("editor_save_btn"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حفظ")
                    }
                }
            }
        }

        // Syntax Check Banner
        val syntax = document.syntaxResult
        if (syntax != null) {
            val bg = if (syntax.valid) Color(0xFF122D1B) else Color(0xFF3B1517)
            val fg = if (syntax.valid) ServerEmeraldBright else CriticalCrimson
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (syntax.valid) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = syntax.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = fg
                )
            }
        }

        // Code Canvas with Line Numbers (Forced LTR)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val vScroll = rememberScrollState()
            val hScroll = rememberScrollState()
            val lineHeightSp = (fontSizeSp + 6).sp

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(vScroll)
                    .padding(vertical = 8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Line number gutter
                    Column(
                        modifier = Modifier
                            .width(44.dp)
                            .background(Color(0xFF0D1117))
                            .border(width = 0.5.dp, color = TerminalBorder)
                            .padding(end = 6.dp, top = 2.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        for (i in 1..lineCount) {
                            Text(
                                text = i.toString(),
                                color = if (syntax != null && !syntax.valid && syntax.line == i) CriticalCrimson else Color(0xFF484F58),
                                fontFamily = MonoCodeFamily,
                                fontSize = fontSizeSp.sp,
                                lineHeight = lineHeightSp,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                    // Editable code body
                    BasicTextField(
                        value = document.content,
                        onValueChange = onContentChange,
                        textStyle = TextStyle(
                            color = TerminalText,
                            fontFamily = MonoCodeFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = lineHeightSp
                        ),
                        cursorBrush = SolidColor(TerminalPrompt),
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(hScroll)
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                            .testTag("code_editor_input")
                    )
                }
            }
        }

        // Quick Python Snippet Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            snippets.forEach { snip ->
                val label = when (snip) {
                    "    " -> "TAB"
                    "try:\n    " -> "try:"
                    else -> snip.trim()
                }
                Surface(
                    onClick = { onContentChange(document.content + snip) },
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.height(48.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LtrText(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = TerminalPrompt
                        )
                    }
                }
            }
        }
    }
}
