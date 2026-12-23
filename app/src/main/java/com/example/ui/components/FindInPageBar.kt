package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*


@Composable
fun FindInPageBar(
    query: Str,
    matchCurrent: Int,
    matchTotal: Int,
    onQueryChange: (Str) -> Unit,
    onFindNext: (Bool) -> Unit,
    onClose: Do,
    modifier: Mod = Mod
) {
    val focusRequester = r { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 4.dp,
        modifier = modifier
            .maxW()
            .testTag("find_in_page_bar")
    ) {
        Column(Mod.maxW()) {
            Row(
                Mod
                    .maxW()
                    .space(8, 6),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Search Input Field
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = "Find in page…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            icon = Icons.Default.Search,
                            color = MaterialTheme.colorScheme.primary,
                            size = 20
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Mod.s(36)
                                    .testTag("find_in_page_clear")
                            ) {
                                Icon(
                                    icon = Icons.Default.Close,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    size = 18
                                )
                            }
                        }
                    },
                    singleLine = yes,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        onFindNext(yes)
                    }),
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Mod
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag("find_in_page_input")
                )

                // Match Counter Badge (e.g., "2/8" or "0/0")
                AnimatedVisibility(
                    visible = query.isNotBlank(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Box(
                        Mod
                            .space(start = 6.dp)
                            .background(
                                color = if (matchTotal > 0) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                },
                                shape = CircleShape
                            )
                            .space(8, 4)
                            .testTag("find_in_page_counter"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (matchTotal > 0) "$matchCurrent/$matchTotal" else "0/0",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (matchTotal > 0) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                    }
                }

                // Previous match navigation button
                IconButton(
                    onClick = { onFindNext(no) },
                    enabled = matchTotal > 0,
                    modifier = Mod.s(44)
                        .testTag("find_in_page_prev")
                ) {
                    Icon(
                        icon = Icons.Default.KeyboardArrowUp,
                        color = if (matchTotal > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        size = 24
                    )
                }

                // Next match navigation button
                IconButton(
                    onClick = { onFindNext(yes) },
                    enabled = matchTotal > 0,
                    modifier = Mod.s(44)
                        .testTag("find_in_page_next")
                ) {
                    Icon(
                        icon = Icons.Default.KeyboardArrowDown,
                        color = if (matchTotal > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        size = 24
                    )
                }

                // Close button
                IconButton(
                    onClick = {
                        focusManager.clearFocus()
                        onClose()
                    },
                    modifier = Mod.s(44)
                        .testTag("find_in_page_close")
                ) {
                    Icon(
                        icon = Icons.Default.Close,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 20
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 0.5.dp
            )
        }
    }
}
