/*
Usage:

TopWebBar(
    activeTab = activeTab,
    tabCount = 1,
    onGoHome = { ... },
    onOpenTabs = { ... },
    onNavigate = { url -> ... }
)
*/

package com.example.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.*
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*

@Composable
fun RowScope.TopWebBar(
    activeTab: ActiveTabState?,
    tabCount: Int,
    isEditingExternally: Bool? = null,
    onGoHome: Do,
    onOpenTabs: Do,
    onNavigate: (Str) -> Unit,
    onEditingChanged: ((Bool) -> Unit)? = null
) {
    var editing by r(no)
    var input by r(activeTab?.url) {
        mutableStateOf(TextFieldValue(activeTab?.url ?: ""))
    }

    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val requester = r { FocusRequester() }

    fun close() {
        editing = no
        onEditingChanged?.invoke(no)
        keyboard?.hide()
        focus.clearFocus(force = yes)
    }

    fun submit() {
        val text = input.text.trim()
        if (text.isBlank()) return

        close()
        onNavigate(text)
    }

    RunOnce(isEditingExternally) {
        if (isEditingExternally == no && editing) {
            close()
            input = TextFieldValue(activeTab?.url ?: "")
        }
    }

    BackHandler(enabled = editing) {
        close()
    }

    if (editing) {
        EasyRow(
            Mod.weight(1f).h(40).background(gray, RoundedCornerShape(20.dp))
        ) {
            move(10)

            BrowserInput(
                inputText = input,
                onValueChange = { input = it },
                focusRequester = requester,
                isEditing = editing,
                onEditingChanged = { editing = it },
                onAction = { submit() }
            )
        }

        RunOnce {
            requester.requestFocus()
            keyboard?.show()
        }
    } else {
        Icon.Menu()

        EasyRow(
            Mod.weight(1f).h(40)
                .background(gray, RoundedCornerShape(20.dp))
                .click {
                    editing = yes
                    onEditingChanged?.invoke(yes)

                    val url = activeTab?.url ?: ""
                    input = TextFieldValue(
                        if (url == "about:blank") "" else url,
                        TextRange(if (url == "about:blank") 0 else url.length)
                    )
                }
        ) {
            move(10)

            val text = r(activeTab?.url, activeTab?.title) {
                WebProps.WebUrlDisplayText(activeTab?.url, activeTab?.title)
            }

            Text(
                text = text.white(),
                fontSize = 13.sp,
                overflow = TextOverflow.Ellipsis
            )
        }

        move(10)
        Icon.Add()

        move(10)
        WebProps.TabCounter(tabCount) {
            onOpenTabs()
        }

        move(10)
        Icon.MoreMenu()

        move(5)
    }
}
