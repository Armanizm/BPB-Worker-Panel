package com.arman.weather

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DayGradient = Brush.verticalGradient(
    listOf(Color(0xFF1B4B8F), Color(0xFF2F6DB5), Color(0xFF8FB3DE))
)

private val NightGradient = Brush.verticalGradient(
    listOf(Color(0xFF060B16), Color(0xFF122140), Color(0xFF27406B))
)

private val Glass = Color(0x1FFFFFFF)
private val GlassSoft = Color(0x14FFFFFF)

@Composable
fun ArmanWeatherApp(viewModel: WeatherViewModel) {
    val state by viewModel.state.collectAsState()
    val isNight = isNightTime(state.weather?.current?.time)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isNight) NightGradient else DayGradient)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SearchBar(state = state, viewModel = viewModel)

                if (state.results.isNotEmpty()) {
                    SearchResults(results = state.results, onPick = { viewModel.pickCity(it) })
                }

                CityHeader(state = state)

                val weather = state.weather
                if (weather == null) {
                    if (state.loading) {
                        LoadingBlock()
                    } else {
                        ErrorCard(
                            message = state.error ?: "دریافت اطلاعات هوا ممکن نشد.",
                            onRetry = { viewModel.retry() }
                        )
                    }
                } else {
                    val data = weather
                    CurrentCard(weather = data)
                    HourlyCard(hourly = data.hourly)
                    DailyCard(
                        daily = data.daily,
                        weekMin = data.weekMin,
                        weekMax = data.weekMax
                    )
                    if (state.error != null) {
                        Text(
                            text = state.error ?: "",
                            color = Color(0xFFFFD9D9),
                            fontSize = 12.sp
                        )
                    }
                    Footer(weather = data)
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SearchBar(state: WeatherUiState, viewModel: WeatherViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = { viewModel.onQueryChange(it) },
            modifier = Modifier.weight(1f),
            placeholder = {
                Text(
                    text = "جستجوی شهر…",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 14.sp
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = Glass,
                unfocusedContainerColor = Glass,
                cursorColor = Color.White,
                focusedBorderColor = Color.White.copy(alpha = 0.38f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.18f)
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { }),
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    Text(
                        text = "✕",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 16.sp,
                        modifier = Modifier
                            .clickable { viewModel.clearSearch() }
                            .padding(8.dp)
                    )
                }
            }
        )

        Spacer(modifier = Modifier.width(8.dp))

        IconButton(onClick = { viewModel.refresh() }) {
            Text(text = "↻", color = Color.White, fontSize = 22.sp)
        }
    }
}

@Composable
private fun SearchResults(results: List<City>, onPick: (City) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xF21B2C46))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            results.forEachIndexed { index, city ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(city) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = city.name,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    val subtitle = city.subtitle
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    }
                }
                if (index != results.lastIndex) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                }
            }
        }
    }
}

@Composable
private fun CityHeader(state: WeatherUiState) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "📍", fontSize = 16.sp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = state.city.name,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (state.refreshing || state.searching) {
                Spacer(modifier = Modifier.width(10.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
            }
        }
        val subtitle = state.city.subtitle
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun CurrentCard(weather: WeatherData) {
    val info = weatherInfo(weather.current.weatherCode)
    val today = weather.daily.firstOrNull()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Glass)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = info.emoji, fontSize = 52.sp)
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "${Fmt.temp(weather.current.temperature)}°",
                        color = Color.White,
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Light
                    )
                    Text(
                        text = info.label,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 15.sp
                    )
                    if (today != null) {
                        Text(
                            text = "بیشینه ${Fmt.temp(today.maxTemp)}°  •  کمینه ${Fmt.temp(today.minTemp)}°",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 16.dp),
                color = Color.White.copy(alpha = 0.12f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                DetailItem(
                    label = "احساس واقعی",
                    value = "${Fmt.temp(weather.current.feelsLike)}°"
                )
                DetailItem(
                    label = "رطوبت",
                    value = "${Fmt.fa(weather.current.humidity.toString())}٪"
                )
                DetailItem(
                    label = "باد",
                    value = "${Fmt.whole(weather.current.windSpeed)} km/h"
                )
            }
        }
    }
}

