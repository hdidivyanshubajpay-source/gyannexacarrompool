package com.example.data

import com.example.model.AppLanguage
import com.example.model.BotDifficulty
import com.example.model.RuleStyle

class GameStrings(private val lang: AppLanguage) {
    private fun pick(hi: String, en: String) = if (lang == AppLanguage.HINDI) hi else en

    val appTitle = "GyanNexa Carrom Pool"
    val navHome get() = pick("होम", "Home")
    val navFriends get() = pick("दोस्त", "Friends")
    val navEquipment get() = pick("उपकरण", "Equipment")
    val navEvents get() = pick("इवेंट्स", "Events")
    val navShop get() = pick("शॉप", "Shop")

    val freeRewards get() = pick("मुफ़्त इनाम", "Free Rewards")
    val collectNow get() = pick("अभी लें!", "Collect Now!")
    val luckyShot get() = pick("लकी शॉट", "Lucky Shot")
    val leaderboards get() = pick("लीडरबोर्ड", "Leaderboards")
    val endsIn get() = pick("Ends in: 2d 22h 15m", "Ends in: 2d 22h 15m")

    val playDiscPool get() = "Play\nDisc Pool"
    val playCarrom get() = "Play\nCarrom"
    val playFreestyle get() = "Play\nFreestyle"
    val chestSlot get() = "Chest\nSlot"

    fun ruleName(rule: RuleStyle) = when (rule) {
        RuleStyle.DISC_POOL -> pick("डिस्क पूल", "Disc Pool")
        RuleStyle.CARROM -> pick("कैरम", "Carrom")
        RuleStyle.FREESTYLE -> pick("फ़्रीस्टाइल", "Freestyle")
    }

    fun ruleShortDesc(rule: RuleStyle) = when (rule) {
        RuleStyle.DISC_POOL -> pick("अपनी 9 गोटियाँ पहले पॉकेट करें (रानी नहीं)", "Pocket all 9 of your discs first")
        RuleStyle.CARROM -> pick("आपकी गोटियाँ + रानी कवर नियम", "Your discs + cover the Queen")
        RuleStyle.FREESTYLE -> pick("सफ़ेद 20 • काली 10 • रानी 50", "White 20 • Black 10 • Queen 50")
    }

    fun diffName(diff: BotDifficulty) = when (diff) {
        BotDifficulty.EASY -> pick("आसान", "Easy")
        BotDifficulty.MEDIUM -> pick("मध्यम", "Medium")
        BotDifficulty.HARD -> pick("कठिन", "Hard")
    }

    val playerYou get() = pick("आप", "You")
    val playerOne get() = pick("खिलाड़ी 1", "Player 1")
    val playerTwo get() = pick("खिलाड़ी 2", "Player 2")
    val playerBot get() = "GyanNexa AI"
    val practiceLabel get() = pick("अभ्यास", "Practice")

    val yourTurn get() = pick("आपकी बारी!", "Your Turn!")
    val botThinking get() = pick("AI निशाना लगा रहा है...", "AI is aiming...")
    val p1Turn get() = pick("खिलाड़ी 1 की बारी", "Player 1's Turn")
    val p2Turn get() = pick("खिलाड़ी 2 की बारी", "Player 2's Turn")
    val slideStrikerHint get() = pick("स्ट्राइकर खिसकाएँ और पीछे खींचकर मारें", "Slide striker, then pull back to shoot")
    val blockedHint get() = pick("गोटी रास्ते में है — स्ट्राइकर खिसकाएँ", "Coin blocking baseline — slide striker")
    val cancelHint get() = pick("रद्द करने के लिए बीच में छोड़ें", "Release inside ring to cancel")
    val coverQueenHint get() = pick("रानी को कवर करें! एक गोटी पॉकेट करें", "Cover the Queen! Pocket a coin")

    val queenCaptured get() = pick("रानी!", "Queen!")
    val foulLabel get() = pick("फ़ाउल!", "Foul!")
    val queenCovered get() = pick("रानी कवर!", "Covered!")
    val queenReturned get() = pick("रानी वापस!", "Returned!")
    val bonusTurn get() = pick("बोनस बारी!", "Bonus Turn!")
    val coinsLeft get() = pick("बाक़ी", "Left")
    val shotsLabel get() = pick("शॉट", "Shots")

    val pauseTitle get() = pick("गेम रुका है", "Game Paused")
    val resume get() = pick("जारी रखें", "Resume")
    val restart get() = pick("नया मैच", "Restart")
    val rules get() = pick("नियम देखें", "Rules")
    val exitToLobby get() = pick("होम जाएँ", "Back to Lobby")

