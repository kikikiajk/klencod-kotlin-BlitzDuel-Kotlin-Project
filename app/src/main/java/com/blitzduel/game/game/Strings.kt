package com.blitzduel.game.game

/**
 * Holds all localized strings for instant Arabic / English switching
 * without recreating the Activity.
 */
data class GameStrings(
    val isRtl: Boolean,
    val appTitle: String,
    val appSubtitle: String,
    val sameDeviceTag: String,
    val playerOneDefault: String,
    val playerTwoDefault: String,
    val winsLabel: String,
    val matchesLabel: String,
    val playNow: String,
    val firstTo: String,
    val settings: String,
    val sound: String,
    val vibration: String,
    val language: String,
    val arabicOption: String,
    val englishOption: String,
    val close: String,
    val resetStats: String,
    val playerOneNameLabel: String,
    val playerTwoNameLabel: String,
    val roundWord: String,
    val paused: String,
    val resume: String,
    val restartMatch: String,
    val home: String,
    val nextRound: String,
    val playAgain: String,
    val roundWinner: String,
    val championTitle: String,
    val vsLabel: String,
    // Mode titles & descriptions
    val medleyTitle: String,
    val medleyDesc: String,
    val lightningTitle: String,
    val lightningDesc: String,
    val runnerTitle: String,
    val runnerDesc: String,
    val starRushTitle: String,
    val starRushDesc: String,
    // Lightning game copy
    val lightningWait: String,
    val lightningFake: String,
    val lightningGo: String,
    val lightningTooEarly: String,
    val lightningFastest: String,
    val lightningOpponentFault: String,
    val tapReady: String,
    val readyBadge: String,
    // Runner game copy
    val runnerHint: String,
    val runnerDoubleJump: String,
    val runnerCrashed: String,
    val runnerSurvived: String,
    val runnerDistance: String,
    // Star rush copy
    val starRushHint: String,
    val starRushTime: String,
    val starRushSuddenDeath: String,
    val starRushScoreWin: String,
    val starRushTieBreak: String
) {
    fun titleFor(mode: GameMode): String = when (mode) {
        GameMode.MEDLEY -> medleyTitle
        GameMode.LIGHTNING -> lightningTitle
        GameMode.RUNNER -> runnerTitle
        GameMode.STAR_RUSH -> starRushTitle
    }

    fun descFor(mode: GameMode): String = when (mode) {
        GameMode.MEDLEY -> medleyDesc
        GameMode.LIGHTNING -> lightningDesc
        GameMode.RUNNER -> runnerDesc
        GameMode.STAR_RUSH -> starRushDesc
    }

    fun displayName(player: Player, settings: GameSettings): String {
        val custom = if (player == Player.ONE) settings.playerOneName else settings.playerTwoName
        return custom.trim().ifEmpty {
            if (player == Player.ONE) playerOneDefault else playerTwoDefault
        }
    }
}

