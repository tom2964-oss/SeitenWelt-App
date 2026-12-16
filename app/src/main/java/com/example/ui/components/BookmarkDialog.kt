package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Bookmark
import com.example.data.model.BookmarkCategory
import com.example.data.repository.BookmarkRepository

@Composable
fun BookmarkEditorDialog(
    existingBookmark: Bookmark? = null,
    initialTitle: String = "",
    initialUrl: String = "",
    initialCategory: BookmarkCategory = BookmarkCategory.ALLGEMEIN,
    onDismiss: () -> Unit,
    onConfirm: (title: String, url: String, category: BookmarkCategory, note: String, favorite: Boolean) -> Unit
) {
    var title by remember(existingBookmark, initialTitle) {
        mutableStateOf(existingBookmark?.title ?: initialTitle)
    }
    var url by remember(existingBookmark, initialUrl) {
        mutableStateOf(existingBookmark?.url ?: initialUrl)
    }
    var category by remember(existingBookmark, initialCategory) {
        mutableStateOf(
            if (existingBookmark != null) BookmarkCategory.fromRaw(existingBookmark.category)
            else initialCategory
        )
    }
    var note by remember(existingBookmark) {
        mutableStateOf(existingBookmark?.note ?: "")
    }
    var favorite by remember(existingBookmark) {
        mutableStateOf(existingBookmark?.favorite ?: false)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val titleEmptyMsg = stringResource(R.string.validation_title_empty)
    val urlInvalidMsg = stringResource(R.string.validation_url_invalid)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.BookmarkAdd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (existingBookmark != null) {
                    stringResource(R.string.dialog_edit_bookmark)
                } else {
                    stringResource(R.string.dialog_add_bookmark)
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(120)
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.dialog_title_label)) },
                    placeholder = { Text(stringResource(R.string.dialog_title_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bookmark_title_input")
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it.take(500)
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.dialog_url_label)) },
                    placeholder = { Text(stringResource(R.string.dialog_url_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bookmark_url_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.dialog_category_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BookmarkCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(stringResource(R.string.dialog_note_label)) },
                    placeholder = { Text(stringResource(R.string.dialog_note_hint)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bookmark_note_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = stringResource(R.string.dialog_favorite_label),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    Switch(
                        checked = favorite,
                        onCheckedChange = { favorite = it }
                    )
                }

                if (validationError != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    val normalizedUrl = BookmarkRepository.sanitizeHttpUrl(url)
                    when {
                        trimmedTitle.isEmpty() || trimmedTitle.length > 120 -> {
                            validationError = titleEmptyMsg
                        }
                        normalizedUrl.length < 10 || !normalizedUrl.contains(".") -> {
                            validationError = urlInvalidMsg
                        }
                        else -> {
                            onConfirm(trimmedTitle, normalizedUrl, category, note.trim(), favorite)
                        }
                    }
                },
                modifier = Modifier.testTag("bookmark_save_button")
            ) {
                Text(stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}
