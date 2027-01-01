/*
Usage:

@Composable
fun BrowserBar() {
    var input by remember { mutableStateOf(TextFieldValue("")) }
    val focus = remember { FocusRequester() }

    Column {
        Text(WebProps.WebUrlDisplayText("https://example.com", null))

        Row {
            BrowserInput(
                inputText = input,
                onValueChange = { input = it },
                focusRequester = focus,
                isEditing = true,
                onAction = { /* Search or navigate */ }
            )
        }

        WebProps.TabCounter(
            tabCount = 1,
            onClick = { /* Open tabs */ }
        )
    }
}
*/

package com.example.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*


object WebProps {

    @Composable
    fun TabCounter(
        tabCount: Int,
        onClick: Do
    ) {
        Box(
            Mod.s(24)
                .border(2.dp, white, RoundedCornerShape(6.dp))
                .click { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                "$tabCount",
                color = white,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    fun WebUrlDisplayText(url: Str?, title: Str?): Str {
        val safeUrl = url ?: ""

        if (safeUrl.isBlank() || safeUrl == "about:blank") {
            return "Search or type URL"
        }

        return Uri.parse(safeUrl).host
            ?: title?.takeIf { it.isNotBlank() }
            ?: safeUrl
    }
}


@Composable
fun RowScope.BrowserInput(
    inputText: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    focusRequester: FocusRequester,
    isEditing: Bool,
    onEditingChanged: ((Bool) -> Unit)? = null,
    onAction: Do = {}
) {
    BasicTextField(
        value = inputText,
        onValueChange = onValueChange,
        singleLine = yes,
        textStyle = TextStyle(
            color = white,
            fontSize = 15.sp
        ),
        keyboardOptions = KeyboardOptions(
            imeAction = ImeAction.Search,
            keyboardType = KeyboardType.Uri
        ),
        keyboardActions = KeyboardActions(
            onSearch = { onAction() },
            onGo = { onAction() }
        ),
        decorationBox = { innerTextField ->
            Box(Modifier.weight(1f)) {
                if (inputText.text.isEmpty()) {
                    Text(
                        "Search or type URL",
                        color = white.copy(alpha = 0.55f),
                        fontSize = 14.sp
                    )
                }
                innerTextField()
            }
        },
        modifier = Mod
            .weight(1f)
            .h(42)
            .background(gray, RoundedCornerShape(24.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .focusRequester(focusRequester)
            .onFocusChanged {
                onEditingChanged?.invoke(it.isFocused)
            }
    )
}
