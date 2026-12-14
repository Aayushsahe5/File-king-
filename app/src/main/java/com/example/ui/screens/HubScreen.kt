package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GameCatalog
import com.example.data.model.GameCategory
import com.example.data.model.GameScore
import com.example.data.model.MiniGameSpec
import com.example.ui.theme.BorderCrimson
import com.example.ui.theme.BrightAmber
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmberCharcoal
import com.example.ui.theme.ForgedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TournamentGold
import com.example.ui.viewmodel.UiState

@Composable
fun HubScreen(
    searchQuery: String,
    selectedCategory: GameCategory,
    scoresState: UiState<List<GameScore>>,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (GameCategory) -> Unit,
    onLaunchGame: (MiniGameSpec) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scoresByGameId = remember(scoresState) {
        when (scoresState) {
            is UiState.Success -> scoresState.data.associateBy { it.gameId }
            else -> emptyMap()
        }
    }

    val filteredGames by remember(searchQuery, selectedCategory) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            GameCatalog.miniGames.filter { game ->
                (selectedCategory == GameCategory.ALL || game.category == selectedCategory) &&
                    (q.isEmpty() || game.title.lowercase().contains(q) || game.subtitle.lowercase().contains(q))
            }
        }
    }

    val heroGame = GameCatalog.miniGames.first()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 2
            else -> 1
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
        ) {
            // Featured Hero Banner
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = EmberCharcoal),
                    border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(CrimsonPrimary, TournamentGold))),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 960.dp)
                        .clickable { onLaunchGame(heroGame) },
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(216.dp)) {
                        Image(
                            painter = painterResource(id = heroGame.coverRes),
                            contentDescription = heroGame.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            ObsidianBg.copy(alpha = 0.92f),
                                            ObsidianBg.copy(alpha = 0.65f),
                                            Color.Transparent,
                                        )
                                    )
                                )
                        )
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                        ) {
                            Surface(
                                color = CrimsonPrimary,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = "FEATURED 4K ARENA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }

                            Column {
                                Text(
                                    text = heroGame.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                )
                                Text(
                                    text = heroGame.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BrightAmber,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { onLaunchGame(heroGame) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TournamentGold,
                                        contentColor = ObsidianBg,
                                    ),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .height(44.dp)
                                        .testTag("hero_play_button"),
                                ) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "PLAY NOW",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search + Category Filter Bar
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 960.dp),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.search_games_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = TournamentGold,
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TournamentGold,
                            unfocusedBorderColor = BorderCrimson,
                            focusedContainerColor = EmberCharcoal,
                            unfocusedContainerColor = EmberCharcoal,
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("game_search_input"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        GameCategory.entries.forEach { category ->
                            val selected = category == selectedCategory
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectCategory(category) },
                                label = {
                                    Text(
                                        text = category.label,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonPrimary,
                                    selectedLabelColor = Color.White,
                                    containerColor = ForgedSlate,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = BorderCrimson,
                                    selectedBorderColor = TournamentGold,
                                ),
                                modifier = Modifier.testTag("cat_${category.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // Section Title
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 960.dp),
                ) {
                    Text(
                        text = "INSTANT HD MINI-GAMES",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${filteredGames.size} Playable",
                        style = MaterialTheme.typography.labelLarge,
                        color = TournamentGold,
                    )
                }
            }

            // Games Grid / Empty State
            if (filteredGames.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = EmberCharcoal),
                        border = BorderStroke(1.dp, BorderCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 960.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = TournamentGold,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No games match \"$searchQuery\"",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = {
                                    onSearchChange("")
                                    onSelectCategory(GameCategory.ALL)
                                }
                            ) {
                                Text("Show All Games", color = TournamentGold)
                            }
                        }
                    }
                }
            } else {
                val rows = filteredGames.chunked(columns)
                items(rows.size) { rowIndex ->
                    val rowGames = rows[rowIndex]
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 960.dp),
                    ) {
                        rowGames.forEach { game ->
                            GameCatalogCard(
                                game = game,
                                personalBest = scoresByGameId[game.id]?.bestScore ?: 0L,
                                onPlay = { onLaunchGame(game) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - rowGames.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameCatalogCard(
    game: MiniGameSpec,
    personalBest: Long,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = EmberCharcoal),
        border = BorderStroke(1.dp, BorderCrimson),
        shape = MaterialTheme.shapes.large,
        modifier = modifier.clickable(onClick = onPlay),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            ) {
                Image(
                    painter = painterResource(id = game.coverRes),
                    contentDescription = game.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.72f))
                            )
                        )
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                        .align(Alignment.TopCenter),
                ) {
                    Surface(
                        color = SuccessEmerald,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "FREE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianBg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = game.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = BrightAmber,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = TournamentGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = game.rating,
                            style = MaterialTheme.typography.labelLarge,
                            color = BrightAmber,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = game.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = TournamentGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (personalBest > 0L) "Best: $personalBest" else "${game.category.label} • Ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (personalBest > 0L) BrightAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Button(
                        onClick = onPlay,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("play_game_${game.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Play", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
