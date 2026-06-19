package com.nigehban.nigehban.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection

enum class AppLanguage(val code: String, val displayName: String, val layoutDirection: LayoutDirection) {
    ENGLISH("en", "English", LayoutDirection.Ltr),
    URDU("ur", "اردو", LayoutDirection.Rtl),
    SINDHI("sd", "سنڌي", LayoutDirection.Rtl)
}

object LanguageManager {
    private const val PREFS_NAME = "LanguagePrefs"
    private const val KEY_LANG = "selectedLanguage"
    private lateinit var prefs: SharedPreferences

    var currentLanguage by mutableStateOf(AppLanguage.ENGLISH)
        private set

    fun initialize(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedLang = prefs.getString(KEY_LANG, AppLanguage.ENGLISH.name) ?: AppLanguage.ENGLISH.name
        currentLanguage = try {
            AppLanguage.valueOf(savedLang)
        } catch (e: Exception) {
            AppLanguage.ENGLISH
        }
    }

    fun updateLanguage(language: AppLanguage) {
        currentLanguage = language
        prefs.edit().putString(KEY_LANG, language.name).apply()
    }

    // Returns font family depending on the language script
    fun getFontFamily(): FontFamily {
        return FontFamily.Default // In standard setups, system fallback matches Arabic/Urdu/Sindhi.
    }
}

object Loc {
    fun getString(key: LocKey): String {
        return translations[key]?.get(LanguageManager.currentLanguage) ?: "MISSING_KEY"
    }
}

enum class LocKey {
    APP_NAME,
    WELCOME_TITLE,
    WELCOME_DESC,
    GET_STARTED,
    OR_CONTINUE_WITH,
    EMAIL,
    PHONE,
    CNIC,
    PASSWORD,
    LOGIN,
    REGISTER,
    VERIFY_BUTTON,
    BACK,
    SOS_BUTTON,
    SOS_DESC,
    FAKE_CALL,
    ACTIVE_COMPLAINTS,
    SAFETY_STATUS,
    SECURE,
    SOS_ACTIVE,
    RESOURCE_CENTER_TITLE,
    RESOURCE_CENTER_DESC,
    FAMILY_HUB_TITLE,
    FAMILY_HUB_DESC,
    INCIDENT_HUB_TITLE,
    INCIDENT_HUB_DESC,
    LOCATION_SHARED,
    ARE_YOU_SAFE,
    YES_SAFE,
    STILL_NEED_HELP,
    NEARBY_HELP_TITLE,
    NEARBY_SCAN_DESC,
    BROADCAST_URGENT,
    RESPOND_BUTTON,
    CHAT_ASSISTANT_TITLE,
    EMERGENCY_MODE,
    ACTIVE_WATCH,
    WRITE_MESSAGE,
    SEARCH_PLACEHOLDER,
    EMERGENCY_DIRECTORY,
    ZERO_FIR_TITLE,
    ZERO_FIR_DESC,
    LEGAL_AID_TITLE,
    ROUTE_SAFETY_TITLE,
    SAFE_ROUTE_TAG,
    CAUTION_TAG
}