    val victoryTitle get() = pick("शानदार जीत! 2x इनाम!", "Victory! 2x Reward!")
    val defeatTitle get() = pick("अगली बार जीतें!", "Better Luck!")
    val p1WinsTitle get() = pick("खिलाड़ी 1 जीता!", "Player 1 Wins!")
    val p2WinsTitle get() = pick("खिलाड़ी 2 जीता!", "Player 2 Wins!")
    val drawTitle get() = pick("मैच बराबरी पर!", "It's a Draw!")
    val practiceDoneTitle get() = pick("बोर्ड साफ़!", "Board Cleared!")
    val rewardEarned get() = pick("इनाम सिक्के", "Reward Coins")
    val playAgain get() = pick("फिर से खेलें", "Play Again")

    val strikersTitle get() = pick("स्ट्राइकर उपकरण", "Equipment & Strikers")
    val strikersSub get() = pick("नए ताक़तवर स्ट्राइकर अनलॉक करें", "Unlock and equip custom strikers")
    val powerStat get() = pick("ताक़त", "Force")
    val aimStat get() = pick("निशाना", "Aim")
    val timeStat get() = pick("समय", "Time")
    val equipped get() = pick("चुना हुआ", "Equipped")
    val equip get() = pick("चुनें", "Equip")

    val statsTitle get() = pick("आपके आँकड़े", "Your Statistics")
    val matchesPlayed get() = pick("कुल मैच", "Matches")
    val matchesWon get() = pick("जीते", "Wins")
    val winRate get() = pick("जीत दर", "Win Rate")
    val coinsPocketed get() = pick("पॉकेट", "Pocketed")
    val queensWon get() = pick("रानियाँ", "Queens")
    val bestStreak get() = pick("स्ट्रीक", "Streak")

    val settingsTitle get() = pick("सेटिंग्स", "Settings")
    val soundLabel get() = pick("लकड़ी की आवाज़", "Sound Effects")
    val hapticsLabel get() = pick("वाइब्रेशन फ़ीडबैक", "Haptic Feedback")
    val aimGuideLabel get() = pick("निशाना गाइड लाइन", "Aim Guide Line")
    val languageLabel get() = pick("भाषा / Language", "Language / भाषा")

    val rulesTitle get() = pick("GyanNexa Carrom Pool नियम", "GyanNexa Carrom Pool Rules")
    val rulesBodyDiscPool get() = pick(
        "• Disc Pool: खिलाड़ी 1 की सफ़ेद और खिलाड़ी 2/AI की काली गोटियाँ होती हैं।\n• कोई रानी नियम नहीं — पहले अपनी सभी 9 गोटियाँ पॉकेट करने वाला जीतता है!\n• विजेता को एंट्री फ़ीस का डबल (2x) कॉइन इनाम मिलता है।",
        "• Disc Pool: Player 1 plays White discs; Player 2 / AI plays Black discs.\n• No Queen required — first to pocket all 9 of their discs wins!\n• Winner takes DOUBLE (2x) the table entry fee in coins."
    )
    val rulesBodyFreestyle get() = pick(
        "• Freestyle: कोई भी गोटी पॉकेट करें — सफ़ेद 20 अंक, काली 10 अंक, और रानी 50 अंक।\n• रानी को पक्का करने के लिए अगली ही बारी में एक गोटी पॉकेट करें।\n• पहले 160 अंक या बोर्ड साफ़ होने पर ज़्यादा अंक वाला जीतता है (2x कॉइन इनाम!)।",
        "• Freestyle: Pocket any coin — White 20 pts, Black 10 pts, and Queen 50 pts.\n• After pocketing the Queen, pocket one more coin immediately to cover it.\n• First to 160 points or highest score wins 2x table coins!"
    )
    val rulesBodyClassic get() = pick(
        "• Carrom: खिलाड़ी 1 की सफ़ेद गोटियाँ और खिलाड़ी 2/AI की काली गोटियाँ होती हैं।\n• रानी जीतने के लिए आपको अपनी एक गोटी से उसे कवर करना ज़रूरी है।\n• अपनी सभी 9 गोटियाँ पहले पॉकेट करने वाला विजेता बनता है (2x कॉइन इनाम!)।",
        "• Carrom: Player 1 owns White coins; Player 2 / AI owns Black coins.\n• Cover the Queen by pocketing one of your own coins immediately after.\n• First to clear all 9 of their own coins wins 2x table coins!"
    )
    val gotIt get() = pick("समझ गया", "Got It")
}
