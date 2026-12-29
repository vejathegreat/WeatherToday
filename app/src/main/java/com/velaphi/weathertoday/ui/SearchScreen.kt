package com.velaphi.weathertoday.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.velaphi.weathertoday.R
import com.velaphi.weathertoday.domain.model.Condition
import com.velaphi.weathertoday.presentation.SearchState
import com.velaphi.weathertoday.presentation.WeatherIntent
import com.velaphi.weathertoday.ui.landscape.paperHills
import com.velaphi.weathertoday.ui.landscape.paperPalette

@Composable
fun SearchScreen(search: SearchState, onIntent: (WeatherIntent) -> Unit) {
    val night = remember { paperPalette(Condition.Clear, isNight = true, isGolden = false) }
    Surface(Modifier.fillMaxSize().paperHills(night, hasStars = false), color = Color.Transparent) {
        Column(Modifier.safeDrawingPadding().imePadding()) {
            SearchField(search.query, onIntent)
            if (search.isSearching) LinearProgressIndicator(Modifier.fillMaxWidth())
            LazyColumn {
                item {
                    PlaceItem(
                        icon = Icons.Rounded.MyLocation,
                        title = stringResource(R.string.current_location),
                        subtitle = null,
                        onClick = { onIntent(WeatherIntent.SelectCity(null)) }
                    )
                }
                items(search.results.orEmpty()) { city ->
                    PlaceItem(
                        icon = Icons.Rounded.LocationCity,
                        title = city.name,
                        subtitle = city.regionLabel(),
                        onClick = { onIntent(WeatherIntent.SelectCity(city)) }
                    )
                }
                item { SearchMessage(search, onIntent) }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onIntent: (WeatherIntent) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    // Holds the cursor; the text itself belongs to the state.
    var field by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }
    fun update(value: TextFieldValue) {
        val changed = value.text != field.text
        field = value
        if (changed) onIntent(WeatherIntent.ChangeQuery(value.text))
    }

    TextField(
        value = field,
        onValueChange = ::update,
        modifier = Modifier.fillMaxWidth().padding(16.dp).focusRequester(focusRequester),
        shape = RoundedCornerShape(28.dp),
        textStyle = MaterialTheme.typography.titleLarge,
        placeholder = { Text(stringResource(R.string.search_city)) },
        leadingIcon = {
            IconButton(onClick = { onIntent(WeatherIntent.CloseSearch) }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
            }
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { update(TextFieldValue()) }) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.clear))
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Search
        ),
        keyboardActions = KeyboardActions(onSearch = { onIntent(WeatherIntent.RetrySearch) }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}

@Composable
private fun PlaceItem(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title, style = MaterialTheme.typography.titleLarge) },
        supportingContent = subtitle?.let { { Text(it, style = MaterialTheme.typography.bodyLarge) } },
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun SearchMessage(search: SearchState, onIntent: (WeatherIntent) -> Unit) {
    val message = when {
        search.error != null -> stringResource(search.error.message())
        search.results?.isEmpty() == true && !search.isSearching ->
            stringResource(R.string.no_cities_found, search.query.trim())
        else -> return
    }
    Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (search.error != null) {
            TextButton(onClick = { onIntent(WeatherIntent.RetrySearch) }) {
                Text(stringResource(R.string.try_again))
            }
        }
    }
}
