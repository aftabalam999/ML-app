package org.navgurukul.mllab

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector

/** The pictures a lesson file can name. Add a line here to use a new one. */
val PICTURES: Map<String, ImageVector> = Icons.Rounded.run {
    mapOf(
        // things in the lessons
        "home" to Home, "city" to LocationCity, "rupee" to CurrencyRupee, "ruler" to Straighten, "bed" to Bed, "calendar" to CalendarMonth,
        "student" to School, "book" to MenuBook, "clock" to Schedule, "sleep" to Bedtime, "exam" to Quiz, "result" to WorkspacePremium,
        "mail" to Email, "spam" to Report, "link" to Link, "gift" to Redeem, "car" to DirectionsCar, "speed" to Speed, "road" to Route,
        "sick" to Sick, "well" to SentimentSatisfied, "doctor" to MedicalServices, "fruit" to Spa, "scale" to MonitorWeight,
        "tree" to Park, "forest" to Forest, "mountain" to Terrain, "walk" to DirectionsWalk, "people" to Groups, "person" to Person,
        "shop" to Storefront, "bag" to ShoppingBag, "food" to Restaurant, "tea" to EmojiFoodBeverage, "phone" to PhoneAndroid,
        // ideas
        "brain" to Psychology, "robot" to SmartToy, "bulb" to Lightbulb, "question" to HelpOutline, "search" to Search, "eye" to Visibility, "hidden" to VisibilityOff,
        "yes" to CheckCircle, "no" to Cancel, "warning" to WarningAmber, "vote" to HowToVote, "trophy" to EmojiEvents, "target" to GpsFixed,
        "repeat" to Autorenew, "stairs" to Stairs, "balance" to Balance, "settings" to Tune, "clean" to CleaningServices, "bolt" to Bolt, "tortoise" to HourglassBottom,
        "lock" to Lock, "key" to Key, "box" to Inventory2, "label" to Sell, "list" to FormatListNumbered, "table" to TableChart, "chart" to ShowChart, "bars" to BarChart,
        "scatter" to ScatterPlot, "function" to Functions, "calculator" to Calculate, "code" to Code, "screen" to Monitor, "print" to Print, "note" to StickyNote2,
        "fork" to AltRoute, "door" to MeetingRoom, "gate" to Fence, "up" to TrendingUp, "down" to TrendingDown, "flat" to TrendingFlat, "wave" to Waves, "layers" to Layers,
        "scissors" to ContentCut, "puzzle" to Extension, "dice" to Casino, "number" to Pin, "text" to Abc, "machine" to PrecisionManufacturing, "blender" to Blender,
        "parrot" to RecordVoiceOver, "teacher" to CoPresent, "hammer" to Construction, "empty" to CheckBoxOutlineBlank, "zoom" to ZoomIn, "group" to Category, "shuffle" to Shuffle,
    )
}