@Composable
private fun DetailItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = GlassSoft)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun HourlyCard(hourly: List<HourlyItem>) {
    SectionCard(title = "۲۴ ساعت آینده") {
        if (hourly.isEmpty()) {
            Text(
                text = "اطلاعات ساعتی در دسترس نیست.",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(hourly) { item ->
                    Column(
                        modifier = Modifier.width(56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = Fmt.fa(item.label),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = weatherInfo(item.weatherCode).emoji, fontSize = 20.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${Fmt.temp(item.temperature)}°",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyCard(daily: List<DailyItem>, weekMin: Double, weekMax: Double) {
    SectionCard(title = "۷ روز آینده") {
        if (daily.isEmpty()) {
            Text(
                text = "اطلاعات روزانه در دسترس نیست.",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp
            )
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                daily.forEach { day ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.width(78.dp)) {
                            Text(
                                text = day.dayLabel,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                            Text(
                                text = Fmt.fa(day.dateLabel),
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = weatherInfo(day.weatherCode).emoji,
                            fontSize = 18.sp,
                            modifier = Modifier.width(30.dp),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${Fmt.temp(day.minTemp)}°",
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 12.sp,
                            modifier = Modifier.width(36.dp),
                            textAlign = TextAlign.Center
                        )
                        TempBar(
                            min = day.minTemp,
                            max = day.maxTemp,
                            weekMin = weekMin,
                            weekMax = weekMax,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${Fmt.temp(day.maxTemp)}°",
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.width(36.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TempBar(
    min: Double,
    max: Double,
    weekMin: Double,
    weekMax: Double,
    modifier: Modifier = Modifier
) {
    val span = if (weekMax - weekMin <= 0.0) 1.0 else weekMax - weekMin
    val start = (((min - weekMin) / span).toFloat()).coerceIn(0f, 1f)
    val end = (((max - weekMin) / span).toFloat()).coerceIn(0f, 1f)
    val length = (end - start).coerceAtLeast(0.12f).coerceAtMost(1f)
    val tail = (1f - start - length).coerceAtLeast(0.001f)

    Row(
        modifier = modifier
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Color.White.copy(alpha = 0.16f))
    ) {
        Spacer(modifier = Modifier.weight(start.coerceAtLeast(0.001f)))
        Spacer(
            modifier = Modifier
                .weight(length)
                .fillMaxHeight()
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFFFD27D), Color(0xFFFF8A65))
                    )
                )
        )
        Spacer(modifier = Modifier.weight(tail))
    }
}

@Composable
private fun LoadingBlock() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "در حال دریافت اطلاعات هوا…",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 13.sp
        )
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Glass)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "⚠️", fontSize = 30.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                color = Color.White,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF9CC4FF),
                    contentColor = Color(0xFF0B2038)
                )
            ) {
                Text(text = "تلاش دوباره", fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun Footer(weather: WeatherData) {
    val updated = if (weather.current.time.length >= 16) {
        Fmt.fa(weather.current.time.substring(11, 16))
    } else {
        ""
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (updated.isNotEmpty()) {
            Text(
                text = "آخرین به‌روزرسانی: $updated",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 11.sp
            )
        }
        Text(
            text = "داده‌ها: Open-Meteo",
            color = Color.White.copy(alpha = 0.35f),
            fontSize = 10.sp
        )
    }
}

private fun isNightTime(isoTime: String?): Boolean {
    if (isoTime == null || isoTime.length < 13) return false
    val hour = isoTime.substring(11, 13).toIntOrNull() ?: return false
    return hour < 6 || hour >= 19
}
