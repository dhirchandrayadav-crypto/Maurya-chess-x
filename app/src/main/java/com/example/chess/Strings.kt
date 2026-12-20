package com.example.chess

data class AppStrings(
    val appTitle: String,
    val tagline: String,
    val playVsComputer: String,
    val localTwoPlayer: String,
    val difficulty: String,
    val gameHistory: String,
    val settings: String,
    val howToPlay: String,
    val aboutTitle: String,
    val resumeGame: String,
    val white: String,
    val black: String,
    val player1White: String,
    val player2Black: String,
    val computer: String,
    val you: String,
    val thinking: String,
    val yourTurn: String,
    val whiteTurn: String,
    val blackTurn: String,
    val check: String,
    val checkmate: String,
    val stalemate: String,
    val draw: String,
    val drawAgreed: String,
    val drawRepetition: String,
    val drawFiftyMove: String,
    val drawInsufficient: String,
    val resignation: String,
    val timeout: String,
    val wins: String,
    val winnerLabel: String,
    val totalMoves: String,
    val duration: String,
    val playAgain: String,
    val mainMenu: String,
    val startGame: String,
    val cancel: String,
    val confirm: String,
    val chooseSide: String,
    val chessClock: String,
    val noClock: String,
    val undo: String,
    val redo: String,
    val hint: String,
    val flip: String,
    val restart: String,
    val pause: String,
    val resume: String,
    val newGame: String,
    val resign: String,
    val offerDraw: String,
    val moves: String,
    val promoteTitle: String,
    val gamePaused: String,
    val confirmResign: String,
    val confirmRestart: String,
    val drawOfferTitle: String,
    val drawOfferDesc: String,
    val accept: String,
    val decline: String,
    val aiDeclinedDraw: String,
    val aiAcceptedDraw: String,
    val noHistoryYet: String,
    val noHistoryTip: String,
    val clearHistory: String,
    val graphicsMode: String,
    val mode3D: String,
    val mode2D: String,
    val boardTheme: String,
    val pieceTheme: String,
    val soundEffects: String,
    val backgroundMusic: String,
    val animations: String,
    val cameraPreset: String,
    val autoRotate2P: String,
    val legalHighlights: String,
    val coordinates: String,
    val language: String,
    val lowFpsFallbackNotice: String,
    val aboutDesc: String,
    val engineNote: String,
    val back: String,
    val resetCamera: String,
    val difficultyName: (Difficulty) -> String,
    val difficultyDesc: (Difficulty) -> String,
    val boardThemeName: (BoardTheme) -> String,
    val pieceThemeName: (PieceTheme) -> String,
    val cameraPresetName: (CameraPreset) -> String,
    val rulesSections: List<Pair<String, String>>
)