private val translations = mapOf(
    LocKey.APP_NAME to mapOf(
        AppLanguage.ENGLISH to "NEGAHBAN",
        AppLanguage.URDU to "نگہبان",
        AppLanguage.SINDHI to "نگهبان"
    ),
    LocKey.WELCOME_TITLE to mapOf(
        AppLanguage.ENGLISH to "Your Guardian in Seconds",
        AppLanguage.URDU to "سیکنڈوں میں آپ کا محافظ",
        AppLanguage.SINDHI to "سيڪنڊن ۾ توهان جو محافظ"
    ),
    LocKey.WELCOME_DESC to mapOf(
        AppLanguage.ENGLISH to "Secure your community and personal safety with real-time incident reporting and verification.",
        AppLanguage.URDU to "ریئل ٹائم واقعہ کی رپورٹنگ اور تصدیق کے ساتھ اپنی کمیونٹی اور ذاتی حفاظت کو محفوظ بنائیں۔",
        AppLanguage.SINDHI to "ريئل ٽائيم واقعي جي رپورٽنگ ۽ تصديق سان پنهنجي ڪميونٽي ۽ ذاتي حفاظت کي محفوظ بڻايو."
    ),
    LocKey.GET_STARTED to mapOf(
        AppLanguage.ENGLISH to "Get Started Securely",
        AppLanguage.URDU to "حفاظت سے شروع کریں",
        AppLanguage.SINDHI to "حفاظت سان شروع ڪريو"
    ),
    LocKey.OR_CONTINUE_WITH to mapOf(
        AppLanguage.ENGLISH to "or continue with",
        AppLanguage.URDU to "یا جاری رکھیں",
        AppLanguage.SINDHI to "يا جاري رکو"
    ),
    LocKey.EMAIL to mapOf(
        AppLanguage.ENGLISH to "Email Address",
        AppLanguage.URDU to "ای میل پتہ",
        AppLanguage.SINDHI to "اي ميل پتو"
    ),
    LocKey.PHONE to mapOf(
        AppLanguage.ENGLISH to "Phone Number",
        AppLanguage.URDU to "فون نمبر",
        AppLanguage.SINDHI to "فون نمبر"
    ),
    LocKey.CNIC to mapOf(
        AppLanguage.ENGLISH to "CNIC Number",
        AppLanguage.URDU to "شناختی کارڈ نمبر",
        AppLanguage.SINDHI to "شناهتي ڪارڊ نمبر"
    ),
    LocKey.PASSWORD to mapOf(
        AppLanguage.ENGLISH to "Account Password",
        AppLanguage.URDU to "اکاؤنٹ کا پاس ورڈ",
        AppLanguage.SINDHI to "ادائونٽ پاسورڊ"
    ),
    LocKey.LOGIN to mapOf(
        AppLanguage.ENGLISH to "Sign In",
        AppLanguage.URDU to "لاگ ان",
        AppLanguage.SINDHI to "لاگ ان"
    ),
    LocKey.REGISTER to mapOf(
        AppLanguage.ENGLISH to "Sign Up",
        AppLanguage.URDU to "رجسٹر کریں",
        AppLanguage.SINDHI to "رجسٽر ڪريو"
    ),
    LocKey.VERIFY_BUTTON to mapOf(
        AppLanguage.ENGLISH to "Verify & Access App",
        AppLanguage.URDU to "تصدیق کریں اور ایپ کھولیں",
        AppLanguage.SINDHI to "تصديق ڪريو ۽ ايپ کوليو"
    ),
    LocKey.BACK to mapOf(
        AppLanguage.ENGLISH to "Back",
        AppLanguage.URDU to "واپس",
        AppLanguage.SINDHI to "واپس"
    ),
    LocKey.SOS_BUTTON to mapOf(
        AppLanguage.ENGLISH to "SOS",
        AppLanguage.URDU to "ایس او ایس",
        AppLanguage.SINDHI to "ايس او ايس"
    ),
    LocKey.SOS_DESC to mapOf(
        AppLanguage.ENGLISH to "Long press the SOS button for 3 seconds to alert emergency contacts.",
        AppLanguage.URDU to "ایمرجنسی رابطوں کو متنبہ کرنے کے لئے 3 سینڈ تک SOS بٹن دبائے رکھیں۔",
        AppLanguage.SINDHI to "ايمرجنسي رابطن کي خبردار ڪرڻ لاءِ 3 سيڪنڊن تائين SOS بٽڻ کي دٻائي رکو."
    ),
    LocKey.FAKE_CALL to mapOf(
        AppLanguage.ENGLISH to "Simulate Fake Call",
        AppLanguage.URDU to "جعلی کال سمیلیٹر",
        AppLanguage.SINDHI to "جعلي ڪال سميليٽر"
    ),
    LocKey.ACTIVE_COMPLAINTS to mapOf(
        AppLanguage.ENGLISH to "Active Complaints",
        AppLanguage.URDU to "فعال شکایات",
        AppLanguage.SINDHI to "فعال شڪايتون"
    ),
    LocKey.SAFETY_STATUS to mapOf(
        AppLanguage.ENGLISH to "Safety Status",
        AppLanguage.URDU to "حفاظتی حیثیت",
        AppLanguage.SINDHI to "حفاظتي حيثيت"
    ),
    LocKey.SECURE to mapOf(
        AppLanguage.ENGLISH to "Secure",
        AppLanguage.URDU to "محفوظ",
        AppLanguage.SINDHI to "محفوظ"
    ),
    LocKey.SOS_ACTIVE to mapOf(
        AppLanguage.ENGLISH to "SOS Active",
        AppLanguage.URDU to "ایس او ایس فعال",
        AppLanguage.SINDHI to "ايس او ايس فعال"
    ),
    LocKey.RESOURCE_CENTER_TITLE to mapOf(
        AppLanguage.ENGLISH to "Resource & Law Center",
        AppLanguage.URDU to "ریسورس اور قانون مرکز",
        AppLanguage.SINDHI to "ريسورس ۽ قانون مرڪز"
    ),
    LocKey.RESOURCE_CENTER_DESC to mapOf(
        AppLanguage.ENGLISH to "Know your legal rights and find local safe havens.",
        AppLanguage.URDU to "اپنے قانونی حقوق جانیں اور مقامی محفوظ پناہ گاہیں تلاش کریں۔",
        AppLanguage.SINDHI to "پنهنجا قانوني حق ڄاڻو ۽ مقامي محفوظ پناهگاهون ڳوليو."
    ),
    LocKey.FAMILY_HUB_TITLE to mapOf(
        AppLanguage.ENGLISH to "Family Hub",
        AppLanguage.URDU to "فیملی ہب",
        AppLanguage.SINDHI to "فيميل هب"
    ),
    LocKey.FAMILY_HUB_DESC to mapOf(
        AppLanguage.ENGLISH to "Sync locations with loved ones.",
        AppLanguage.URDU to "اپنوں کے ساتھ لوکیشن ہم آہنگ کریں۔",
        AppLanguage.SINDHI to "پنهنجن سان لوڪيشن هم آهنگ ڪريو."
    ),
    LocKey.INCIDENT_HUB_TITLE to mapOf(
        AppLanguage.ENGLISH to "Incident Hub",
        AppLanguage.URDU to "واقعہ ہب",
        AppLanguage.SINDHI to "واقعو هب"
    ),
    LocKey.INCIDENT_HUB_DESC to mapOf(
        AppLanguage.ENGLISH to "File secure complaints & logs.",
        AppLanguage.URDU to "محفوظ شکایات اور لاگز درج کریں۔",
        AppLanguage.SINDHI to "محفوظ شڪايتون ۽ لاگس داخل ڪريو."
    ),
    LocKey.LOCATION_SHARED to mapOf(
        AppLanguage.ENGLISH to "Your location is being shared with 3 emergency contacts.",
        AppLanguage.URDU to "آپ کی لوکیشن 3 ہنگامی رابطوں کے ساتھ شیئر کی جا رہی ہے۔",
        AppLanguage.SINDHI to "توهان جي لوڪيشن 3 هنگامي رابطن سان شيئر ڪئي پئي وڃي."
    ),
    LocKey.ARE_YOU_SAFE to mapOf(
        AppLanguage.ENGLISH to "Are you safe?",
        AppLanguage.URDU to "کیا آپ محفوظ ہیں؟",
        AppLanguage.SINDHI to "ڇا توهان محفوظ آهيو؟"
    ),
    LocKey.YES_SAFE to mapOf(
        AppLanguage.ENGLISH to "Yes, I am Safe",
        AppLanguage.URDU to "جی ہاں، میں محفوظ ہوں",
        AppLanguage.SINDHI to "جي ها، آئون محفوظ آهيان"
    ),
    LocKey.STILL_NEED_HELP to mapOf(
        AppLanguage.ENGLISH to "Still need help",
        AppLanguage.URDU to "ابھی بھی مدد کی ضرورت ہے",
        AppLanguage.SINDHI to "اڃا به مدد جي ضرورت آهي"
    ),
    LocKey.NEARBY_HELP_TITLE to mapOf(
        AppLanguage.ENGLISH to "Nearby Help",
        AppLanguage.URDU to "قریبی مدد",
        AppLanguage.SINDHI to "قريبي مدد"
    ),
    LocKey.NEARBY_SCAN_DESC to mapOf(
        AppLanguage.ENGLISH to "Scanning volunteers and active safety emergencies in a 5km radius.",
        AppLanguage.URDU to "5 کلومیٹر کے دائرے میں رضاکاروں اور فعال حفاظتی ہنگامی حالات کو اسکین کیا جا رہا ہے۔",
        AppLanguage.SINDHI to "5 ڪلوميٽر جي دائري ۾ رضاڪارن ۽ سرگرم هنگامي حالتن کي اسڪين ڪيو پيو وڃي."
    ),
    LocKey.BROADCAST_URGENT to mapOf(
        AppLanguage.ENGLISH to "BROADCAST URGENT HELP REQUEST",
        AppLanguage.URDU to "فوری مدد کی درخواست نشر کریں",
        AppLanguage.SINDHI to "فوري مدد جي درخواست نشر ڪريو"
    ),
    LocKey.RESPOND_BUTTON to mapOf(
        AppLanguage.ENGLISH to "Respond",
        AppLanguage.URDU to "مدد کریں",
        AppLanguage.SINDHI to "مدد ڪريو"
    ),
    LocKey.CHAT_ASSISTANT_TITLE to mapOf(
        AppLanguage.ENGLISH to "AI Assistant Chat",
        AppLanguage.URDU to "اے آئی اسسٹنٹ چیٹ",
        AppLanguage.SINDHI to "اي آءِ اسسٽنٽ چيٽ"
    ),
    LocKey.EMERGENCY_MODE to mapOf(
        AppLanguage.ENGLISH to "Emergency Mode",
        AppLanguage.URDU to "ہنگامی موڈ",
        AppLanguage.SINDHI to "هنگامي موڊ"
    ),
    LocKey.ACTIVE_WATCH to mapOf(
        AppLanguage.ENGLISH to "Active Watch Enabled",
        AppLanguage.URDU to "فعال نگرانی شروع",
        AppLanguage.SINDHI to "سرگرم نگراني شروع"
    ),
    LocKey.WRITE_MESSAGE to mapOf(
        AppLanguage.ENGLISH to "Ask assistance or check-in...",
        AppLanguage.URDU to "مدد یا چیک ان کے لیے لکھیں...",
        AppLanguage.SINDHI to "مدد يا چيڪ ان لاءِ لکو..."
    ),
    LocKey.SEARCH_PLACEHOLDER to mapOf(
        AppLanguage.ENGLISH to "Search...",
        AppLanguage.URDU to "تلاش کریں...",
        AppLanguage.SINDHI to "ڳوليو..."
    ),
    LocKey.EMERGENCY_DIRECTORY to mapOf(
        AppLanguage.ENGLISH to "Emergency Directory",
        AppLanguage.URDU to "ہنگامی ڈائریکٹری",
        AppLanguage.SINDHI to "هنگامي ڊائريڪٽري"
    ),
    LocKey.ZERO_FIR_TITLE to mapOf(
        AppLanguage.ENGLISH to "Right to Zero FIR",
        AppLanguage.URDU to "زیرو ایف آئی آر کا حق",
        AppLanguage.SINDHI to "زيرو ايف آءِ آر جو حق"
    ),
    LocKey.ZERO_FIR_DESC to mapOf(
        AppLanguage.ENGLISH to "A Zero FIR can be filed in any police station, regardless of where the incident occurred.",
        AppLanguage.URDU to "ایک زیرو ایف آئی آر کسی بھی تھانے میں درج کی جا سکتی ہے، قطع نظر اس کے کہ واقعہ کہاں پیش آیا۔",
        AppLanguage.SINDHI to "هڪ زيرو ايف آءِ آر ڪنهن به ٿاڻي ۾ داخل ڪري سگهجي ٿي، قطع نظر ان جي ته واقعو ڪٿي پيش آيو."
    ),
    LocKey.LEGAL_AID_TITLE to mapOf(
        AppLanguage.ENGLISH to "Right to Free Legal Aid",
        AppLanguage.URDU to "مفت قانونی امداد کا حق",
        AppLanguage.SINDHI to "مفت قانوني امداد جو حق"
    ),
    LocKey.ROUTE_SAFETY_TITLE to mapOf(
        AppLanguage.ENGLISH to "Route Insights",
        AppLanguage.URDU to "راستے کی تفصیلات",
        AppLanguage.SINDHI to "رستي جي تفصيل"
    ),
    LocKey.SAFE_ROUTE_TAG to mapOf(
        AppLanguage.ENGLISH to "SAFE ROUTE",
        AppLanguage.URDU to "محفوظ راستہ",
        AppLanguage.SINDHI to "محفوظ رستو"
    ),
    LocKey.CAUTION_TAG to mapOf(
        AppLanguage.ENGLISH to "CAUTION HIGH RISK",
        AppLanguage.URDU to "احتیاط کا راستہ",
        AppLanguage.SINDHI to "احتياط جو رستو"
    )
)
