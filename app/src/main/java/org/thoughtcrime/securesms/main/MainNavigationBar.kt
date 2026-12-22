/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.BlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import org.signal.core.ui.compose.DayNightPreviews
import org.signal.core.ui.compose.Previews
import org.signal.core.ui.compose.theme.SignalTheme
import org.thoughtcrime.securesms.R

private val LOTTIE_SIZE = 28.dp

/**
 * Chats list bottom navigation bar.
 *
 * Hue: floats over the list, and only the selected tab shows its label.
 */
@Composable
fun MainNavigationBar(
  state: MainNavigationBarState,
  onDestinationSelected: (MainListRoute) -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = CircleShape,
    color = SignalTheme.colors.colorSurface5,
    contentColor = MaterialTheme.colorScheme.onSurface,
    shadowElevation = 8.dp,
    modifier = modifier
      .padding(horizontal = 20.dp, vertical = 12.dp)
      .widthIn(max = 420.dp)
      .fillMaxWidth()
      .height(if (state.compact) 52.dp else 64.dp)
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .padding(6.dp)
        .selectableGroup()
    ) {
      state.destinations.forEach { destination ->
        val selected = state.currentListLocation.tab == destination
        val weight by animateFloatAsState(targetValue = if (selected) 1.5f else 1f, label = "HueTabWeight")

        HueNavigationTab(
          destination = destination,
          selected = selected,
          count = when (destination) {
            MainListRoute.Archive -> error("Not supported")
            MainListRoute.Chats -> state.chatsCount
            MainListRoute.Calls -> state.callsCount
            MainListRoute.Stories -> state.storiesCount
          },
          onClick = { onDestinationSelected(destination) },
          modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
        )
      }
    }
  }
}

@Composable
private fun HueNavigationTab(
  destination: MainListRoute,
  selected: Boolean,
  count: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val label = stringResource(destination.label)
  val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

  Row(
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier
      .clip(CircleShape)
      .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
      .selectable(
        selected = selected,
        role = Role.Tab,
        onClick = onClick
      )
      .semantics {
        contentDescription = label
      }
  ) {
    Box {
      NavigationDestinationIcon(
        destination = destination,
        selected = selected,
        tint = contentColor
      )

      if (count > 0) {
        Text(
          text = formatCount(count),
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
          textAlign = TextAlign.Center,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 8.dp, y = (-4).dp)
            .background(color = colorResource(R.color.ConversationListTabs__unread), shape = CircleShape)
            .defaultMinSize(minWidth = 16.dp)
            .padding(horizontal = 4.dp)
        )
      }
    }

    if (selected) {
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = contentColor,
        maxLines = 1,
        modifier = Modifier
          .padding(start = if (count > 0) 14.dp else 8.dp)
          .clearAndSetSemantics { }
      )
    }
  }
}

/**
 * Navigation Rail for medium and large form factor devices.
 */
@Composable
fun MainNavigationRail(
  state: MainNavigationBarState,
  mainFloatingActionButtonsCallback: MainFloatingActionButtonsCallback,
  onDestinationSelected: (MainListRoute) -> Unit
) {
  NavigationRail(
    containerColor = SignalTheme.colors.colorSurface1
  ) {
    Spacer(modifier = Modifier.height(40.dp).weight(1f, fill = false))

    MainFloatingActionButtons(
      destination = state.currentListLocation,
      callback = mainFloatingActionButtonsCallback,
      modifier = Modifier.padding(vertical = 8.dp)
    )

    Spacer(modifier = Modifier.height(40.dp).weight(1f, fill = false))

    val selectedDestination = if (state.currentListLocation == MainListRoute.Archive) {
      MainListRoute.Chats
    } else {
      state.currentListLocation
    }

    state.destinations.forEachIndexed { idx, destination ->
      val selected = selectedDestination == destination

      Box {
        NavigationRailItem(
          modifier = Modifier.padding(bottom = if (state.destinations.lastIndex == idx) 0.dp else 16.dp),
          icon = {
            NavigationDestinationIcon(
              destination = destination,
              selected = selected
            )
          },
          label = {
            NavigationDestinationLabel(destination)
          },
          selected = selected,
          onClick = {
            onDestinationSelected(destination)
          }
        )

        NavigationRailCountIndicator(
          state = state,
          destination = destination
        )
      }
    }
  }
}

@Composable
private fun BoxScope.NavigationRailCountIndicator(
  state: MainNavigationBarState,
  destination: MainListRoute
) {
  val count = remember(state, destination) {
    when (destination) {
      MainListRoute.Archive -> error("Not supported")
      MainListRoute.Chats -> state.chatsCount
      MainListRoute.Calls -> state.callsCount
      MainListRoute.Stories -> state.storiesCount
    }
  }

  if (count > 0) {
    Box(
      modifier = Modifier
        .padding(start = 42.dp)
        .height(16.dp)
        .defaultMinSize(minWidth = 16.dp)
        .background(color = colorResource(R.color.ConversationListTabs__unread), shape = RoundedCornerShape(percent = 50))
        .align(Alignment.TopStart)
    ) {
      Text(
        text = formatCount(count),
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        modifier = Modifier
          .align(Alignment.Center)
          .padding(horizontal = 4.dp)
      )
    }
  }
}

@Composable
private fun NavigationDestinationIcon(
  destination: MainListRoute,
  selected: Boolean,
  tint: Color = MaterialTheme.colorScheme.onSurface
) {
  val dynamicProperties = rememberLottieDynamicProperties(
    rememberLottieDynamicProperty(
      property = LottieProperty.COLOR_FILTER,
      value = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
        tint.toArgb(),
        BlendModeCompat.SRC_ATOP
      ),
      keyPath = arrayOf("**")
    )
  )

  val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(destination.icon))
  val progress by animateFloatAsState(targetValue = if (selected) 1f else 0f, animationSpec = tween(durationMillis = composition?.duration?.toInt() ?: 0))

  LottieAnimation(
    composition = composition,
    progress = { if (selected) progress else 0f },
    dynamicProperties = dynamicProperties,
    modifier = Modifier.size(LOTTIE_SIZE)
  )
}

@Composable
private fun NavigationDestinationLabel(destination: MainListRoute) {
  Text(stringResource(destination.label))
}

@Composable
private fun formatCount(count: Int): String {
  if (count > 99) {
    return stringResource(R.string.ConversationListTabs__99p)
  }
  return count.toString()
}

@DayNightPreviews
@Preview(device = "spec:parent=pixel_7,orientation=landscape")
@Composable
private fun MainNavigationRailPreview() {
  Previews.Preview {
    var selected by remember { mutableStateOf(MainListRoute.Chats) }

    MainNavigationRail(
      state = MainNavigationBarState(
        chatsCount = 500,
        callsCount = 10,
        storiesCount = 5,
        currentListLocation = selected
      ),
      mainFloatingActionButtonsCallback = MainFloatingActionButtonsCallback.Empty,
      onDestinationSelected = { selected = it }
    )
  }
}

@DayNightPreviews
@Composable
private fun MainNavigationBarPreview() {
  Previews.Preview {
    var selected by remember { mutableStateOf(MainListRoute.Chats) }

    MainNavigationBar(
      state = MainNavigationBarState(
        chatsCount = 500,
        callsCount = 10,
        storiesCount = 5,
        currentListLocation = selected,
        compact = false
      ),
      onDestinationSelected = { selected = it }
    )
  }
}