object Localization {
    private val EN = AppStrings(
        appTitle = "MAURYA CHESS X",
        tagline = "THINK. PLAY. CONQUER.",
        playVsComputer = "Play vs Computer",
        localTwoPlayer = "Local 2 Player",
        difficulty = "Difficulty",
        gameHistory = "Game History",
        settings = "Settings",
        howToPlay = "How to Play",
        aboutTitle = "About MAURYA CHESS X",
        resumeGame = "Resume Game",
        white = "White",
        black = "Black",
        player1White = "Player 1 (White)",
        player2Black = "Player 2 (Black)",
        computer = "Maurya AI",
        you = "You",
        thinking = "Thinking...",
        yourTurn = "Your Turn",
        whiteTurn = "White to Move",
        blackTurn = "Black to Move",
        check = "CHECK",
        checkmate = "Checkmate",
        stalemate = "Stalemate",
        draw = "Draw",
        drawAgreed = "Draw by Agreement",
        drawRepetition = "Threefold Repetition",
        drawFiftyMove = "Fifty-Move Rule",
        drawInsufficient = "Insufficient Material",
        resignation = "Resignation",
        timeout = "Time Expired",
        wins = "Wins!",
        winnerLabel = "Winner",
        totalMoves = "Total Moves",
        duration = "Duration",
        playAgain = "Play Again",
        mainMenu = "Main Menu",
        startGame = "Start Match",
        cancel = "Cancel",
        confirm = "Confirm",
        chooseSide = "Choose Your Color",
        chessClock = "Chess Clock",
        noClock = "Unlimited",
        undo = "Undo",
        redo = "Redo",
        hint = "Hint",
        flip = "Flip",
        restart = "Restart",
        pause = "Pause",
        resume = "Resume",
        newGame = "New Game",
        resign = "Resign",
        offerDraw = "Draw",
        moves = "Moves",
        promoteTitle = "Promote Pawn",
        gamePaused = "Game Paused",
        confirmResign = "Are you sure you want to resign this match?",
        confirmRestart = "Restart the board from the opening position?",
        drawOfferTitle = "Draw Offer",
        drawOfferDesc = "Does the opponent accept a draw?",
        accept = "Accept",
        decline = "Decline",
        aiDeclinedDraw = "AI declined the draw offer and continues fighting.",
        aiAcceptedDraw = "AI accepted the draw offer.",
        noHistoryYet = "No Matches Recorded Yet",
        noHistoryTip = "Complete a match vs AI or a friend to see it archived here.",
        clearHistory = "Clear History",
        graphicsMode = "Graphics Mode",
        mode3D = "3D Luxury",
        mode2D = "2D Classic",
        boardTheme = "Board Theme",
        pieceTheme = "Piece Theme",
        soundEffects = "Sound Effects",
        backgroundMusic = "Royal Ambience",
        animations = "Piece Animations",
        cameraPreset = "3D Camera Angle",
        autoRotate2P = "Auto-Flip (2 Player)",
        legalHighlights = "Legal Move Highlights",
        coordinates = "Board Coordinates",
        language = "Language",
        lowFpsFallbackNotice = "Switched to 2D Classic for smoother performance.",
        aboutDesc = "MAURYA CHESS X brings royal obsidian-and-gold craftsmanship to classic strategy chess. Engineered natively for smooth offline gameplay on Android phones and tablets.",
        engineNote = "Powered by a built-in FIDE-compliant chess rules engine and multi-tier offline alpha-beta AI with opening book, transposition tables, and quiescence search.",
        back = "Back",
        resetCamera = "Reset View",
        difficultyName = {
            when (it) {
                Difficulty.BEGINNER -> "Beginner"
                Difficulty.EASY -> "Easy"
                Difficulty.MEDIUM -> "Medium"
                Difficulty.HARD -> "Hard"
                Difficulty.EXPERT -> "Expert"
            }
        },
        difficultyDesc = {
            when (it) {
                Difficulty.BEGINNER -> "Relaxed play (~600 Elo). Great for learning moves."
                Difficulty.EASY -> "Casual tactics (~950 Elo). Forgiving openings."
                Difficulty.MEDIUM -> "Balanced club play (~1350 Elo) with opening book."
                Difficulty.HARD -> "Strong tactical search (~1700 Elo)."
                Difficulty.EXPERT -> "Maximum depth AI (~2050 Elo). No mercy."
            }
        },
        boardThemeName = {
            when (it) {
                BoardTheme.ROYAL_WALNUT_MARBLE -> "Walnut & Marble"
                BoardTheme.CLASSIC_EBONY_GOLD -> "Ebony & Gold"
                BoardTheme.NERO_CARRARA -> "Nero & Carrara"
                BoardTheme.EMERALD_MAHOGANY -> "Emerald & Mahogany"
            }
        },
        pieceThemeName = {
            when (it) {
                PieceTheme.GOLD_OBSIDIAN -> "Gold & Obsidian"
                PieceTheme.IVORY_EBONY -> "Ivory & Ebony"
                PieceTheme.ROYAL_PLATINUM_BRONZE -> "Platinum & Bronze"
            }
        },
        cameraPresetName = {
            when (it) {
                CameraPreset.ROYAL_ANGLE -> "Royal 3D"
                CameraPreset.HIGH_OVERVIEW -> "Overhead"
                CameraPreset.DRAMATIC_LOW -> "Cinematic"
            }
        },
        rulesSections = listOf(
            "Objective" to "Checkmate the opponent's King by placing it under direct attack with no legal escape, block, or capture.",
            "Piece Movement" to "King moves 1 square any direction. Queen moves straight or diagonal. Rook moves horizontally/vertically. Bishop moves diagonally. Knight jumps in an L-shape. Pawns advance forward and capture diagonally.",
            "Special Moves" to "Castling moves King 2 squares toward an unmoved Rook (not through or out of check). En Passant captures a pawn immediately after it advances two squares past yours. Pawns reaching the back rank promote to Queen, Rook, Bishop, or Knight.",
            "Draws & Endings" to "Games end in a draw by Stalemate (no legal moves, not in check), Threefold Repetition, Fifty-Move Rule (50 moves with no pawn move or capture), Insufficient Material, or Mutual Agreement.",
            "3D Camera Controls" to "Tap a piece to highlight legal moves, then tap a highlighted square. Drag across the board edge or use two fingers to orbit and zoom the 3D view. Switch to 2D Classic anytime in Settings."
        )
    )

