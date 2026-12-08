package com.chitchai.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.data.ChatGreetingFormatter
import com.chitchai.app.data.ChitChaiRepository
import com.chitchai.app.data.ProfileVisibilityResolver
import com.chitchai.app.data.StallBranch
import com.chitchai.app.data.UserProfile
import com.chitchai.app.ui.components.ChitChaiLogoMark
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitAmbientBackdrop
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitGlassIconButton
import com.chitchai.app.ui.theme.ChitGlassMenuAction
import com.chitchai.app.ui.theme.ChitLiquidExpandingActionPill
import com.chitchai.app.ui.theme.ChitOnAccent
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.LocalChitPalette
import com.chitchai.app.ui.theme.chitFrostedGlass
import com.chitchai.app.ui.theme.chitLiquidGlass
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.delay
import java.time.LocalTime

private enum class StallCategoryFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    ROOT("Root"),
    BRANCHES("Branches"),
}

@Composable
fun StallsScreen(
    contentPadding: PaddingValues,
    profile: UserProfile? = null,
    liquidState: LiquidState? = null,
    joinedStallIds: Set<String> = emptySet(),
    onToggleJoinStall: ((String) -> Unit)? = null,
    onOpenProfile: () -> Unit = {},
) {
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    var selectedStallId by rememberSaveable { mutableStateOf(ChitChaiRepository.heroBranches.first().id) }
    var selectedCategory by rememberSaveable { mutableStateOf(StallCategoryFilter.ALL) }
    var showSearchPage by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showMenuDropdown by remember { mutableStateOf(false) }

    AnimatedContent(
        targetState = showSearchPage,
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(220))) togetherWith
                    fadeOut(tween(180))
            } else {
                fadeIn(tween(220)) togetherWith
                    (slideOutHorizontally(tween(240)) { it / 4 } + fadeOut(tween(180)))
            }
        },
        label = "stallsSearchPageTransition",
    ) { isSearchingStalls ->
        if (isSearchingStalls) {
            StallSearchPage(
                contentPadding = contentPadding,
                stalls = ChitChaiRepository.heroBranches,
                selectedStallId = selectedStallId,
                searchQuery = searchQuery,
                onQueryChange = { searchQuery = it },
                onSelectStall = { stall ->
                    selectedStallId = stall.id
                    searchQuery = ""
                    showSearchPage = false
                    focusManager.clearFocus()
                },
                onBack = {
                    searchQuery = ""
                    showSearchPage = false
                    focusManager.clearFocus()
                },
            )
        } else {
            val stallsLiquidState = rememberLiquidState()
            var brandPillHeightPx by remember { mutableIntStateOf(0) }
            val brandPillHeightDp = with(density) { brandPillHeightPx.toDp() }
            val statusTopPadding = (contentPadding.calculateTopPadding() - 8.dp).coerceAtLeast(10.dp)
            val bottomDockClearance = contentPadding.calculateBottomPadding()
            val listTopPadding = if (brandPillHeightDp > 0.dp) {
                statusTopPadding + brandPillHeightDp + 16.dp
            } else {
                statusTopPadding + 68.dp
            }

            BackHandler(enabled = showMenuDropdown) {
                showMenuDropdown = false
            }

            val allStalls = ChitChaiRepository.heroBranches
            val filteredStalls = remember(allStalls, selectedCategory) {
                when (selectedCategory) {
                    StallCategoryFilter.ALL -> allStalls
                    StallCategoryFilter.ACTIVE -> allStalls.filter { it.activeNow >= 15 }
                    StallCategoryFilter.ROOT -> allStalls.filter { it.isRoot }
                    StallCategoryFilter.BRANCHES -> allStalls.filter { !it.isRoot }
                }
            }
            val floatingStalls = remember(filteredStalls, selectedStallId) {
                filteredStalls.filter { it.id == selectedStallId || it.isRoot }
            }
            val fixedStalls = remember(filteredStalls, floatingStalls) {
                val floatingIds = floatingStalls.map { it.id }.toSet()
                filteredStalls.filterNot { it.id in floatingIds }
            }

            val firstName = profile?.fullName?.trim()?.substringBefore(" ")
                ?.ifBlank { profile.username }
                .orEmpty()
            val greeting = ChatGreetingFormatter.timeGreeting(LocalTime.now().hour)
            val greetingLine = if (firstName.isNotBlank()) "$greeting $firstName" else greeting
            val totalActive = remember(allStalls) { allStalls.sumOf { it.activeNow } }
            val activeStall = allStalls.firstOrNull { it.id == selectedStallId } ?: allStalls.first()
            val quoteLine = "$totalActive chatting across ${allStalls.size} Stalls · ${activeStall.name} open"

            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .liquefiable(stallsLiquidState),
                ) {
                    ChitAmbientBackdrop()

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = listTopPadding,
                            bottom = bottomDockClearance,
                        ),
                    ) {
                        item(key = "stalls_greeting_quote") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .padding(top = 6.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = greetingLine,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 17.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = ChitTextSecondary,
                                )
                                Text(
                                    text = quoteLine,
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = 28.sp,
                                        lineHeight = 34.sp,
                                        letterSpacing = (-0.6).sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = ChitTextPrimary,
                                )
                                if (profile != null) {
                                    val alias = profile.anonAlias.trim().ifBlank {
                                        ProfileVisibilityResolver.generateDefaultAnonAlias(profile.id)
                                    }
                                    val stallIdentityChip = when {
                                        !profile.anonymousEnabled -> "Appearing as @${profile.username.ifBlank { "public" }} (Public)"
                                        profile.revealPublicToFriendsInStalls -> "Anon ($alias) · 1-on-1 friends see @${profile.username}"
                                        else -> "Stealth Anon ($alias) · Hidden from everyone"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .chitFrostedGlass(
                                                shape = CircleShape,
                                                highlighted = profile.anonymousEnabled,
                                                elevation = 2.dp,
                                            )
                                            .clip(CircleShape)
                                            .clickable(onClick = onOpenProfile)
                                            .padding(horizontal = 11.dp, vertical = 5.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (profile.anonymousEnabled) {
                                                    Icons.Rounded.VisibilityOff
                                                } else {
                                                    Icons.Rounded.Public
                                                },
                                                contentDescription = null,
                                                tint = ChitAccentText,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = stallIdentityChip,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.sp,
                                                ),
                                                color = ChitTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "stalls_category_pills") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 18.dp)
                                    .padding(bottom = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                StallCategoryFilter.entries.forEach { category ->
                                    val selected = selectedCategory == category
                                    Box(
                                        modifier = Modifier
                                            .chitFrostedGlass(
                                                shape = CircleShape,
                                                accentFill = selected,
                                                highlighted = !selected,
                                                elevation = if (selected) 8.dp else 4.dp,
                                            )
                                            .clip(CircleShape)
                                            .clickable { selectedCategory = category }
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                    ) {
                                        Text(
                                            text = category.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            ),
                                            color = if (selected) ChitTextPrimary else ChitTextSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        if (floatingStalls.isNotEmpty()) {
                            items(
                                items = floatingStalls,
                                key = { "floating_${it.id}" },
                            ) { stall ->
                                val isSelected = stall.id == selectedStallId
                                FloatingStallCard(
                                    stall = stall,
                                    selected = isSelected,
                                    isJoined = stall.id in joinedStallIds,
                                    onToggleJoin = onToggleJoinStall?.let { cb -> { cb(stall.id) } },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp)
                                        .padding(bottom = 10.dp),
                                    onClick = { selectedStallId = stall.id },
                                )
                            }
                            if (fixedStalls.isNotEmpty()) {
                                item(key = "stalls_spacer") {
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        }

                        if (fixedStalls.isNotEmpty()) {
                            itemsIndexed(
                                items = fixedStalls,
                                key = { _, it -> "fixed_${it.id}" },
                            ) { index, stall ->
                                FixedFullWidthStallRow(
                                    stall = stall,
                                    showTopBorder = index == 0,
                                    showBottomDivider = index < fixedStalls.lastIndex,
                                    modifier = Modifier.animateItem(),
                                    onClick = { selectedStallId = stall.id },
                                )
                            }
                        }
                    }
                }

                if (showMenuDropdown) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { showMenuDropdown = false },
                    )
                }

                // Floating Top Header: Left (Logo + Stalls) | Right (Expanding Liquid Glass Pill)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(
                            top = statusTopPadding,
                            start = 16.dp,
                            end = 16.dp,
                        ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .onSizeChanged { brandPillHeightPx = it.height }
                            .chitLiquidGlass(
                                liquidState = stallsLiquidState,
                                shape = CircleShape,
                                frost = 8.dp,
                                refraction = 0.34f,
                                curve = 0.22f,
                                edge = 0.036f,
                                dispersion = 0.042f,
                                elevation = 10.dp,
                            )
                            .padding(start = 10.dp, end = 16.dp, top = 7.dp, bottom = 7.dp),
                    ) {
                        ChitChaiLogoMark(size = 30.dp)
                        Text(
                            text = "Stalls",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ChitTextPrimary,
                        )
                    }

                    ChitLiquidExpandingActionPill(
                        liquidState = stallsLiquidState,
                        expanded = showMenuDropdown,
                        searchContentDescription = "Search stalls",
                        menuContentDescription = "Stalls options menu",
                        actions = listOf(
                            ChitGlassMenuAction(
                                label = "Search stalls & branches",
                                icon = Icons.Rounded.Search,
                                onClick = {
                                    showMenuDropdown = false
                                    showSearchPage = true
                                },
                            ),
                            ChitGlassMenuAction(
                                label = "View all stalls",
                                icon = Icons.Rounded.Storefront,
                                onClick = {
                                    showMenuDropdown = false
                                    selectedCategory = StallCategoryFilter.ALL
                                },
                            ),
                            ChitGlassMenuAction(
                                label = "Show branches only",
                                icon = Icons.Rounded.AccountTree,
                                onClick = {
                                    showMenuDropdown = false
                                    selectedCategory = StallCategoryFilter.BRANCHES
                                },
                            ),
                            ChitGlassMenuAction(
                                label = "Profile & passkey",
                                icon = Icons.Rounded.Person,
                                onClick = {
                                    showMenuDropdown = false
                                    onOpenProfile()
                                },
                            ),
                        ),
                        onSearchClick = {
                            showMenuDropdown = false
                            showSearchPage = true
                        },
                        onToggleMenu = { showMenuDropdown = !showMenuDropdown },
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                }
            }
        }
    }
}