val ArabicStrings = GameStrings(
    isRtl = true,
    appTitle = "تحدي البرق",
    appSubtitle = "ألعاب سرعة وتحدي للاعبَين على نفس الجهاز",
    sameDeviceTag = "لاعبان • شاشة واحدة",
    playerOneDefault = "اللاعب ١",
    playerTwoDefault = "اللاعب ٢",
    winsLabel = "فوز",
    matchesLabel = "مباريات",
    playNow = "ابدأ التحدي",
    firstTo = "الأول إلى",
    settings = "الإعدادات",
    sound = "المؤثرات الصوتية",
    vibration = "الاهتزاز",
    language = "اللغة",
    arabicOption = "العربية",
    englishOption = "English",
    close = "إغلاق",
    resetStats = "تصفير الإحصائيات",
    playerOneNameLabel = "اسم اللاعب ١ (الأعلى)",
    playerTwoNameLabel = "اسم اللاعب ٢ (الأسفل)",
    roundWord = "جولة",
    paused = "إيقاف مؤقت",
    resume = "متابعة",
    restartMatch = "إعادة المباراة",
    home = "الرئيسية",
    nextRound = "الجولة التالية",
    playAgain = "العب مرة ثانية",
    roundWinner = "فائز الجولة",
    championTitle = "بطل التحدي!",
    vsLabel = "ضد",
    medleyTitle = "البطولة العشوائية",
    medleyDesc = "خلطة حماسية تتنقل بين كل الألعاب!",
    lightningTitle = "سباق البرق",
    lightningDesc = "انتظر الإشارة الخضراء واضغط أول واحد",
    runnerTitle = "قفز العقبات",
    runnerDesc = "اقفز فوق العقبات وتفادى الاصطدام",
    starRushTitle = "صائد النجوم",
    starRushDesc = "اجمع النجوم وتجنّب القنابل خلال ١٥ ثانية",
    lightningWait = "استعد... انتظر الأخضر",
    lightningFake = "خدعة! لا تضغط!",
    lightningGo = "اضغط الآن!",
    lightningTooEarly = "استعجلت! نقطة لمنافسك",
    lightningFastest = "الأسرع!",
    lightningOpponentFault = "خطأ من منافسك! نقطة لك",
    tapReady = "المس للاستعداد",
    readyBadge = "جاهز!",
    runnerHint = "المس للقفز • لمستين للقفز المزدوج",
    runnerDoubleJump = "قفزة مزدوجة!",
    runnerCrashed = "اصطدمت بالعقبة!",
    runnerSurvived = "صمدت أكثر!",
    runnerDistance = "م",
    starRushHint = "اجمع النجوم وابتعد عن القنابل",
    starRushTime = "ث",
    starRushSuddenDeath = "نقطة حاسمة!",
    starRushScoreWin = "أعلى نتيجة!",
    starRushTieBreak = "فوز باللمسة الذهبية!"
)

val EnglishStrings = GameStrings(
    isRtl = false,
    appTitle = "Blitz Duel",
    appSubtitle = "Fast 2-player arcade battles on one phone",
    sameDeviceTag = "2 PLAYERS • 1 SCREEN",
    playerOneDefault = "Player 1",
    playerTwoDefault = "Player 2",
    winsLabel = "Wins",
    matchesLabel = "Matches",
    playNow = "START DUEL",
    firstTo = "First to",
    settings = "Settings",
    sound = "Sound Effects",
    vibration = "Haptics",
    language = "Language",
    arabicOption = "العربية",
    englishOption = "English",
    close = "Done",
    resetStats = "Reset Stats",
    playerOneNameLabel = "Player 1 Name (Top)",
    playerTwoNameLabel = "Player 2 Name (Bottom)",
    roundWord = "ROUND",
    paused = "Paused",
    resume = "Resume",
    restartMatch = "Restart Match",
    home = "Home",
    nextRound = "Next Round",
    playAgain = "Rematch",
    roundWinner = "Round Winner",
    championTitle = "Champion!",
    vsLabel = "VS",
    medleyTitle = "Party Medley",
    medleyDesc = "Random mix of all 3 arcade games!",
    lightningTitle = "Lightning Tap",
    lightningDesc = "Wait for green and tap first to score",
    runnerTitle = "Neon Jump",
    runnerDesc = "Double-jump hurdles and outlast your rival",
    starRushTitle = "Star Rush",
    starRushDesc = "Catch stars, dodge bombs in 15 seconds",
    lightningWait = "Wait for GREEN...",
    lightningFake = "FAKE! HOLD!",
    lightningGo = "TAP NOW!",
    lightningTooEarly = "Too early! Point lost",
    lightningFastest = "Fastest!",
    lightningOpponentFault = "Rival fouled! Point yours",
    tapReady = "Tap when ready",
    readyBadge = "READY!",
    runnerHint = "Tap to jump • Tap again to double-jump",
    runnerDoubleJump = "DOUBLE!",
    runnerCrashed = "Crashed!",
    runnerSurvived = "Outlasted!",
    runnerDistance = "m",
    starRushHint = "Tap stars, dodge bombs",
    starRushTime = "s",
    starRushSuddenDeath = "SUDDEN DEATH!",
    starRushScoreWin = "High score!",
    starRushTieBreak = "Golden star win!"
)

fun stringsFor(language: AppLanguage): GameStrings =
    if (language == AppLanguage.ARABIC) ArabicStrings else EnglishStrings
