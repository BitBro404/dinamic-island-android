@file:Suppress("DEPRECATION") // Some have a version that mirrors, which here would turn an icon the user chose.

package com.d4viddf.hyperbridge.service.capsule

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CrueltyFree
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DownhillSkiing
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.ElectricScooter
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EmojiNature
import androidx.compose.material.icons.rounded.EmojiPeople
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Face3
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Help
import androidx.compose.material.icons.rounded.Hiking
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Liquor
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocalActivity
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OutdoorGrill
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Pool
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RamenDining
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentNeutral
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Skateboarding
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SportsBar
import androidx.compose.material.icons.rounded.SportsBaseball
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsMartialArts
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.SportsMotorsports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.SportsVolleyball
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.Subway
import androidx.compose.material.icons.rounded.Surfing
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TakeoutDining
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Voicemail
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WineBar
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.d4viddf.hyperbridge.R

/** The icons to choose from. [name] is what is saved, so it must not change. */
class CapsuleIcon(val name: String, val group: Group, private val spanish: String, private val english: String, private val load: () -> ImageVector) {
    val vector: ImageVector get() = load()

    fun label(language: String): String = if (language == "es") spanish else english

    /** In both languages: the phone may be in one and the user think in the other. */
    fun matches(text: String): Boolean = text.isBlank() || listOf(spanish, english, name).any { plain(it).contains(plain(text.trim())) }

    enum class Group(val labelRes: Int) {
        BASIC(R.string.icons_basic),
        TALK(R.string.icons_talk),
        MUSIC(R.string.icons_music),
        FACES(R.string.icons_faces),
        NATURE(R.string.icons_nature),
        TRAVEL(R.string.icons_travel),
        FOOD(R.string.icons_food),
        SPORT(R.string.icons_sport),
        TECH(R.string.icons_tech),
        HOME(R.string.icons_home),
        WORK(R.string.icons_work)
    }

