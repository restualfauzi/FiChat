package com.visentastudio.fichat.ui.guide

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.data.repository.OfflineArticleProvider
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue

@Composable
fun ArticleDetailScreen(
    articleId: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val article = OfflineArticleProvider.getArticleById(articleId)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FiBackground)
    ) {
        val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
        val appStrings = com.visentastudio.fichat.ui.localization.LocalAppStrings.current
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FiSurface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = appStrings.back,
                    tint = IosSystemBlue
                )
            }
            Text(
                text = ts.offlineGuideTitle,
                style = FiTypography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = FiPrimary,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

        if (article == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(text = ts.articleNotFound, color = FiSecondaryText)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header Badge Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (article.isEmergency) Color(0xFFFF3B30).copy(alpha = 0.12f)
                                else IosSystemBlue.copy(alpha = 0.12f)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = article.category.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (article.isEmergency) Color(0xFFFF3B30) else IosSystemBlue
                        )
                    }

                    // Offline Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF34C759).copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OfflinePin,
                            contentDescription = ts.availableOffline,
                            tint = Color(0xFF34C759),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = ts.availableOffline,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF34C759)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Title
                Text(
                    text = article.title,
                    style = FiTypography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = FiPrimary,
                    lineHeight = 28.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = ts.readTimeFull(article.readTimeMinutes),
                        tint = FiSecondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = ts.readTimeFull(article.readTimeMinutes),
                        fontSize = 12.sp,
                        color = FiSecondaryText
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Summary Callout Box
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(1.dp, RoundedCornerShape(14.dp)),
                    color = FiSurface,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = ts.summaryDesc,
                            tint = IosSystemBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = article.summary,
                            style = FiTypography.bodyMedium,
                            fontSize = 13.sp,
                            color = FiPrimary,
                            lineHeight = 18.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Article Sections
                article.sections.forEach { section ->
                    Text(
                        text = section.title,
                        style = FiTypography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = FiPrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = section.body,
                        style = FiTypography.bodyMedium,
                        fontSize = 14.sp,
                        color = FiPrimary,
                        lineHeight = 20.sp
                    )

                    if (section.bulletPoints.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            section.bulletPoints.forEach { point ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "• ",
                                        fontWeight = FontWeight.Bold,
                                        color = IosSystemBlue,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = point,
                                        style = FiTypography.bodyMedium,
                                        fontSize = 13.sp,
                                        color = FiPrimary,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }

                    section.warningNote?.let { warning ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFF9500).copy(alpha = 0.12f))
                                .border(1.dp, Color(0xFFFF9500).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = ts.warningDesc,
                                    tint = Color(0xFFFF9500),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = warning,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFD87000),
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }

                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}
