package com.visentastudio.fichat.ui.localization

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue

@Composable
fun LanguagePickerDialog(
    selectedLanguageCode: String,
    onSelectLanguage: (String) -> Unit,
    onDismissRequest: () -> Unit
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }

    val filteredLanguages = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            LanguageManager.supportedLanguages
        } else {
            LanguageManager.supportedLanguages.filter { lang ->
                lang.nativeName.lowercase().contains(q) ||
                    lang.englishName.lowercase().contains(q) ||
                    lang.code.lowercase().contains(q)
            }
        }
    }

    val showSystemOption = remember(searchQuery, strings) {
        val q = searchQuery.trim().lowercase()
        q.isEmpty() ||
            strings.languageSystemDefault.lowercase().contains(q) ||
            "system".contains(q) ||
            "auto".contains(q)
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 420.dp)
                .shadow(24.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .border(0.5.dp, FiBorder, RoundedCornerShape(22.dp)),
            color = FiSurface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = IosSystemBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.selectLanguageTitle,
                            style = FiTypography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FiPrimary,
                            fontSize = 18.sp
                        )
                    }
                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.testTag("language_picker_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.close,
                            tint = FiSecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FiSurfaceVariant)
                        .border(0.5.dp, FiBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = strings.search,
                        tint = FiSecondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = strings.searchLanguageHint,
                                style = FiTypography.bodyMedium,
                                color = FiSecondaryText,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = FiTypography.bodyMedium.copy(color = FiPrimary, fontSize = 14.sp),
                            cursorBrush = SolidColor(IosSystemBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("language_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.close,
                                tint = FiSecondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                // Language List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                ) {
                    if (showSystemOption) {
                        item(key = LanguageManager.SYSTEM_CODE) {
                            val systemResolved = remember { LanguageManager.findLanguage(LanguageManager.SYSTEM_CODE) }
                            val isSelected = selectedLanguageCode == LanguageManager.SYSTEM_CODE
                            LanguageOptionRow(
                                languageCode = LanguageManager.SYSTEM_CODE,
                                title = strings.languageSystemDefault,
                                subtitle = systemResolved.nativeName,
                                isSelected = isSelected,
                                testTag = "language_option_system",
                                onClick = {
                                    onSelectLanguage(LanguageManager.SYSTEM_CODE)
                                    onDismissRequest()
                                }
                            )
                            HorizontalDivider(
                                color = FiBorder,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 68.dp)
                            )
                        }
                    }

                    if (filteredLanguages.isEmpty() && !showSystemOption) {
                        item(key = "empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.noLanguageFound,
                                    style = FiTypography.bodyMedium,
                                    color = FiSecondaryText
                                )
                            }
                        }
                    } else {
                        items(filteredLanguages, key = { it.code }) { language ->
                            val isSelected = selectedLanguageCode == language.code
                            LanguageOptionRow(
                                languageCode = language.code,
                                title = language.nativeName,
                                subtitle = language.englishName,
                                isSelected = isSelected,
                                testTag = "language_option_${language.code}",
                                onClick = {
                                    onSelectLanguage(language.code)
                                    onDismissRequest()
                                }
                            )
                            HorizontalDivider(
                                color = FiBorder,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 68.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageOptionRow(
    languageCode: String,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .background(if (isSelected) IosSystemBlue.copy(alpha = 0.08f) else FiSurface)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .then(
                    if (isSelected) {
                        Modifier
                            .background(IosSystemBlue.copy(alpha = 0.12f))
                            .border(width = 1.5.dp, color = IosSystemBlue, shape = CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            CountryFlagIcon(
                languageCode = languageCode,
                size = if (isSelected) 33.dp else 36.dp,
                borderColor = FiBorder,
                borderWidth = 0.75.dp,
                contentDescriptionText = title
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = FiTypography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) IosSystemBlue else FiPrimary,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = FiTypography.bodySmall,
                color = FiSecondaryText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = IosSystemBlue,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