    companion object {
        val byName: Map<String, CapsuleIcon> by lazy { all.associateBy { it.name } }
        const val FIRST = "Star"

        private fun plain(text: String) = java.text.Normalizer.normalize(text.lowercase(), java.text.Normalizer.Form.NFD).replace(MARKS, "")
        private val MARKS = Regex("\\p{Mn}+")

        val all: List<CapsuleIcon> by lazy { basic() + talk() + music() + faces() + nature() + travel() + food() + sport() + tech() + home() + work() }

        private fun basic() = listOf(
            CapsuleIcon("Star", Group.BASIC, "estrella", "star") { Icons.Rounded.Star },
            CapsuleIcon("Favorite", Group.BASIC, "corazón", "heart") { Icons.Rounded.Favorite },
            CapsuleIcon("Bolt", Group.BASIC, "rayo", "bolt") { Icons.Rounded.Bolt },
            CapsuleIcon("Notifications", Group.BASIC, "campana", "bell") { Icons.Rounded.Notifications },
            CapsuleIcon("NotificationsActive", Group.BASIC, "campana sonando", "ringing bell") { Icons.Rounded.NotificationsActive },
            CapsuleIcon("CheckCircle", Group.BASIC, "hecho", "done") { Icons.Rounded.CheckCircle },
            CapsuleIcon("Cancel", Group.BASIC, "cancelar", "cancel") { Icons.Rounded.Cancel },
            CapsuleIcon("Info", Group.BASIC, "información", "info") { Icons.Rounded.Info },
            CapsuleIcon("Warning", Group.BASIC, "aviso", "warning") { Icons.Rounded.Warning },
            CapsuleIcon("Error", Group.BASIC, "error", "error") { Icons.Rounded.Error },
            CapsuleIcon("Help", Group.BASIC, "ayuda", "help") { Icons.Rounded.Help },
            CapsuleIcon("Lock", Group.BASIC, "candado", "lock") { Icons.Rounded.Lock },
            CapsuleIcon("LockOpen", Group.BASIC, "candado abierto", "open lock") { Icons.Rounded.LockOpen },
            CapsuleIcon("Key", Group.BASIC, "llave", "key") { Icons.Rounded.Key },
            CapsuleIcon("Visibility", Group.BASIC, "ojo", "eye") { Icons.Rounded.Visibility },
            CapsuleIcon("VisibilityOff", Group.BASIC, "oculto", "hidden") { Icons.Rounded.VisibilityOff },
            CapsuleIcon("Search", Group.BASIC, "buscar", "search") { Icons.Rounded.Search },
            CapsuleIcon("Settings", Group.BASIC, "ajustes", "settings") { Icons.Rounded.Settings },
            CapsuleIcon("Tune", Group.BASIC, "controles", "controls") { Icons.Rounded.Tune },
            CapsuleIcon("Bookmark", Group.BASIC, "marcador", "bookmark") { Icons.Rounded.Bookmark },
            CapsuleIcon("Flag", Group.BASIC, "bandera", "flag") { Icons.Rounded.Flag },
            CapsuleIcon("PushPin", Group.BASIC, "chincheta", "pin") { Icons.Rounded.PushPin },
            CapsuleIcon("Label", Group.BASIC, "etiqueta", "label") { Icons.Rounded.Label },
            CapsuleIcon("Delete", Group.BASIC, "papelera", "bin") { Icons.Rounded.Delete },
            CapsuleIcon("Edit", Group.BASIC, "lápiz", "pencil") { Icons.Rounded.Edit },
            CapsuleIcon("Add", Group.BASIC, "más", "plus") { Icons.Rounded.Add },
            CapsuleIcon("Remove", Group.BASIC, "menos", "minus") { Icons.Rounded.Remove },
            CapsuleIcon("Close", Group.BASIC, "cerrar", "close") { Icons.Rounded.Close },
            CapsuleIcon("Check", Group.BASIC, "visto", "check") { Icons.Rounded.Check },
            CapsuleIcon("Refresh", Group.BASIC, "recargar", "refresh") { Icons.Rounded.Refresh },
            CapsuleIcon("Shield", Group.BASIC, "escudo", "shield") { Icons.Rounded.Shield },
            CapsuleIcon("Verified", Group.BASIC, "verificado", "verified") { Icons.Rounded.Verified },
            CapsuleIcon("AutoAwesome", Group.BASIC, "destellos", "sparkles") { Icons.Rounded.AutoAwesome },
            CapsuleIcon("Whatshot", Group.BASIC, "fuego", "fire") { Icons.Rounded.Whatshot },
            CapsuleIcon("Lightbulb", Group.BASIC, "bombilla", "light bulb") { Icons.Rounded.Lightbulb },
        )

        private fun talk() = listOf(
            CapsuleIcon("Chat", Group.TALK, "chat", "chat") { Icons.Rounded.Chat },
            CapsuleIcon("ChatBubble", Group.TALK, "globo", "bubble") { Icons.Rounded.ChatBubble },
            CapsuleIcon("Forum", Group.TALK, "conversación", "conversation") { Icons.Rounded.Forum },
            CapsuleIcon("Sms", Group.TALK, "mensaje", "message") { Icons.Rounded.Sms },
            CapsuleIcon("Email", Group.TALK, "correo", "mail") { Icons.Rounded.Email },
            CapsuleIcon("MarkEmailUnread", Group.TALK, "correo nuevo", "new mail") { Icons.Rounded.MarkEmailUnread },
            CapsuleIcon("Inbox", Group.TALK, "bandeja", "inbox") { Icons.Rounded.Inbox },
            CapsuleIcon("Send", Group.TALK, "enviar", "send") { Icons.Rounded.Send },
            CapsuleIcon("Call", Group.TALK, "llamada", "call") { Icons.Rounded.Call },
            CapsuleIcon("CallMissed", Group.TALK, "llamada perdida", "missed call") { Icons.Rounded.CallMissed },
            CapsuleIcon("Videocam", Group.TALK, "vídeo", "video") { Icons.Rounded.Videocam },
            CapsuleIcon("VideoCall", Group.TALK, "videollamada", "video call") { Icons.Rounded.VideoCall },
            CapsuleIcon("Voicemail", Group.TALK, "buzón de voz", "voicemail") { Icons.Rounded.Voicemail },
            CapsuleIcon("Mic", Group.TALK, "micrófono", "microphone") { Icons.Rounded.Mic },
            CapsuleIcon("MicOff", Group.TALK, "micrófono apagado", "muted") { Icons.Rounded.MicOff },
            CapsuleIcon("Campaign", Group.TALK, "megáfono", "megaphone") { Icons.Rounded.Campaign },
            CapsuleIcon("AlternateEmail", Group.TALK, "arroba", "at sign") { Icons.Rounded.AlternateEmail },
            CapsuleIcon("Tag", Group.TALK, "almohadilla", "hash") { Icons.Rounded.Tag },
            CapsuleIcon("Share", Group.TALK, "compartir", "share") { Icons.Rounded.Share },
            CapsuleIcon("Link", Group.TALK, "enlace", "link") { Icons.Rounded.Link },
            CapsuleIcon("Public", Group.TALK, "mundo", "globe") { Icons.Rounded.Public },
            CapsuleIcon("RecordVoiceOver", Group.TALK, "hablar", "speak") { Icons.Rounded.RecordVoiceOver },
        )

        private fun music() = listOf(
            CapsuleIcon("MusicNote", Group.MUSIC, "nota musical", "music note") { Icons.Rounded.MusicNote },
            CapsuleIcon("LibraryMusic", Group.MUSIC, "música", "music library") { Icons.Rounded.LibraryMusic },
            CapsuleIcon("Headphones", Group.MUSIC, "auriculares", "headphones") { Icons.Rounded.Headphones },
            CapsuleIcon("HeadsetMic", Group.MUSIC, "cascos con micro", "headset") { Icons.Rounded.HeadsetMic },
            CapsuleIcon("Album", Group.MUSIC, "disco", "record") { Icons.Rounded.Album },
            CapsuleIcon("Equalizer", Group.MUSIC, "ecualizador", "equalizer") { Icons.Rounded.Equalizer },
            CapsuleIcon("GraphicEq", Group.MUSIC, "ondas", "sound waves") { Icons.Rounded.GraphicEq },
            CapsuleIcon("PlayArrow", Group.MUSIC, "reproducir", "play") { Icons.Rounded.PlayArrow },
            CapsuleIcon("Pause", Group.MUSIC, "pausa", "pause") { Icons.Rounded.Pause },
            CapsuleIcon("PlayCircle", Group.MUSIC, "reproducir en círculo", "play circle") { Icons.Rounded.PlayCircle },
            CapsuleIcon("SkipNext", Group.MUSIC, "siguiente", "next") { Icons.Rounded.SkipNext },
            CapsuleIcon("VolumeUp", Group.MUSIC, "volumen", "volume") { Icons.Rounded.VolumeUp },
            CapsuleIcon("VolumeOff", Group.MUSIC, "silencio", "silent") { Icons.Rounded.VolumeOff },
            CapsuleIcon("Radio", Group.MUSIC, "radio", "radio") { Icons.Rounded.Radio },
            CapsuleIcon("Podcasts", Group.MUSIC, "podcast", "podcast") { Icons.Rounded.Podcasts },
            CapsuleIcon("Piano", Group.MUSIC, "piano", "piano") { Icons.Rounded.Piano },
            CapsuleIcon("Speaker", Group.MUSIC, "altavoz", "speaker") { Icons.Rounded.Speaker },
            CapsuleIcon("Movie", Group.MUSIC, "película", "film") { Icons.Rounded.Movie },
            CapsuleIcon("Tv", Group.MUSIC, "televisión", "television") { Icons.Rounded.Tv },
            CapsuleIcon("LiveTv", Group.MUSIC, "en directo", "live") { Icons.Rounded.LiveTv },
            CapsuleIcon("LocalActivity", Group.MUSIC, "entrada", "ticket") { Icons.Rounded.LocalActivity },
            CapsuleIcon("TheaterComedy", Group.MUSIC, "teatro", "theatre") { Icons.Rounded.TheaterComedy },
        )

        private fun faces() = listOf(
            CapsuleIcon("Person", Group.FACES, "persona", "person") { Icons.Rounded.Person },
            CapsuleIcon("Group", Group.FACES, "grupo", "group") { Icons.Rounded.Group },
            CapsuleIcon("Groups", Group.FACES, "multitud", "crowd") { Icons.Rounded.Groups },
            CapsuleIcon("Face", Group.FACES, "cara", "face") { Icons.Rounded.Face },
            CapsuleIcon("Face3", Group.FACES, "cara con pelo", "face with hair") { Icons.Rounded.Face3 },
            CapsuleIcon("SentimentSatisfied", Group.FACES, "contento", "happy") { Icons.Rounded.SentimentSatisfied },
            CapsuleIcon("SentimentVerySatisfied", Group.FACES, "muy contento", "very happy") { Icons.Rounded.SentimentVerySatisfied },
            CapsuleIcon("SentimentNeutral", Group.FACES, "neutral", "neutral") { Icons.Rounded.SentimentNeutral },
            CapsuleIcon("SentimentDissatisfied", Group.FACES, "triste", "sad") { Icons.Rounded.SentimentDissatisfied },
            CapsuleIcon("Mood", Group.FACES, "sonrisa", "smile") { Icons.Rounded.Mood },
            CapsuleIcon("ThumbUp", Group.FACES, "me gusta", "like") { Icons.Rounded.ThumbUp },
            CapsuleIcon("ThumbDown", Group.FACES, "no me gusta", "dislike") { Icons.Rounded.ThumbDown },
            CapsuleIcon("WavingHand", Group.FACES, "saludo", "wave") { Icons.Rounded.WavingHand },
            CapsuleIcon("Handshake", Group.FACES, "acuerdo", "handshake") { Icons.Rounded.Handshake },
            CapsuleIcon("Celebration", Group.FACES, "fiesta", "party") { Icons.Rounded.Celebration },
            CapsuleIcon("Cake", Group.FACES, "tarta", "cake") { Icons.Rounded.Cake },
            CapsuleIcon("CardGiftcard", Group.FACES, "regalo", "gift") { Icons.Rounded.CardGiftcard },
            CapsuleIcon("FamilyRestroom", Group.FACES, "familia", "family") { Icons.Rounded.FamilyRestroom },
            CapsuleIcon("ChildCare", Group.FACES, "bebé", "baby") { Icons.Rounded.ChildCare },
            CapsuleIcon("EmojiPeople", Group.FACES, "persona saludando", "person waving") { Icons.Rounded.EmojiPeople },
            CapsuleIcon("Psychology", Group.FACES, "mente", "mind") { Icons.Rounded.Psychology },
            CapsuleIcon("VolunteerActivism", Group.FACES, "cuidado", "care") { Icons.Rounded.VolunteerActivism },
            CapsuleIcon("SmartToy", Group.FACES, "robot", "robot") { Icons.Rounded.SmartToy },
        )

        private fun nature() = listOf(
            CapsuleIcon("WbSunny", Group.NATURE, "sol", "sun") { Icons.Rounded.WbSunny },
            CapsuleIcon("DarkMode", Group.NATURE, "luna", "moon") { Icons.Rounded.DarkMode },
            CapsuleIcon("Bedtime", Group.NATURE, "noche", "night") { Icons.Rounded.Bedtime },
            CapsuleIcon("Cloud", Group.NATURE, "nube", "cloud") { Icons.Rounded.Cloud },
            CapsuleIcon("WaterDrop", Group.NATURE, "gota", "drop") { Icons.Rounded.WaterDrop },
            CapsuleIcon("Thunderstorm", Group.NATURE, "tormenta", "storm") { Icons.Rounded.Thunderstorm },
            CapsuleIcon("AcUnit", Group.NATURE, "copo de nieve", "snowflake") { Icons.Rounded.AcUnit },
            CapsuleIcon("Air", Group.NATURE, "viento", "wind") { Icons.Rounded.Air },
            CapsuleIcon("Umbrella", Group.NATURE, "paraguas", "umbrella") { Icons.Rounded.Umbrella },
            CapsuleIcon("Thermostat", Group.NATURE, "termómetro", "thermometer") { Icons.Rounded.Thermostat },
            CapsuleIcon("Waves", Group.NATURE, "olas", "waves") { Icons.Rounded.Waves },
            CapsuleIcon("Pets", Group.NATURE, "huella", "paw") { Icons.Rounded.Pets },
            CapsuleIcon("LocalFlorist", Group.NATURE, "flor", "flower") { Icons.Rounded.LocalFlorist },
            CapsuleIcon("Park", Group.NATURE, "árbol", "tree") { Icons.Rounded.Park },
            CapsuleIcon("Forest", Group.NATURE, "bosque", "forest") { Icons.Rounded.Forest },
            CapsuleIcon("Grass", Group.NATURE, "hierba", "grass") { Icons.Rounded.Grass },
            CapsuleIcon("Eco", Group.NATURE, "hoja", "leaf") { Icons.Rounded.Eco },
            CapsuleIcon("Terrain", Group.NATURE, "montaña", "mountain") { Icons.Rounded.Terrain },
            CapsuleIcon("Landscape", Group.NATURE, "paisaje", "landscape") { Icons.Rounded.Landscape },
            CapsuleIcon("BeachAccess", Group.NATURE, "playa", "beach") { Icons.Rounded.BeachAccess },
            CapsuleIcon("CrueltyFree", Group.NATURE, "conejo", "rabbit") { Icons.Rounded.CrueltyFree },
            CapsuleIcon("EmojiNature", Group.NATURE, "abeja y flor", "bee and flower") { Icons.Rounded.EmojiNature },
            CapsuleIcon("Spa", Group.NATURE, "loto", "lotus") { Icons.Rounded.Spa },
        )

        private fun travel() = listOf(
            CapsuleIcon("DirectionsCar", Group.TRAVEL, "coche", "car") { Icons.Rounded.DirectionsCar },
            CapsuleIcon("DirectionsBus", Group.TRAVEL, "autobús", "bus") { Icons.Rounded.DirectionsBus },
            CapsuleIcon("DirectionsBike", Group.TRAVEL, "bicicleta", "bicycle") { Icons.Rounded.DirectionsBike },
            CapsuleIcon("TwoWheeler", Group.TRAVEL, "moto", "motorcycle") { Icons.Rounded.TwoWheeler },
            CapsuleIcon("ElectricScooter", Group.TRAVEL, "patinete", "scooter") { Icons.Rounded.ElectricScooter },
            CapsuleIcon("Train", Group.TRAVEL, "tren", "train") { Icons.Rounded.Train },
            CapsuleIcon("Subway", Group.TRAVEL, "metro", "subway") { Icons.Rounded.Subway },
            CapsuleIcon("Flight", Group.TRAVEL, "avión", "plane") { Icons.Rounded.Flight },
            CapsuleIcon("DirectionsBoat", Group.TRAVEL, "barco", "boat") { Icons.Rounded.DirectionsBoat },
            CapsuleIcon("LocalTaxi", Group.TRAVEL, "taxi", "taxi") { Icons.Rounded.LocalTaxi },
            CapsuleIcon("LocalShipping", Group.TRAVEL, "camión", "truck") { Icons.Rounded.LocalShipping },
            CapsuleIcon("RocketLaunch", Group.TRAVEL, "cohete", "rocket") { Icons.Rounded.RocketLaunch },
            CapsuleIcon("Navigation", Group.TRAVEL, "navegación", "navigation") { Icons.Rounded.Navigation },
            CapsuleIcon("NearMe", Group.TRAVEL, "cerca", "near me") { Icons.Rounded.NearMe },
            CapsuleIcon("Place", Group.TRAVEL, "lugar", "place") { Icons.Rounded.Place },
            CapsuleIcon("Map", Group.TRAVEL, "mapa", "map") { Icons.Rounded.Map },
            CapsuleIcon("Explore", Group.TRAVEL, "brújula", "compass") { Icons.Rounded.Explore },
            CapsuleIcon("Hotel", Group.TRAVEL, "hotel", "hotel") { Icons.Rounded.Hotel },
            CapsuleIcon("Luggage", Group.TRAVEL, "maleta", "luggage") { Icons.Rounded.Luggage },
            CapsuleIcon("LocalGasStation", Group.TRAVEL, "gasolinera", "fuel") { Icons.Rounded.LocalGasStation },
            CapsuleIcon("EvStation", Group.TRAVEL, "cargador de coche", "car charger") { Icons.Rounded.EvStation },
            CapsuleIcon("LocalParking", Group.TRAVEL, "aparcamiento", "parking") { Icons.Rounded.LocalParking },
            CapsuleIcon("Traffic", Group.TRAVEL, "semáforo", "traffic light") { Icons.Rounded.Traffic },
            CapsuleIcon("DirectionsWalk", Group.TRAVEL, "caminar", "walk") { Icons.Rounded.DirectionsWalk },
        )

        private fun food() = listOf(
            CapsuleIcon("Restaurant", Group.FOOD, "restaurante", "restaurant") { Icons.Rounded.Restaurant },
            CapsuleIcon("LocalCafe", Group.FOOD, "café", "coffee") { Icons.Rounded.LocalCafe },
            CapsuleIcon("LocalBar", Group.FOOD, "copa", "cocktail") { Icons.Rounded.LocalBar },
            CapsuleIcon("WineBar", Group.FOOD, "vino", "wine") { Icons.Rounded.WineBar },
            CapsuleIcon("SportsBar", Group.FOOD, "cerveza", "beer") { Icons.Rounded.SportsBar },
            CapsuleIcon("LocalPizza", Group.FOOD, "pizza", "pizza") { Icons.Rounded.LocalPizza },
            CapsuleIcon("Fastfood", Group.FOOD, "hamburguesa", "burger") { Icons.Rounded.Fastfood },
            CapsuleIcon("LunchDining", Group.FOOD, "comida", "lunch") { Icons.Rounded.LunchDining },
            CapsuleIcon("RamenDining", Group.FOOD, "ramen", "noodles") { Icons.Rounded.RamenDining },
            CapsuleIcon("BakeryDining", Group.FOOD, "cruasán", "croissant") { Icons.Rounded.BakeryDining },
            CapsuleIcon("Icecream", Group.FOOD, "helado", "ice cream") { Icons.Rounded.Icecream },
            CapsuleIcon("Cookie", Group.FOOD, "galleta", "cookie") { Icons.Rounded.Cookie },
            CapsuleIcon("Egg", Group.FOOD, "huevo", "egg") { Icons.Rounded.Egg },
            CapsuleIcon("SetMeal", Group.FOOD, "pescado", "fish") { Icons.Rounded.SetMeal },
            CapsuleIcon("DeliveryDining", Group.FOOD, "reparto", "delivery") { Icons.Rounded.DeliveryDining },
            CapsuleIcon("TakeoutDining", Group.FOOD, "para llevar", "takeout") { Icons.Rounded.TakeoutDining },
            CapsuleIcon("OutdoorGrill", Group.FOOD, "parrilla", "grill") { Icons.Rounded.OutdoorGrill },
            CapsuleIcon("Liquor", Group.FOOD, "botella", "bottle") { Icons.Rounded.Liquor },
        )

        private fun sport() = listOf(
            CapsuleIcon("FitnessCenter", Group.SPORT, "pesas", "weights") { Icons.Rounded.FitnessCenter },
            CapsuleIcon("DirectionsRun", Group.SPORT, "correr", "run") { Icons.Rounded.DirectionsRun },
            CapsuleIcon("SportsSoccer", Group.SPORT, "fútbol", "football") { Icons.Rounded.SportsSoccer },
            CapsuleIcon("SportsBasketball", Group.SPORT, "baloncesto", "basketball") { Icons.Rounded.SportsBasketball },
            CapsuleIcon("SportsTennis", Group.SPORT, "tenis", "tennis") { Icons.Rounded.SportsTennis },
            CapsuleIcon("SportsVolleyball", Group.SPORT, "voleibol", "volleyball") { Icons.Rounded.SportsVolleyball },
            CapsuleIcon("SportsBaseball", Group.SPORT, "béisbol", "baseball") { Icons.Rounded.SportsBaseball },
            CapsuleIcon("SportsEsports", Group.SPORT, "videojuegos", "video games") { Icons.Rounded.SportsEsports },
            CapsuleIcon("SportsMartialArts", Group.SPORT, "artes marciales", "martial arts") { Icons.Rounded.SportsMartialArts },
            CapsuleIcon("SportsMma", Group.SPORT, "boxeo", "boxing") { Icons.Rounded.SportsMma },
            CapsuleIcon("SportsMotorsports", Group.SPORT, "casco", "helmet") { Icons.Rounded.SportsMotorsports },
            CapsuleIcon("SelfImprovement", Group.SPORT, "meditar", "meditate") { Icons.Rounded.SelfImprovement },
            CapsuleIcon("Pool", Group.SPORT, "nadar", "swim") { Icons.Rounded.Pool },
            CapsuleIcon("Hiking", Group.SPORT, "senderismo", "hiking") { Icons.Rounded.Hiking },
            CapsuleIcon("DownhillSkiing", Group.SPORT, "esquí", "skiing") { Icons.Rounded.DownhillSkiing },
            CapsuleIcon("Surfing", Group.SPORT, "surf", "surfing") { Icons.Rounded.Surfing },
            CapsuleIcon("Skateboarding", Group.SPORT, "monopatín", "skateboard") { Icons.Rounded.Skateboarding },
            CapsuleIcon("EmojiEvents", Group.SPORT, "trofeo", "trophy") { Icons.Rounded.EmojiEvents },
            CapsuleIcon("MilitaryTech", Group.SPORT, "medalla", "medal") { Icons.Rounded.MilitaryTech },
            CapsuleIcon("MonitorHeart", Group.SPORT, "pulso", "pulse") { Icons.Rounded.MonitorHeart },
            CapsuleIcon("Casino", Group.SPORT, "dado", "dice") { Icons.Rounded.Casino },
            CapsuleIcon("Extension", Group.SPORT, "puzle", "puzzle") { Icons.Rounded.Extension },
        )

        private fun tech() = listOf(
            CapsuleIcon("Smartphone", Group.TECH, "móvil", "phone") { Icons.Rounded.Smartphone },
            CapsuleIcon("Laptop", Group.TECH, "portátil", "laptop") { Icons.Rounded.Laptop },
            CapsuleIcon("Computer", Group.TECH, "ordenador", "computer") { Icons.Rounded.Computer },
            CapsuleIcon("Watch", Group.TECH, "reloj inteligente", "watch") { Icons.Rounded.Watch },
            CapsuleIcon("Tablet", Group.TECH, "tableta", "tablet") { Icons.Rounded.Tablet },
            CapsuleIcon("Keyboard", Group.TECH, "teclado", "keyboard") { Icons.Rounded.Keyboard },
            CapsuleIcon("Mouse", Group.TECH, "ratón", "mouse") { Icons.Rounded.Mouse },
            CapsuleIcon("Print", Group.TECH, "impresora", "printer") { Icons.Rounded.Print },
            CapsuleIcon("Wifi", Group.TECH, "wifi", "wifi") { Icons.Rounded.Wifi },
            CapsuleIcon("Bluetooth", Group.TECH, "bluetooth", "bluetooth") { Icons.Rounded.Bluetooth },
            CapsuleIcon("SignalCellularAlt", Group.TECH, "cobertura", "signal") { Icons.Rounded.SignalCellularAlt },
            CapsuleIcon("Nfc", Group.TECH, "pago sin contacto", "nfc") { Icons.Rounded.Nfc },
            CapsuleIcon("BatteryFull", Group.TECH, "batería", "battery") { Icons.Rounded.BatteryFull },
            CapsuleIcon("BatteryChargingFull", Group.TECH, "cargando", "charging") { Icons.Rounded.BatteryChargingFull },
            CapsuleIcon("Power", Group.TECH, "enchufe", "plug") { Icons.Rounded.Power },
            CapsuleIcon("Memory", Group.TECH, "chip", "chip") { Icons.Rounded.Memory },
            CapsuleIcon("Usb", Group.TECH, "usb", "usb") { Icons.Rounded.Usb },
            CapsuleIcon("CameraAlt", Group.TECH, "cámara", "camera") { Icons.Rounded.CameraAlt },
            CapsuleIcon("PhotoCamera", Group.TECH, "foto", "photo") { Icons.Rounded.PhotoCamera },
            CapsuleIcon("Image", Group.TECH, "imagen", "picture") { Icons.Rounded.Image },
            CapsuleIcon("Download", Group.TECH, "descarga", "download") { Icons.Rounded.Download },
            CapsuleIcon("Upload", Group.TECH, "subida", "upload") { Icons.Rounded.Upload },
            CapsuleIcon("CloudDownload", Group.TECH, "descarga de la nube", "cloud download") { Icons.Rounded.CloudDownload },
            CapsuleIcon("Sync", Group.TECH, "sincronizar", "sync") { Icons.Rounded.Sync },
            CapsuleIcon("Code", Group.TECH, "código", "code") { Icons.Rounded.Code },
            CapsuleIcon("Terminal", Group.TECH, "terminal", "terminal") { Icons.Rounded.Terminal },
            CapsuleIcon("BugReport", Group.TECH, "bicho", "bug") { Icons.Rounded.BugReport },
            CapsuleIcon("Android", Group.TECH, "android", "android") { Icons.Rounded.Android },
            CapsuleIcon("QrCode", Group.TECH, "código qr", "qr code") { Icons.Rounded.QrCode },
            CapsuleIcon("FlashlightOn", Group.TECH, "linterna", "flashlight") { Icons.Rounded.FlashlightOn },
            CapsuleIcon("Security", Group.TECH, "seguridad", "security") { Icons.Rounded.Security },
        )

        private fun home() = listOf(
            CapsuleIcon("Home", Group.HOME, "casa", "home") { Icons.Rounded.Home },
            CapsuleIcon("Alarm", Group.HOME, "alarma", "alarm") { Icons.Rounded.Alarm },
            CapsuleIcon("Timer", Group.HOME, "temporizador", "timer") { Icons.Rounded.Timer },
            CapsuleIcon("HourglassTop", Group.HOME, "reloj de arena", "hourglass") { Icons.Rounded.HourglassTop },
            CapsuleIcon("Schedule", Group.HOME, "hora", "time") { Icons.Rounded.Schedule },
            CapsuleIcon("CalendarMonth", Group.HOME, "calendario", "calendar") { Icons.Rounded.CalendarMonth },
            CapsuleIcon("Event", Group.HOME, "cita", "event") { Icons.Rounded.Event },
            CapsuleIcon("Bed", Group.HOME, "cama", "bed") { Icons.Rounded.Bed },
            CapsuleIcon("Chair", Group.HOME, "silla", "chair") { Icons.Rounded.Chair },
            CapsuleIcon("Kitchen", Group.HOME, "nevera", "fridge") { Icons.Rounded.Kitchen },
            CapsuleIcon("LocalLaundryService", Group.HOME, "lavadora", "washing machine") { Icons.Rounded.LocalLaundryService },
            CapsuleIcon("Shower", Group.HOME, "ducha", "shower") { Icons.Rounded.Shower },
            CapsuleIcon("MedicalServices", Group.HOME, "botiquín", "first aid") { Icons.Rounded.MedicalServices },
            CapsuleIcon("Medication", Group.HOME, "medicina", "medicine") { Icons.Rounded.Medication },
            CapsuleIcon("LocalHospital", Group.HOME, "hospital", "hospital") { Icons.Rounded.LocalHospital },
            CapsuleIcon("School", Group.HOME, "estudios", "school") { Icons.Rounded.School },
            CapsuleIcon("MenuBook", Group.HOME, "libro", "book") { Icons.Rounded.MenuBook },
            CapsuleIcon("Newspaper", Group.HOME, "periódico", "newspaper") { Icons.Rounded.Newspaper },
            CapsuleIcon("Brush", Group.HOME, "pincel", "brush") { Icons.Rounded.Brush },
            CapsuleIcon("Palette", Group.HOME, "paleta", "palette") { Icons.Rounded.Palette },
            CapsuleIcon("ContentCut", Group.HOME, "tijeras", "scissors") { Icons.Rounded.ContentCut },
            CapsuleIcon("Build", Group.HOME, "herramienta", "tool") { Icons.Rounded.Build },
            CapsuleIcon("Checkroom", Group.HOME, "percha", "hanger") { Icons.Rounded.Checkroom },
            CapsuleIcon("Diamond", Group.HOME, "diamante", "diamond") { Icons.Rounded.Diamond },
        )

        private fun work() = listOf(
            CapsuleIcon("Work", Group.WORK, "maletín", "briefcase") { Icons.Rounded.Work },
            CapsuleIcon("Business", Group.WORK, "edificio", "building") { Icons.Rounded.Business },
            CapsuleIcon("Store", Group.WORK, "tienda", "shop") { Icons.Rounded.Store },
            CapsuleIcon("ShoppingCart", Group.WORK, "carrito", "cart") { Icons.Rounded.ShoppingCart },
            CapsuleIcon("ShoppingBag", Group.WORK, "bolsa", "bag") { Icons.Rounded.ShoppingBag },
            CapsuleIcon("LocalOffer", Group.WORK, "oferta", "offer") { Icons.Rounded.LocalOffer },
            CapsuleIcon("CreditCard", Group.WORK, "tarjeta", "card") { Icons.Rounded.CreditCard },
            CapsuleIcon("AccountBalance", Group.WORK, "banco", "bank") { Icons.Rounded.AccountBalance },
            CapsuleIcon("AccountBalanceWallet", Group.WORK, "cartera", "wallet") { Icons.Rounded.AccountBalanceWallet },
            CapsuleIcon("Payments", Group.WORK, "billetes", "cash") { Icons.Rounded.Payments },
            CapsuleIcon("AttachMoney", Group.WORK, "dólar", "dollar") { Icons.Rounded.AttachMoney },
            CapsuleIcon("Euro", Group.WORK, "euro", "euro") { Icons.Rounded.Euro },
            CapsuleIcon("Savings", Group.WORK, "hucha", "piggy bank") { Icons.Rounded.Savings },
            CapsuleIcon("Receipt", Group.WORK, "recibo", "receipt") { Icons.Rounded.Receipt },
            CapsuleIcon("TrendingUp", Group.WORK, "subida", "rising") { Icons.Rounded.TrendingUp },
            CapsuleIcon("BarChart", Group.WORK, "gráfico", "chart") { Icons.Rounded.BarChart },
            CapsuleIcon("PieChart", Group.WORK, "gráfico circular", "pie chart") { Icons.Rounded.PieChart },
            CapsuleIcon("Description", Group.WORK, "documento", "document") { Icons.Rounded.Description },
            CapsuleIcon("Folder", Group.WORK, "carpeta", "folder") { Icons.Rounded.Folder },
            CapsuleIcon("AttachFile", Group.WORK, "clip", "paperclip") { Icons.Rounded.AttachFile },
            CapsuleIcon("Inventory2", Group.WORK, "caja", "box") { Icons.Rounded.Inventory2 },
            CapsuleIcon("LocalMall", Group.WORK, "compras", "shopping") { Icons.Rounded.LocalMall },
            CapsuleIcon("Calculate", Group.WORK, "calculadora", "calculator") { Icons.Rounded.Calculate },
            CapsuleIcon("Gavel", Group.WORK, "mazo", "gavel") { Icons.Rounded.Gavel },
        )
    }
}
