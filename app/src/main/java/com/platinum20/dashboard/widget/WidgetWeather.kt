package com.platinum20.dashboard.widget

import com.platinum20.dashboard.R
import com.platinum20.dashboard.weather.WeatherCodes

/**
 * Il meteo nei widget disegnato a tratto, come le icone dell'app (prima erano emoji colorate,
 * contro la regola "niente emoji"; revisione congrua, bug 4).
 */
object WidgetWeather {
    fun icon(code: Int, isDay: Boolean = true): Int = when (WeatherCodes.kind(code)) {
        WeatherCodes.Kind.CLEAR -> if (isDay) R.drawable.widget_wx_sun else R.drawable.widget_wx_moon
        WeatherCodes.Kind.PARTLY -> if (isDay) R.drawable.widget_wx_partly else R.drawable.widget_wx_cloud
        WeatherCodes.Kind.CLOUDY, WeatherCodes.Kind.FOG -> R.drawable.widget_wx_cloud
        WeatherCodes.Kind.DRIZZLE -> R.drawable.widget_wx_drizzle
        WeatherCodes.Kind.RAIN -> R.drawable.widget_wx_rain
        WeatherCodes.Kind.SNOW -> R.drawable.widget_wx_snow
        WeatherCodes.Kind.STORM -> R.drawable.widget_wx_storm
    }
}
