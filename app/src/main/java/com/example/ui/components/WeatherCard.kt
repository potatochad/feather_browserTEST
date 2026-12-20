package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.weather.*
import kotlin.math.roundToInt
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*

@Composable
fun WeatherCard(
    state: WeatherUiState,
    isFahrenheit: Bool,
    onRefresh: Do,
    modifier: Mod = Mod
) {
    
}

@Composable
private fun WeatherLoadingView() {
}

@Composable
private fun WeatherSuccessView(
    weather: WeatherData,
    isFahrenheit: Bool,
    isOffline: Bool,
    onRefresh: Do
) {
}

@Composable
private fun WeatherErrorView(
    message: String,
    onRetry: () -> Unit
) {
}

private fun getWeatherIconAndTint(icon: WeatherIcon): Pair<ImageVector, Color> {
    return when (icon) {
        WeatherIcon.CLEAR_DAY -> Pair(Icons.Default.WbSunny, WeatherSunnyGold)
        WeatherIcon.CLEAR_NIGHT -> Pair(Icons.Default.NightsStay, Color(0xFF818CF8))
        WeatherIcon.PARTLY_CLOUDY_DAY -> Pair(Icons.Default.WbCloudy, WeatherCloudBlue)
        WeatherIcon.PARTLY_CLOUDY_NIGHT -> Pair(Icons.Default.NightsStay, Color(0xFF94A3B8))
        WeatherIcon.CLOUDY -> Pair(Icons.Default.Cloud, Color(0xFF94A3B8))
        WeatherIcon.RAIN -> Pair(Icons.Default.WaterDrop, WeatherRainIndigo)
        WeatherIcon.THUNDERSTORM -> Pair(Icons.Default.FlashOn, Color(0xFFFBBF24))
        WeatherIcon.SNOW -> Pair(Icons.Default.AcUnit, Color(0xFF67E8F9))
        WeatherIcon.MIST_OR_FOG -> Pair(Icons.Default.Deblur, Color(0xFF94A3B8))
    }
}