@Composable
private fun StallSearchPage(
    contentPadding: PaddingValues,
    stalls: List<StallBranch>,
    selectedStallId: String,
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    onSelectStall: (StallBranch) -> Unit,
    onBack: () -> Unit,
) {
    val searchFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val searchLiquidState = rememberLiquidState()
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    val topBarHeightDp = with(density) { topBarHeightPx.toDp() }
    val listTopPadding = if (topBarHeightDp > 0.dp) topBarHeightDp + 10.dp else 100.dp
    val bottomClearance = contentPadding.calculateBottomPadding()

    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        delay(120L)
        runCatching { searchFocusRequester.requestFocus() }
    }

    val matching = remember(stalls, searchQuery) {
        val clean = searchQuery.trim().lowercase()
        if (clean.isEmpty()) stalls
        else stalls.filter {
            it.name.lowercase().contains(clean) ||
                it.branchPath.lowercase().contains(clean) ||
                it.topic.lowercase().contains(clean)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquefiable(searchLiquidState),
        ) {
            ChitAmbientBackdrop()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = listTopPadding,
                    bottom = bottomClearance,
                ),
            ) {
                item(key = "stalls_search_header") {
                    Text(
                        text = if (searchQuery.isBlank()) "ALL STALLS & BRANCHES" else "MATCHING STALLS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = ChitTextSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }

                items(
                    items = matching,
                    key = { "search_stall_${it.id}" },
                ) { stall ->
                    FloatingStallCard(
                        stall = stall,
                        selected = stall.id == selectedStallId,
                        modifier = Modifier.animateItem(),
                        onClick = { onSelectStall(stall) },
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { topBarHeightPx = it.height }
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ChitGlassIconButton(
                onClick = onBack,
                liquidState = searchLiquidState,
                size = 48.dp,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Stalls",
                    tint = ChitTextPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .chitLiquidGlass(
                        liquidState = searchLiquidState,
                        shape = CircleShape,
                        frost = 8.dp,
                        refraction = 0.34f,
                        curve = 0.22f,
                        edge = 0.036f,
                        dispersion = 0.044f,
                        elevation = 12.dp,
                    ),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { onQueryChange(it.take(40)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester),
                    placeholder = {
                        Text(
                            text = "Search stalls or sub-stalls…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = ChitTextSecondary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = ChitAccentText,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = ChitTextSecondary,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = ChitTextPrimary,
                        unfocusedTextColor = ChitTextPrimary,
                        cursorColor = ChitTextPrimary,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}

@Composable
private fun FloatingStallCard(
    stall: StallBranch,
    selected: Boolean,
    isJoined: Boolean = true,
    onToggleJoin: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .chitFrostedGlass(
                shape = RoundedCornerShape(24.dp),
                highlighted = selected,
                elevation = if (selected) 10.dp else 5.dp,
                borderWidth = if (selected) 1.3.dp else 1.dp,
            )
            .clickable(onClick = onClick)
            .padding(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stall.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChitTextPrimary,
                    )
                    Text(
                        text = stall.branchPath,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChitTextSecondary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (onToggleJoin != null) {
                        Box(
                            modifier = Modifier
                                .chitFrostedGlass(
                                    shape = CircleShape,
                                    accentFill = isJoined,
                                    elevation = if (isJoined) 3.dp else 1.dp,
                                )
                                .clip(CircleShape)
                                .clickable(onClick = onToggleJoin)
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = if (isJoined) "Joined" else "Join",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isJoined) ChitOnAccent else ChitAccentText,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .chitFrostedGlass(
                                shape = CircleShape,
                                accentFill = selected,
                                elevation = if (selected) 4.dp else 2.dp,
                            )
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = if (stall.isRoot) "Root" else "Branch",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) ChitOnAccent else ChitAccentText,
                        )
                    }
                }
            }

            Text(
                text = stall.topic,
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )

            Text(
                text = "${stall.activeNow} active · ${stall.membersCount} members",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = ChitAccentText,
            )

            if (selected) {
                stall.messages.lastOrNull()?.let { latest ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .chitFrostedGlass(
                                shape = RoundedCornerShape(16.dp),
                                elevation = 2.dp,
                            )
                            .padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "LATEST IN THE STALL",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChitAccentText,
                        )
                        Text(
                            text = latest.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChitTextPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FixedFullWidthStallRow(
    stall: StallBranch,
    showTopBorder: Boolean,
    showBottomDivider: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalChitPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.rowFillTop,
                        palette.rowFillBottom,
                    ),
                ),
            )
            .clickable(onClick = onClick),
    ) {
        if (showTopBorder) {
            HorizontalDivider(color = ChitBorderSubtle, thickness = 1.dp)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stall.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ChitTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (stall.isRoot) "Root" else "Branch",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ChitAccentText,
                )
            }
            Text(
                text = stall.topic,
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${stall.activeNow} active · ${stall.membersCount} members",
                style = MaterialTheme.typography.labelSmall,
                color = ChitTextSecondary,
            )
        }
        if (showBottomDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                color = ChitBorderSubtle,
                thickness = 0.8.dp,
            )
        } else {
            HorizontalDivider(color = ChitBorderSubtle, thickness = 1.dp)
        }
    }
}
