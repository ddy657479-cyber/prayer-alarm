package com.example.prayer

data class CityOption(
    val nameArabic: String,
    val countryArabic: String,
    val latitude: Double,
    val longitude: Double,
    val suggestedMethod: CalculationMethod = CalculationMethod.UMM_AL_QURA
)

data class CountryGroup(
    val nameArabic: String,
    val suggestedMethod: CalculationMethod,
    val cities: List<CityOption>
)

val OFFLINE_CITIES_CATALOG = listOf(
    // سوريا — رابطة العالم الإسلامي
    CityOption("دمشق", "سوريا", 33.5138, 36.2765, CalculationMethod.MWL),
    CityOption("حلب", "سوريا", 36.2021, 37.1343, CalculationMethod.MWL),
    CityOption("حمص", "سوريا", 34.7324, 36.7137, CalculationMethod.MWL),
    CityOption("حماة", "سوريا", 35.1318, 36.7578, CalculationMethod.MWL),
    CityOption("اللاذقية", "سوريا", 35.5317, 35.7918, CalculationMethod.MWL),
    CityOption("طرطوس", "سوريا", 34.8959, 35.8867, CalculationMethod.MWL),
    CityOption("إدلب", "سوريا", 35.9306, 36.6339, CalculationMethod.MWL),
    CityOption("درعا", "سوريا", 32.6189, 36.1021, CalculationMethod.MWL),
    CityOption("دير الزور", "سوريا", 35.3359, 40.1408, CalculationMethod.MWL),
    CityOption("الحسكة", "سوريا", 36.5072, 40.7485, CalculationMethod.MWL),
    CityOption("الرقة", "سوريا", 35.9594, 39.0094, CalculationMethod.MWL),
    CityOption("السويداء", "سوريا", 32.7089, 36.5695, CalculationMethod.MWL),
    CityOption("القامشلي", "سوريا", 37.0522, 41.2314, CalculationMethod.MWL),

    // السعودية — أم القرى
    CityOption("مكة المكرمة", "السعودية", 21.4225, 39.8262, CalculationMethod.UMM_AL_QURA),
    CityOption("المدينة المنورة", "السعودية", 24.4672, 39.6112, CalculationMethod.UMM_AL_QURA),
    CityOption("الرياض", "السعودية", 24.7136, 46.6753, CalculationMethod.UMM_AL_QURA),
    CityOption("جدة", "السعودية", 21.4858, 39.1925, CalculationMethod.UMM_AL_QURA),
    CityOption("الدمام", "السعودية", 26.4207, 50.0888, CalculationMethod.UMM_AL_QURA),
    CityOption("الخبر", "السعودية", 26.2172, 50.1971, CalculationMethod.UMM_AL_QURA),
    CityOption("الطائف", "السعودية", 21.2703, 40.4158, CalculationMethod.UMM_AL_QURA),
    CityOption("أبها", "السعودية", 18.2164, 42.5053, CalculationMethod.UMM_AL_QURA),
    CityOption("تبوك", "السعودية", 28.3835, 36.5662, CalculationMethod.UMM_AL_QURA),
    CityOption("بريدة", "السعودية", 26.3260, 43.9750, CalculationMethod.UMM_AL_QURA),
    CityOption("حائل", "السعودية", 27.5114, 41.7208, CalculationMethod.UMM_AL_QURA),
    CityOption("جازان", "السعودية", 16.8892, 42.5511, CalculationMethod.UMM_AL_QURA),
    CityOption("نجران", "السعودية", 17.4933, 44.1277, CalculationMethod.UMM_AL_QURA),

    // مصر — الهيئة المصرية العامة للمساحة
    CityOption("القاهرة", "مصر", 30.0444, 31.2357, CalculationMethod.EGYPT),
    CityOption("الإسكندرية", "مصر", 31.2001, 29.9187, CalculationMethod.EGYPT),
    CityOption("الجيزة", "مصر", 30.0131, 31.2089, CalculationMethod.EGYPT),
    CityOption("المنصورة", "مصر", 31.0409, 31.3785, CalculationMethod.EGYPT),
    CityOption("طنطا", "مصر", 30.7865, 31.0004, CalculationMethod.EGYPT),
    CityOption("الزقازيق", "مصر", 30.5877, 31.5020, CalculationMethod.EGYPT),
    CityOption("أسيوط", "مصر", 27.1809, 31.1837, CalculationMethod.EGYPT),
    CityOption("الأقصر", "مصر", 25.6872, 32.6396, CalculationMethod.EGYPT),
    CityOption("أسوان", "مصر", 24.0889, 32.8998, CalculationMethod.EGYPT),
    CityOption("بورسعيد", "مصر", 31.2653, 32.3019, CalculationMethod.EGYPT),
    CityOption("السويس", "مصر", 29.9668, 32.5498, CalculationMethod.EGYPT),
    CityOption("الإسماعيلية", "مصر", 30.5965, 32.2715, CalculationMethod.EGYPT),

    // الأردن — رابطة العالم الإسلامي
    CityOption("عمّان", "الأردن", 31.9454, 35.9284, CalculationMethod.MWL),
    CityOption("إربد", "الأردن", 32.5556, 35.8500, CalculationMethod.MWL),
    CityOption("الزرقاء", "الأردن", 32.0728, 36.0880, CalculationMethod.MWL),
    CityOption("العقبة", "الأردن", 29.5321, 35.0063, CalculationMethod.MWL),
    CityOption("السلط", "الأردن", 32.0392, 35.7272, CalculationMethod.MWL),
    CityOption("الكرك", "الأردن", 31.1853, 35.7048, CalculationMethod.MWL),

    // الإمارات — أم القرى
    CityOption("دبي", "الإمارات", 25.2048, 55.2708, CalculationMethod.UMM_AL_QURA),
    CityOption("أبوظبي", "الإمارات", 24.4539, 54.3773, CalculationMethod.UMM_AL_QURA),
    CityOption("الشارقة", "الإمارات", 25.3463, 55.4209, CalculationMethod.UMM_AL_QURA),
    CityOption("عجمان", "الإمارات", 25.4052, 55.5136, CalculationMethod.UMM_AL_QURA),
    CityOption("العين", "الإمارات", 24.2075, 55.7447, CalculationMethod.UMM_AL_QURA),
    CityOption("رأس الخيمة", "الإمارات", 25.7895, 55.9432, CalculationMethod.UMM_AL_QURA),
    CityOption("الفجيرة", "الإمارات", 25.1288, 56.3265, CalculationMethod.UMM_AL_QURA),

    // فلسطين — رابطة العالم الإسلامي
    CityOption("القدس", "فلسطين", 31.7683, 35.2137, CalculationMethod.MWL),
    CityOption("غزة", "فلسطين", 31.5017, 34.4668, CalculationMethod.MWL),
    CityOption("رام الله", "فلسطين", 31.9038, 35.2034, CalculationMethod.MWL),
    CityOption("نابلس", "فلسطين", 32.2211, 35.2544, CalculationMethod.MWL),
    CityOption("الخليل", "فلسطين", 31.5326, 35.0998, CalculationMethod.MWL),

    // العراق — رابطة العالم الإسلامي
    CityOption("بغداد", "العراق", 33.3152, 44.3661, CalculationMethod.MWL),
    CityOption("البصرة", "العراق", 30.5085, 47.7804, CalculationMethod.MWL),
    CityOption("الموصل", "العراق", 36.3350, 43.1189, CalculationMethod.MWL),
    CityOption("أربيل", "العراق", 36.1911, 44.0092, CalculationMethod.MWL),
    CityOption("النجف", "العراق", 31.9996, 44.3148, CalculationMethod.MWL),
    CityOption("كربلاء", "العراق", 32.6160, 44.0249, CalculationMethod.MWL),

    // لبنان — رابطة العالم الإسلامي
    CityOption("بيروت", "لبنان", 33.8938, 35.5018, CalculationMethod.MWL),
    CityOption("طرابلس", "لبنان", 34.4367, 35.8497, CalculationMethod.MWL),
    CityOption("صيدا", "لبنان", 33.5571, 35.3729, CalculationMethod.MWL),
    CityOption("صور", "لبنان", 33.2704, 35.2038, CalculationMethod.MWL),

    // الخليج واليمن — أم القرى
    CityOption("الكويت", "الكويت", 29.3759, 47.9774, CalculationMethod.UMM_AL_QURA),
    CityOption("الجهراء", "الكويت", 29.3375, 47.6581, CalculationMethod.UMM_AL_QURA),
    CityOption("الدوحة", "قطر", 25.2854, 51.5310, CalculationMethod.UMM_AL_QURA),
    CityOption("الخور", "قطر", 25.6804, 51.4969, CalculationMethod.UMM_AL_QURA),
    CityOption("المنامة", "البحرين", 26.2285, 50.5860, CalculationMethod.UMM_AL_QURA),
    CityOption("المحرق", "البحرين", 26.2572, 50.6119, CalculationMethod.UMM_AL_QURA),
    CityOption("مسقط", "عُمان", 23.5880, 58.3829, CalculationMethod.UMM_AL_QURA),
    CityOption("صلالة", "عُمان", 17.0151, 54.0924, CalculationMethod.UMM_AL_QURA),
    CityOption("صنعاء", "اليمن", 15.3694, 44.1910, CalculationMethod.UMM_AL_QURA),
    CityOption("عدن", "اليمن", 12.7855, 45.0187, CalculationMethod.UMM_AL_QURA),
    CityOption("تعز", "اليمن", 13.5789, 44.0219, CalculationMethod.UMM_AL_QURA),

    // شمال أفريقيا والسودان
    CityOption("الخرطوم", "السودان", 15.5007, 32.5599, CalculationMethod.EGYPT),
    CityOption("أم درمان", "السودان", 15.6445, 32.4777, CalculationMethod.EGYPT),
    CityOption("بورتسودان", "السودان", 19.6158, 37.2164, CalculationMethod.EGYPT),
    CityOption("طرابلس", "ليبيا", 32.8872, 13.1913, CalculationMethod.EGYPT),
    CityOption("بنغازي", "ليبيا", 32.1194, 20.0868, CalculationMethod.EGYPT),
    CityOption("تونس", "تونس", 36.8065, 10.1815, CalculationMethod.MWL),
    CityOption("صفاقس", "تونس", 34.7406, 10.7603, CalculationMethod.MWL),
    CityOption("الجزائر", "الجزائر", 36.7538, 3.0588, CalculationMethod.MWL),
    CityOption("وهران", "الجزائر", 35.6977, -0.6308, CalculationMethod.MWL),
    CityOption("قسنطينة", "الجزائر", 36.3650, 6.6147, CalculationMethod.MWL),
    CityOption("الرباط", "المغرب", 34.0209, -6.8416, CalculationMethod.MWL),
    CityOption("الدار البيضاء", "المغرب", 33.5731, -7.5898, CalculationMethod.MWL),
    CityOption("فاس", "المغرب", 34.0181, -5.0078, CalculationMethod.MWL),
    CityOption("مراكش", "المغرب", 31.6295, -7.9811, CalculationMethod.MWL),
    CityOption("نواكشوط", "موريتانيا", 18.0735, -15.9582, CalculationMethod.MWL),

    // دول عالمية أخرى
    CityOption("إسطنبول", "تركيا", 41.0082, 28.9784, CalculationMethod.MWL),
    CityOption("أنقرة", "تركيا", 39.9334, 32.8597, CalculationMethod.MWL),
    CityOption("لندن", "بريطانيا", 51.5072, -0.1276, CalculationMethod.MWL),
    CityOption("باريس", "فرنسا", 48.8566, 2.3522, CalculationMethod.MWL),
    CityOption("برلين", "ألمانيا", 52.5200, 13.4050, CalculationMethod.MWL),
    CityOption("نيويورك", "أمريكا", 40.7128, -74.0060, CalculationMethod.ISNA),
    CityOption("كوالالمبور", "ماليزيا", 3.1390, 101.6869, CalculationMethod.MWL),
    CityOption("جاكرتا", "إندونيسيا", -6.2088, 106.8456, CalculationMethod.MWL)
)

val OFFLINE_COUNTRIES_GROUPED: List<CountryGroup> = OFFLINE_CITIES_CATALOG
    .groupBy { it.countryArabic }
    .map { (country, cities) ->
        CountryGroup(
            nameArabic = country,
            suggestedMethod = cities.first().suggestedMethod,
            cities = cities
        )
    }

/**
 * Normalizes Arabic hamzas, diacritics, and taa marbuta for reliable offline search.
 */
fun String.normalizeArabicSearch(): String {
    return this.trim()
        .replace(Regex("[\u064B-\u065F\u0670]"), "") // diacritics + shadda
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')
        .lowercase()
}