    private val HI = AppStrings(
        appTitle = "मौर्य चेस X",
        tagline = "सोचो. खेलो. जीतो.",
        playVsComputer = "कंप्यूटर से खेलें",
        localTwoPlayer = "लोकल 2 खिलाड़ी",
        difficulty = "कठिनाई स्तर",
        gameHistory = "खेल इतिहास",
        settings = "सेटिंग्स",
        howToPlay = "कैसे खेलें",
        aboutTitle = "MAURYA CHESS X के बारे में",
        resumeGame = "खेल जारी रखें",
        white = "सफ़ेद",
        black = "काला",
        player1White = "खिलाड़ी 1 (सफ़ेद)",
        player2Black = "खिलाड़ी 2 (काला)",
        computer = "मौर्य AI",
        you = "आप",
        thinking = "सोच रहा है...",
        yourTurn = "आपकी चाल",
        whiteTurn = "सफ़ेद की चाल",
        blackTurn = "काले की चाल",
        check = "शह",
        checkmate = "शह और मात",
        stalemate = "गतिरोध (स्टेलमेट)",
        draw = "ड्रॉ (बराबरी)",
        drawAgreed = "सहमति से ड्रॉ",
        drawRepetition = "तीन बार पुनरावृत्ति",
        drawFiftyMove = "50 चाल नियम",
        drawInsufficient = "अपर्याप्त मोहरे",
        resignation = "हार मान ली",
        timeout = "समय समाप्त",
        wins = "जीत!",
        winnerLabel = "विजेता",
        totalMoves = "कुल चालें",
        duration = "अवधि",
        playAgain = "फिर से खेलें",
        mainMenu = "मुख्य मेनू",
        startGame = "मैच शुरू करें",
        cancel = "रद्द करें",
        confirm = "पुष्टि करें",
        chooseSide = "अपना रंग चुनें",
        chessClock = "शतरंज घड़ी",
        noClock = "असीमित",
        undo = "पूर्ववत",
        redo = "पुनः करें",
        hint = "सुझाव",
        flip = "पलटें",
        restart = "पुनः आरंभ",
        pause = "रोकें",
        resume = "जारी रखें",
        newGame = "नया खेल",
        resign = "हार मानें",
        offerDraw = "ड्रॉ",
        moves = "चालें",
        promoteTitle = "प्यादा पदोन्नति",
        gamePaused = "खेल रुका है",
        confirmResign = "क्या आप वाकई यह मैच हारना चाहते हैं?",
        confirmRestart = "क्या बोर्ड को शुरुआत से रीस्टार्ट करें?",
        drawOfferTitle = "ड्रॉ प्रस्ताव",
        drawOfferDesc = "क्या प्रतिद्वंद्वी ड्रॉ स्वीकार करता है?",
        accept = "स्वीकारें",
        decline = "अस्वीकारें",
        aiDeclinedDraw = "AI ने ड्रॉ प्रस्ताव ठुकरा दिया।",
        aiAcceptedDraw = "AI ने ड्रॉ स्वीकार कर लिया।",
        noHistoryYet = "अभी कोई मैच दर्ज नहीं",
        noHistoryTip = "AI या मित्र के साथ मैच पूरा करें और यहाँ देखें।",
        clearHistory = "इतिहास मिटाएं",
        graphicsMode = "ग्राफ़िक्स मोड",
        mode3D = "3D लग्ज़री",
        mode2D = "2D क्लासिक",
        boardTheme = "बोर्ड थीम",
        pieceTheme = "मोहरा थीम",
        soundEffects = "ध्वनि प्रभाव",
        backgroundMusic = "शाही संगीत",
        animations = "एनीमेशन",
        cameraPreset = "3D कैमरा कोण",
        autoRotate2P = "ऑटो-फ्लिप (2 खिलाड़ी)",
        legalHighlights = "वैध चाल संकेत",
        coordinates = "बोर्ड निर्देशांक",
        language = "भाषा",
        lowFpsFallbackNotice = "बेहतर प्रदर्शन के लिए 2D क्लासिक चालू किया गया।",
        aboutDesc = "MAURYA CHESS X क्लासिक शतरंज में काले और सुनहरे शाही अनुभव का संगम है। यह Android फ़ोन और टैबलेट के लिए पूरी तरह ऑफ़लाइन और तेज़ चलता है।",
        engineNote = "बिल्ट-इन FIDE नियम इंजन और ओपनिंग बुक, ट्रांसपोज़िशन टेबल एवं अल्फा-बीटा सर्च पर आधारित शक्तिशाली ऑफ़लाइन AI द्वारा संचालित।",
        back = "वापस",
        resetCamera = "व्यू रीसेट",
        difficultyName = {
            when (it) {
                Difficulty.BEGINNER -> "शुरुआती"
                Difficulty.EASY -> "आसान"
                Difficulty.MEDIUM -> "मध्यम"
                Difficulty.HARD -> "कठिन"
                Difficulty.EXPERT -> "विशेषज्ञ"
            }
        },
        difficultyDesc = {
            when (it) {
                Difficulty.BEGINNER -> "आरामदायक खेल (~600 Elo)। सीखने के लिए उत्तम।"
                Difficulty.EASY -> "साधारण रणनीति (~950 Elo)।"
                Difficulty.MEDIUM -> "संतुलित क्लब स्तर (~1350 Elo) ओपनिंग बुक के साथ।"
                Difficulty.HARD -> "तेज़ रणनीतिक खोज (~1700 Elo)।"
                Difficulty.EXPERT -> "अधिकतम गहराई AI (~2050 Elo)। कड़ी चुनौती।"
            }
        },
        boardThemeName = {
            when (it) {
                BoardTheme.ROYAL_WALNUT_MARBLE -> "अखरोट और मार्बल"
                BoardTheme.CLASSIC_EBONY_GOLD -> "आबनूस और सोना"
                BoardTheme.NERO_CARRARA -> "नीरो और करारा"
                BoardTheme.EMERALD_MAHOGANY -> "पन्ना और महोगनी"
            }
        },
        pieceThemeName = {
            when (it) {
                PieceTheme.GOLD_OBSIDIAN -> "सोना और ओब्सीडियन"
                PieceTheme.IVORY_EBONY -> "हाथीदांत और आबनूस"
                PieceTheme.ROYAL_PLATINUM_BRONZE -> "प्लैटिनम और कांसा"
            }
        },
        cameraPresetName = {
            when (it) {
                CameraPreset.ROYAL_ANGLE -> "शाही 3D"
                CameraPreset.HIGH_OVERVIEW -> "ऊपर से"
                CameraPreset.DRAMATIC_LOW -> "सिनेमैटिक"
            }
        },
        rulesSections = listOf(
            "उद्देश्य" to "प्रतिद्वंद्वी के राजा को शह और मात दें ताकि उसके पास बचने की कोई वैध चाल न रहे।",
            "मोहरों की चाल" to "राजा 1 घर किसी भी दिशा में। रानी सीधी या तिरछी। हाथी सीधी रेखा में। ऊँट तिरछा। घोड़ा 'L' आकार में। प्यादा आगे चलता है और तिरछा मारता है।",
            "विशेष चालें" to "कैसलिंग (Castling), एन पासां (En Passant), और प्यादा पदोन्नति (रानी, हाथी, ऊँट या घोड़े में बदलाव) सभी आधिकारिक नियम उपलब्ध हैं।",
            "ड्रॉ नियम" to "स्टेलमेट, तीन बार स्थिति की पुनरावृत्ति, 50 चाल नियम, अपर्याप्त मोहरे या आपसी सहमति से ड्रॉ।",
            "3D नियंत्रण" to "मोहरे को चुनने के लिए टैप करें और हरे/सुनहरे चिन्हित घर पर टैप करें। कैमरा घुमाने के लिए बोर्ड के बाहर खींचें।"
        )
    )

    fun of(language: AppLanguage): AppStrings = if (language == AppLanguage.HINDI) HI else EN
}
