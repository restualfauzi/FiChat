package com.visentastudio.fichat.ui.guide

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.data.repository.OfflineArticleProvider
import com.visentastudio.fichat.domain.model.Article
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.tools.ToolsScreen
import com.visentastudio.fichat.ui.tools.ToolsViewModel

@Composable
fun GuideScreen(
    toolsViewModel: ToolsViewModel,
    onNavigateToArticleDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabTitles = listOf(ts.offlineArticlesTab, ts.outdoorToolsTab)

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryKey by remember { mutableStateOf("All") }

    val categories = listOf(
        "All" to ts.catAll,
        "First Aid & SOS" to ts.catFirstAid,
        "Navigation" to ts.catNavigation,
        "Mesh Tech" to ts.catMeshTech,
        "Survival" to ts.catSurvival
    )

    val filteredArticles = remember(searchQuery, selectedCategoryKey) {
        OfflineArticleProvider.articles.filter { article ->
            val matchesCategory = selectedCategoryKey == "All" || article.category.equals(selectedCategoryKey, ignoreCase = true)
            val matchesQuery = searchQuery.isEmpty() ||
                    article.title.contains(searchQuery, ignoreCase = true) ||
                    article.summary.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FiBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
        // Title Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = ts.guidesAndToolsTitle,
                style = FiTypography.headlineLarge,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = FiPrimary
            )
        }

        // iOS Style Segmented Control / Tab Row
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = FiSurface,
            contentColor = IosSystemBlue,
            indicator = { tabPositions ->
                if (selectedTabIndex < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                        color = IosSystemBlue,
                        height = 3.dp
                    )
                }
            },
            divider = {}
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { selectedTabIndex = index },
                    text = {
                        Text(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedTabIndex == index) IosSystemBlue else FiSecondaryText
                        )
                    }
                )
            }
        }

        when (selectedTabIndex) {
            0 -> {
                // Tab 1: Offline Articles
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    // Search Box
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        placeholder = { Text(ts.searchGuidesHint, fontSize = 13.sp, color = FiSecondaryText) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = ts.searchPlaceholder,
                                tint = FiSecondaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = FiSurface,
                            unfocusedContainerColor = FiSurface,
                            focusedBorderColor = IosSystemBlue,
                            unfocusedBorderColor = FiBorder
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Category Chips Row
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories) { (categoryKey, categoryLabel) ->
                            val isSelected = selectedCategoryKey == categoryKey
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCategoryKey = categoryKey },
                                label = {
                                    Text(
                                        text = categoryLabel,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                shape = RoundedCornerShape(20.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IosSystemBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = FiSurface,
                                    labelColor = FiPrimary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Article Cards List
                    if (filteredArticles.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ts.noMatchingArticles,
                                style = FiTypography.bodyMedium,
                                color = FiSecondaryText
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredArticles) { article ->
                                ArticleCardItem(
                                    article = article,
                                    onClick = { onNavigateToArticleDetail(article.id) }
                                )
                            }
                            item {
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }
            1 -> {
                // Tab 2: Outdoor Tools (SOS, Radar, Ping Tester)
                ToolsScreen(viewModel = toolsViewModel, showTitle = false)
            }
        }
    }
    }
}

@Composable
fun ArticleCardItem(
    article: Article,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tsCard = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    val categoryLabel = when (article.category) {
        "First Aid" -> tsCard.catFirstAid
        "Navigation" -> tsCard.catNavigation
        "Mesh Tech" -> tsCard.catMeshTech
        "Survival" -> tsCard.catSurvival
        else -> article.category
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        color = FiSurface
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category Chip Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (article.isEmergency) Color(0xFFFF3B30).copy(alpha = 0.12f)
                            else IosSystemBlue.copy(alpha = 0.12f)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = categoryLabel.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (article.isEmergency) Color(0xFFFF3B30) else IosSystemBlue
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = tsCard.readTimeMinShort(article.readTimeMinutes),
                        tint = FiSecondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = tsCard.readTimeMinShort(article.readTimeMinutes),
                        fontSize = 11.sp,
                        color = FiSecondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = article.title,
                style = FiTypography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = FiPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = article.summary,
                style = FiTypography.bodySmall,
                color = FiSecondaryText,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tsCard.openGuide,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = IosSystemBlue
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = tsCard.openGuide,
                    tint = IosSystemBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
