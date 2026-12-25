package com.ramagro.ai.data.seed

import com.ramagro.ai.data.local.FaqEntity
import com.ramagro.ai.data.model.*

object AgriData {
    val CROPS_NPK = listOf(
        CropNpk("wheat", "गेहूँ", "Wheat", 120.0, 60.0, 40.0),
        CropNpk("paddy", "धान", "Paddy (Rice)", 75.0, 25.0, 34.5),
        CropNpk("mustard", "सरसों", "Mustard", 80.0, 40.0, 20.0),
        CropNpk("tomato", "टमाटर", "Tomato", 100.0, 60.0, 60.0),
        CropNpk("onion", "प्याज़", "Onion", 100.0, 50.0, 50.0),
        CropNpk("bajra", "बाजरा", "Bajra", 60.0, 30.0, 20.0),
        CropNpk("cotton", "कपास", "Cotton", 90.0, 45.0, 45.0),
        CropNpk("chana", "चना", "Gram (Chana)", 20.0, 40.0, 20.0)
    )

    val AREA_UNITS = listOf(
        AreaUnit("acre", "एकड़", 1.0),
        AreaUnit("hectare", "हेक्टेयर", 2.471),
        AreaUnit("bigha", "बीघा (राज.)", 0.625),
        AreaUnit("guntha", "गुंटा", 0.025)
    )

    val BIGHA_PRESETS = listOf(
        BighaPreset("pucca", "पक्का बीघा (राज./UP)", 2529.285),
        BighaPreset("kachha", "कच्चा बीघा (स्थानीय)", 1618.74),
        BighaPreset("up_kachha", "कच्चा बीघा (पूर्वी UP)", 843.0),
        BighaPreset("custom", "कस्टम बीघा (m²)", 2529.285)
    )

    val SEED_SPECS = mapOf(
        "गेहूँ" to SeedSpec(40.0, 25.0, 90, "पंक्ति 20–22 cm"),
        "सरसों" to SeedSpec(1.5, 220.0, 88, "पंक्ति 30 cm"),
        "बाजरा" to SeedSpec(2.0, 120.0, 85, "पंक्ति 45 cm"),
        "चना" to SeedSpec(30.0, 4.5, 88, "पंक्ति 30 cm"),
        "टमाटर" to SeedSpec(0.12, 320.0, 85, "60×45 cm"),
        "धान" to SeedSpec(10.0, 40.0, 90, "20×15 cm")
    )

    val SCAN_CROPS = listOf("गेहूँ", "सरसों", "टमाटर", "प्याज़", "धान", "बाजरा", "कपास", "चना", "अन्य / पक्का नहीं")

    // Manual State / District / Village presets when GPS is denied or unavailable
    val REGION_PRESETS = listOf(
        RegionPreset("राजस्थान", "जयपुर", "सांगानेर", 26.8226, 75.7924),
        RegionPreset("राजस्थान", "जयपुर", "चोमू", 27.1672, 75.7241),
        RegionPreset("राजस्थान", "सीकर", "सीकर मुख्यालय", 27.6094, 75.1399),
        RegionPreset("राजस्थान", "सीकर", "फ़तेहपुर", 27.9946, 74.9562),
        RegionPreset("राजस्थान", "अलवर", "अलवर मुख्यालय", 27.5530, 76.6346),
        RegionPreset("राजस्थान", "कोटा", "कोटा मुख्यालय", 25.2138, 75.8648),
        RegionPreset("राजस्थान", "जोधपुर", "जोधपुर मुख्यालय", 26.2389, 73.0243),
        RegionPreset("राजस्थान", "बीकानेर", "बीकानेर मुख्यालय", 28.0229, 73.3119),
        RegionPreset("राजस्थान", "श्रीगंगानगर", "सूरतगढ़", 29.3228, 73.8989),
        RegionPreset("राजस्थान", "नागौर", "मेड़ता सिटी", 26.6476, 74.0341),
        RegionPreset("हरियाणा", "हिसार", "हिसार मुख्यालय", 29.1492, 75.7217),
        RegionPreset("मध्य प्रदेश", "इंदौर", "इंदौर मुख्यालय", 22.7196, 75.8577),
        RegionPreset("उत्तर प्रदेश", "आगरा", "आगरा मुख्यालय", 27.1767, 78.0081)
    )

    // Official government surveillance portals — disabled-by-default API adapters (no scraping or invented endpoints)
    val GOV_ADAPTERS = listOf(
        GovAdapterStatus(
            id = "npss",
            name = "ICAR NPSS (National Pest Surveillance System)",
            enabledByDefault = false,
            statusLabelHi = "आधिकारिक पोर्टल लिंक (API स्वीकृति आवश्यक)",
            statusLabelEn = "Portal link only (API approval required)",
            detailHi = "सार्वजनिक तृतीय-पक्ष लाइव API सत्यापित नहीं है। लॉगिन बायपास या स्क्रैपिंग नहीं की जाती।",
            detailEn = "No unrestricted public third-party live API verified. Official portal linked without scraping.",
            portalUrl = "https://npss.dac.gov.in/",
            licenseNote = "Govt of India / ICAR terms apply"
        ),
        GovAdapterStatus(
            id = "bhuvan_pest",
            name = "ISRO Bhuvan Pest / Disease Surveillance",
            enabledByDefault = false,
            statusLabelHi = "आधिकारिक पोर्टल लिंक (अधिकृत एक्सेस आवश्यक)",
            statusLabelEn = "Portal link only (authorized access required)",
            detailHi = "सत्यापित सार्वजनिक API नहीं। भौगोलिक अवलोकन आधिकारिक Bhuvan पोर्टल पर देखें।",
            detailEn = "No verified unrestricted public API. View official observations directly on Bhuvan.",
            portalUrl = "https://bhuvan-app1.nrsc.gov.in/pest/pest.php",
            licenseNote = "NRSC / ISRO usage terms apply"
        ),
        GovAdapterStatus(
            id = "imd_kalp",
            name = "IMD KALP Agromet WebGIS",
            enabledByDefault = false,
            statusLabelHi = "आधिकारिक लिंक",
            statusLabelEn = "Official link",
            detailHi = "फ़सल अवस्था आधारित कृषि मौसम व कीट-रोग जोखिम सलाह।",
            detailEn = "Crop-stage agricultural weather and pest/disease risk advisories.",
            portalUrl = "https://webgis.imd.gov.in/agro/",
            licenseNote = "IMD India public advisory terms"
        ),
        GovAdapterStatus(
            id = "imd_block",
            name = "IMD District / Block Agromet Bulletins",
            enabledByDefault = false,
            statusLabelHi = "आधिकारिक बुलेटिन लिंक",
            statusLabelEn = "Official bulletin link",
            detailHi = "ज़िला व ब्लॉक स्तर के नवीनतम कृषि मौसम बुलेटिन।",
            detailEn = "Current district and block level agromet advisories.",
            portalUrl = "https://mausam.imd.gov.in/responsive/agromet_adv_ser_block_current_en.php",
            licenseNote = "IMD India public advisory terms"
        ),
        GovAdapterStatus(
            id = "rajkisan",
            name = "Rajasthan Raj Kisan Sathi",
            enabledByDefault = false,
            statusLabelHi = "आधिकारिक राज्य पोर्टल",
            statusLabelEn = "Official state portal",
            detailHi = "राजस्थान कृषि सलाह, अनुदान एवं किसान सेवाएँ।",
            detailEn = "Rajasthan agricultural advisories, subsidies, and farmer services.",
            portalUrl = "https://rajkisan.rajasthan.gov.in/",
            licenseNote = "Govt of Rajasthan terms"
        )
    )

    val MAP_GOV_LINKS = listOf(
        Triple("राजस्थान भू-नक्शा (BhuNaksha)", "Kharsa / Village Cadastral Maps", "https://bhunaksha.rajasthan.gov.in/"),
        Triple("ISRO Bhuvan 2D", "Satellite, Drainage & Land-Use", "https://bhuvan-app1.nrsc.gov.in/bhuvan2d/bhuvan/bhuvan2d.php"),
        Triple("ISRO Bhuvan Panchayat", "Rural Water & Planning Layers", "https://bhuvanpanchayat.nrsc.gov.in/"),
        Triple("SoilGrids Web Map (ISRIC)", "Coarse Global Soil Model (WMS/Viewer)", "https://maps.isric.org/soilgrids.html"),
        Triple("Copernicus Data Space", "Sentinel-2 (10m) NDVI/NDWI Source", "https://dataspace.copernicus.eu/"),
        Triple("IMD Mausamgram", "Official Village Forecast", "https://mausamgram.imd.gov.in/")
    )


    val OFFLINE_MANDI = listOf(
        MandiItem("m1", "खीरा मध्यम", "सीकर", "23 दिसंबर", 1450, 0.0, "Q"),
        MandiItem("m2", "टमाटर देसी", "सीकर", "23 दिसंबर", 800, 0.0, "Q"),
        MandiItem("m3", "गेहूँ मध्यम", "सीकर", "22 दिसंबर", 2680, 0.76, "Q"),
        MandiItem("m4", "सरसों (पीली)", "जयपुर", "23 दिसंबर", 5620, 1.42, "Q"),
        MandiItem("m5", "प्याज़ लाल", "सीकर", "23 दिसंबर", 1850, -1.15, "Q"),
        MandiItem("m6", "बाजरा देसी", "जयपुर", "23 दिसंबर", 2420, 0.45, "Q"),
        MandiItem("m7", "चना देसी", "चोमू", "22 दिसंबर", 6150, 0.92, "Q"),
        MandiItem("m8", "लहसुन", "कोटा", "23 दिसंबर", 11200, 2.1, "Q")
    )

    val OFFLINE_PRODUCTS = listOf(
        AgriProduct("p1", "insecticide", "कीटनाशक", "Clorentis (Chlorantraniliprole 18.5% SC)", "KRISHIGIRI", 460, 271, 41, 11, "6 ml / 15L"),
        AgriProduct("p2", "insecticide", "कीटनाशक", "Dinopym Insecticide (Dinotefuran 15%)", "KRISHIGIRI", 1420, 535, 62, 8, "8 g / 15L"),
        AgriProduct("p3", "organic", "जैविक", "NCS Alpha Botanical Extract", "Noble Crop Science", 680, 429, 37, 5, "30 ml / 15L"),
        AgriProduct("p4", "fertilizer", "उर्वरक/खाद", "IFFCO Nano Urea Liquid (500 ml)", "IFFCO", 240, 225, 6, 3, "50 ml / 15L"),
        AgriProduct("p5", "fertilizer", "उर्वरक/खाद", "NPK 19:19:19 पानी में घुलनशील (1 kg)", "Coromandel", 260, 195, 25, 4, "75 g / 15L"),
        AgriProduct("p6", "seeds", "बीज", "उन्नत गेहूँ बीज HD-2967 (40 kg)", "NSC प्रमाणित", 1650, 1420, 14, 2, "40 kg / एकड़"),
        AgriProduct("p7", "organic", "जैविक", "नीम तेल 10000 PPM + ट्राइकोडर्मा", "Ram Agro जैविक", 550, 360, 35, 6, "45 ml / 15L")
    )

    val OFFLINE_DEALERS = listOf(
        DealerInfo("d1", "किसान सेवा केंद्र (PACS) सीकर", "सरकारी PACS", "2.4 किमी", "98290-00101", "कृषि मंडी रोड, सीकर", 27.6094, 75.1399, listOf("यूरिया", "DAP", "बीज")),
        DealerInfo("d2", "राम एग्रो बीज व खाद भंडार", "अधिकृत विक्रेता", "3.1 किमी", "98290-00204", "सांगानेर मुख्य बाज़ार, जयपुर", 26.8226, 75.7924, listOf("NPK", "कीटनाशक", "जैविक")),
        DealerInfo("d3", "IFFCO किसान बाज़ार केंद्र", "सहकारी केंद्र", "4.8 किमी", "98290-00309", "चोमू अनाज मंडी के पास", 27.1672, 75.7241, listOf("नैनो यूरिया", "DAP", "जिंक"))
    )

    val OFFLINE_SCHEMES = listOf(
        GovtScheme("s1", "PM-KISAN सम्मान निधि", "₹6,000 / वर्ष", "छोटे व सीमांत किसानों को सीधे खाते में 3 किस्तें।", "आवेदन खुला", "https://pmkisan.gov.in"),
        GovtScheme("s2", "प्रधानमंत्री फसल बीमा योजना (PMFBY)", "फसल नुकसान कवर", "ओलावृष्टि, सूखा, बाढ़ व रोग से सुरक्षा।", "रबी पंजीयन", "https://pmfby.gov.in"),
        GovtScheme("s3", "किसान क्रेडिट कार्ड (KCC)", "4% ब्याज ऋण", "बीज, खाद व कृषि कार्य के लिए सस्ता ऋण।", "बैंक / CSC", "https://myscheme.gov.in"),
        GovtScheme("s4", "मृदा स्वास्थ्य कार्ड", "मुफ़्त मिट्टी जाँच", "खेत की मिट्टी में N-P-K की सही मात्रा जानें।", "100% मुफ़्त", "https://soilhealth.dac.gov.in"),
        GovtScheme("s5", "राज किसान साथी (राजस्थान)", "ड्रिप / तारबंदी सब्सिडी", "ऑनलाइन कृषि अनुदान पोर्टल।", "राजस्थान विशेष", "https://rajkisan.rajasthan.gov.in")
    )

    val OFFLINE_ARTICLES = listOf(
        AgriArticle("a1", "ताज़ा सलाह", "गेहूँ में पीला रतुआ से बचाव का सही समय", "3 मिनट", "ओस और 10–18°C तापमान में पीला रतुआ फैलता है; लक्षण दिखते ही प्रोपिकोनाज़ोल का हल्का छिड़काव करें।"),
        AgriArticle("a2", "मौसम समाचार", "सुबह 7–10 बजे छिड़काव सबसे असरदार", "2 मिनट", "कम हवा (<10 km/h) में दवा पत्तियों पर अच्छे से लगती है और उड़ती नहीं।"),
        AgriArticle("a3", "जैविक खेती", "घर पर नीम तेल व जीवामृत बनाएँ", "4 मिनट", "दवा खर्च 40% तक कम करने के लिए हर 15 दिन में जैविक अर्क छिड़कें।")
    )

    val SCAN_TEMPLATES: Map<String, ScanReport> = mapOf(
        "disease" to ScanReport(
            id = "tpl_disease", crop = "टमाटर / आलू", category = "disease",
            diseaseName = "अगेती झुलसा (Early Blight)", subtitle = "ऑफ़लाइन ICAR लक्षण संदर्भ — पुष्टि ज़रूरी",
            severity = "moderate",
            chemical = TreatmentOption("मैनकोज़ेब 75% WP", "कवकनाशी (Fungicide)", "40 ग्राम", "15L टंकी", "6–9 सुबह", "10 दिन"),
            organic = TreatmentOption("नीम तेल + ट्राइकोडर्मा", "जैविक उपाय", "50 ml", "15L टंकी", "शाम 5 बजे", "7 दिन"),
            tips = listOf("धब्बे वाली निचली पत्तियाँ तुरंत हटा दें।", "शाम को पत्तियों पर ऊपर से पानी न डालें।", "पौधों के बीच हवा आने-जाने की जगह रखें।"),
            createdAt = ""
        ),
        "pest" to ScanReport(
            id = "tpl_pest", crop = "सरसों / कपास", category = "pest",
            diseaseName = "माहू कीट (Aphids)", subtitle = "ऑफ़लाइन ICAR लक्षण संदर्भ — पुष्टि ज़रूरी",
            severity = "moderate",
            chemical = TreatmentOption("इमिडाक्लोप्रिड 17.8% SL", "कीटनाशक", "5 ml", "15L टंकी", "शाम 4–6 बजे", "12 दिन"),
            organic = TreatmentOption("नीम अर्क 10000 PPM", "जैविक नियंत्रण", "45 ml", "15L टंकी", "शाम 5 बजे", "7 दिन"),
            tips = listOf("पीले चिपचिपे ट्रैप लगाएँ।", "फूल अवस्था में दोपहर में स्प्रे न करें।", "अत्यधिक यूरिया से बचें।"),
            createdAt = ""
        ),
        "nutrient" to ScanReport(
            id = "tpl_nutrient", crop = "गेहूँ / धान", category = "nutrient",
            diseaseName = "नाइट्रोजन व जिंक कमी", subtitle = "ऑफ़लाइन लक्षण संदर्भ — मिट्टी जाँच कराएँ",
            severity = "low",
            chemical = TreatmentOption("नैनो यूरिया + जिंक", "पर्णीय खाद", "50 ml + 15g", "15L टंकी", "7–10 सुबह", "14 दिन"),
            organic = TreatmentOption("जीवामृत + वर्मीवॉश", "जैविक पोषण", "500 ml", "15L टंकी", "सुबह/शाम", "10 दिन"),
            tips = listOf("हल्की नमी में छिड़काव करें।", "मुफ़्त मिट्टी जाँच (Soil Health Card) कराएँ।", "संतुलित NPK मात्रा रखें।"),
            createdAt = ""
        ),
        "weed" to ScanReport(
            id = "tpl_weed", crop = "गेहूँ", category = "weed",
            diseaseName = "मंडूसी / जंगली घास", subtitle = "ऑफ़लाइन खरपतवार संदर्भ — पुष्टि ज़रूरी",
            severity = "low",
            chemical = TreatmentOption("क्लॉडिनाफॉप 15% WP", "खरपतवारनाशी", "16 ग्राम", "15L टंकी", "पहली सिंचाई बाद", "एक बार"),
            organic = TreatmentOption("निराई-गुड़ाई / मल्चिंग", "प्राकृतिक विधि", "खेत अनुसार", "1 बीघा", "सुबह", "20 दिन"),
            tips = listOf("फ्लैट फैन नोज़ल प्रयोग करें।", "गीली ज़मीन पर शाम को स्प्रे न करें।", "फसल चक्र बदलकर बुवाई करें।"),
            createdAt = ""
        )
    )

    data class CropDiseaseGuide(
        val diseaseName: String,
        val chemical: TreatmentOption,
        val organic: TreatmentOption,
        val tips: List<String>
    )

    val CROP_DISEASE_GUIDES: Map<String, CropDiseaseGuide> = mapOf(
        "गेहूँ" to CropDiseaseGuide(
            "पीला रतुआ / भूरा रतुआ (Yellow Rust)",
            TreatmentOption("प्रोपिकोनाज़ोल 25% EC", "कवकनाशी", "15 ml", "15L टंकी", "6–9 सुबह", "12 दिन"),
            TreatmentOption("नीम तेल + खट्टी छाछ", "जैविक सहायक", "50 ml", "15L टंकी", "शाम 5 बजे", "7 दिन"),
            listOf("पत्ती पर पीला पाउडर लगे तो रतुआ संभावित है — विशेषज्ञ पुष्टि करें।", "अत्यधिक यूरिया न डालें।", "12 दिन बाद खेत पुनः जाँचें।")
        ),
        "सरसों" to CropDiseaseGuide(
            "सफ़ेद रतुआ / पत्ती धब्बा (White Rust)",
            TreatmentOption("मैनकोज़ेब 75% WP", "कवकनाशी", "40 ग्राम", "15L टंकी", "6–9 सुबह", "10 दिन"),
            TreatmentOption("नीम अर्क + ट्राइकोडर्मा", "जैविक सहायक", "45 ml", "15L टंकी", "शाम 5 बजे", "7 दिन"),
            listOf("संक्रमित निचली पत्तियाँ हटा दें।", "खेत में जलभराव न होने दें।", "फूल अवस्था में दोपहर का स्प्रे टालें।")
        ),
        "प्याज़" to CropDiseaseGuide(
            "बैंगनी धब्बा (Purple Blotch)",
            TreatmentOption("मैनकोज़ेब 75% WP + स्टीकर", "कवकनाशी", "40 ग्राम", "15L टंकी", "6–9 सुबह", "10 दिन"),
            TreatmentOption("नीम तेल 10000 PPM", "जैविक सहायक", "45 ml", "15L टंकी", "शाम 5 बजे", "7 दिन"),
            listOf("पत्ती पर सफेद किनारे वाले बैंगनी धब्बे देखें।", "शाम को ऊपर से पानी न डालें।", "हवा आने-जाने के लिए उचित दूरी रखें।")
        ),
        "धान" to CropDiseaseGuide(
            "झोंका / ब्लास्ट रोग (Blast)",
            TreatmentOption("ट्राइसाइक्लाज़ोल 75% WP", "कवकनाशी", "10 ग्राम", "15L टंकी", "6–9 सुबह", "12 दिन"),
            TreatmentOption("स्यूडोमोनास / नीम अर्क", "जैविक सहायक", "50 ml", "15L टंकी", "शाम 5 बजे", "7 दिन"),
            listOf("नाव आकार के धब्बों की जाँच करें।", "नाइट्रोजन खाद एक साथ अधिक न डालें।", "खेत की मेड़ साफ रखें।")
        ),
        "बाजरा" to CropDiseaseGuide(
            "जोगिया / डाउनी मिल्ड्यू",
            TreatmentOption("मेटालैक्सिल + मैनकोज़ेब", "कवकनाशी", "35 ग्राम", "15L टंकी", "6–9 सुबह", "10 दिन"),
            TreatmentOption("नीम तेल + रोगग्रस्त पौधे हटाना", "जैविक विधि", "45 ml", "15L टंकी", "शाम", "7 दिन"),
            listOf("प्रभावित पौधों को उखाड़कर खेत से दूर नष्ट करें।", "अगले सीज़न बीजोपचार अवश्य करें।", "उचित जल निकासी रखें।")
        ),
        "चना" to CropDiseaseGuide(
            "उकठा रोग (Wilt)",
            TreatmentOption("कार्बेन्डाजिम (जड़ ड्रेन्चिंग हेतु)", "कवकनाशी", "20 ग्राम", "15L टंकी", "सुबह", "आवश्यकतानुसार"),
            TreatmentOption("ट्राइकोडर्मा विरिडी (मिट्टी/बीज)", "जैविक उपाय", "1 kg / एकड़", "खाद में मिलाकर", "बुवाई/सिंचाई", "1 बार"),
            listOf("सूखते पौधे की जड़ चीरकर कालापन देखें।", "फ़सल चक्र बदलकर बुवाई करें।", "खेत में ज़्यादा पानी जमा न रखें।")
        ),
        "कपास" to CropDiseaseGuide(
            "पत्ती मरोड़ / झुलसा",
            TreatmentOption("कॉपर ऑक्सीक्लोराइड 50% WP", "कवकनाशी", "40 ग्राम", "15L टंकी", "6–9 सुबह", "12 दिन"),
            TreatmentOption("नीम तेल + पीला स्टिकी ट्रैप", "जैविक सहायक", "50 ml", "15L टंकी", "शाम 5 बजे", "7 दिन"),
            listOf("सफेद मक्खी पर नियंत्रण रखें।", "प्रभावित पत्तियाँ हटाएँ।", "KVK विशेषज्ञ से पुष्टि करें।")
        ),
        "टमाटर" to CropDiseaseGuide(
            "अगेती झुलसा (Early Blight)",
            TreatmentOption("मैनकोज़ेब 75% WP", "कवकनाशी (Fungicide)", "40 ग्राम", "15L टंकी", "6–9 सुबह", "10 दिन"),
            TreatmentOption("नीम तेल + ट्राइकोडर्मा", "जैविक उपाय", "50 ml", "15L टंकी", "शाम 5 बजे", "7 दिन"),
            listOf("धब्बे वाली निचली पत्तियाँ तुरंत हटा दें।", "शाम को पत्तियों पर ऊपर से पानी न डालें।", "पौधों के बीच हवा की जगह रखें।")
        )
    )

    val INITIAL_REPORTS = listOf(
        ScanReport(
            id = "rep_1", crop = "टमाटर", category = "disease",
            diseaseName = "अगेती झुलसा (Early Blight)", subtitle = "ऑफ़लाइन ICAR लक्षण संदर्भ — पुष्टि ज़रूरी",
            severity = "treated", location = "सीकर, राजस्थान",
            chemical = TreatmentOption("मैनकोज़ेब 75% WP", "कवकनाशी (Fungicide)", "40 ग्राम", "15L टंकी", "6–9 सुबह", "10 दिन"),
            organic = TreatmentOption("नीम तेल + ट्राइकोडर्मा", "जैविक उपाय", "50 ml", "15L टंकी", "शाम 5 बजे", "7 दिन"),
            tips = listOf("धब्बे वाली निचली पत्तियाँ तुरंत हटा दें।", "शाम को पत्तियों पर ऊपर से पानी न डालें।", "पौधों के बीच हवा आने-जाने की जगह रखें।"),
            createdAt = "2026-12-22T09:00:00Z"
        ),
        ScanReport(
            id = "rep_2", crop = "गेहूँ", category = "disease",
            diseaseName = "पीला रतुआ (Yellow Rust)", subtitle = "नमूना संदर्भ रिपोर्ट (पुष्टि ज़रूरी)",
            severity = "moderate", location = "सांगानेर, जयपुर",
            chemical = TreatmentOption("प्रोपिकोनाज़ोल 25% EC", "कवकनाशी", "15 ml", "15L टंकी", "6–9 सुबह", "12 दिन"),
            organic = TreatmentOption("नीम तेल + खट्टी छाछ", "जैविक उपाय", "50 ml", "15L टंकी", "शाम 5 बजे", "7 दिन"),
            tips = listOf("प्रभावित हिस्से पर तुरंत छिड़काव करें", "अधिक यूरिया न डालें", "आस-पास का खेत भी जाँचें"),
            createdAt = "2026-12-25T05:00:00Z"
        )
    )

    val INITIAL_POSTS = listOf(
        CommunityPost(
            id = "c1", author = "महेश चौधरी", village = "सीकर, राजस्थान", crop = "गेहूँ",
            title = "मेरी गेहूँ की पत्तियाँ नीचे से पीली पड़ रही हैं, क्या यूरिया डालूँ?",
            body = "बुवाई को 32 दिन हुए हैं, पहली सिंचाई के बाद पीलापन दिख रहा है।",
            likes = 14, createdAt = "2026-12-25T02:00:00Z",
            replies = listOf(CommunityReply("r1", "कृषि मित्र सुरेश", "ज़्यादा नमी या जिंक की कमी हो सकती है। नैनो यूरिया + जिंक का हल्का स्प्रे करें।"))
        ),
        CommunityPost(
            id = "c2", author = "राजेन्द्र मीणा", village = "चोमू, जयपुर", crop = "सरसों",
            title = "सरसों में माहू (Aphids) के लिए सबसे बढ़िया जैविक तरीका?",
            body = "फूल अवस्था है इसलिए तेज़ केमिकल से बचना चाहता हूँ।",
            likes = 21, createdAt = "2026-12-24T13:00:00Z",
            replies = listOf(CommunityReply("r2", "राम एग्रो विशेषज्ञ", "शाम 5 बजे के बाद नीम तेल (50 ml / 15L) का छिड़काव करें।"))
        )
    )

    val CERTIFIED_FAQ_SEED = listOf(
        FaqEntity(
            crop = "गेहूँ", topic = "पीला रतुआ (Yellow Rust)",
            keywords = "गेहूँ wheat पीला रतुआ yellow rust धारी फफूँद पत्ती पीली rust",
            answer = "• पहचान: पत्तियों पर हल्के पीले रंग की समानांतर धारियाँ/पाउडर (उँगली पर पीला पाउडर लगता है — किसी अन्य पौधे से न उलझें)।\n• उपाय: लक्षण दिखते ही प्रोपिकोनाज़ोल 25% EC (15 ml / 15L पानी टंकी) या टेबुकोनाज़ोल का छिड़काव सुबह 7–10 बजे करें।\n• सावधानी: अधिक यूरिया न डालें और 12 दिन बाद खेत पुनः जाँचें। (स्रोत: ICAR / कृषि विभाग सलाह)",
            source = "ICAR / KCC ऑफ़लाइन ज्ञानकोश"
        ),
        FaqEntity(
            crop = "गेहूँ", topic = "पहली सिंचाई व यूरिया (CRI अवस्था)",
            keywords = "गेहूँ wheat यूरिया urea सिंचाई खाद cri दाना irrigation",
            answer = "• पहली सिंचाई (CRI अवस्था) बुवाई के 20–25 दिन बाद अवश्य करें।\n• यूरिया की मात्रा: मिट्टी जाँच (Soil Health Card) के अनुसार प्रति एकड़ ~45 kg की पहली किस्त दें; पत्तियों पर त्वरित असर हेतु नैनो यूरिया (50 ml / 15L टंकी) सुबह उपयोग करें।\n• सटीक बोरी हिसाब के लिए ऐप का \"खाद गणना\" खोलें।",
            source = "ICAR / KCC ऑफ़लाइन ज्ञानकोश"
        ),
        FaqEntity(
            crop = "गेहूँ", topic = "मंडूसी (गुल्ली डंडा) खरपतवार",
            keywords = "गेहूँ wheat खरपतवार weed मंडूसी गुल्ली डंडा घास",
            answer = "• पहचान: संकरी पत्ती वाली जंगली घास जो शुरुआती अवस्था में गेहूँ जैसी दिखती है (पुष्टि: जड़ के पास हल्का गुलाबी रंग)।\n• उपाय: पहली सिंचाई के बाद (30–35 दिन) क्लॉडिनाफॉप 15% WP (16 ग्राम / 15L टंकी) फ्लैट फैन नोज़ल से छिड़कें।\n• दीर्घकालिक उपाय: अगले वर्ष फसल चक्र बदलकर सरसों या चना बोएँ।",
            source = "ICAR / KCC ऑफ़लाइन ज्ञानकोश"
        ),
        FaqEntity(
            crop = "सरसों", topic = "माहू कीट (Aphids)",
            keywords = "सरसों mustard माहू aphid कीट चेपा काला चिपचिपा",
            answer = "• पहचान: कोमल तनों व फूलों पर छोटे हरे/काले रस चूसक कीटों का गुच्छा।\n• जैविक उपाय: नीम तेल 10000 PPM (45 ml / 15L टंकी) शाम 5 बजे के बाद छिड़कें ताकि मधुमक्खियों को नुकसान न हो।\n• रासायनिक उपाय: गंभीर प्रकोप पर इमिडाक्लोप्रिड 17.8% SL (5 ml / 15L टंकी) शाम को दें।",
            source = "ICAR / KCC ऑफ़लाइन ज्ञानकोश"
        ),
        FaqEntity(
            crop = "टमाटर", topic = "अगेती झुलसा (Early Blight)",
            keywords = "टमाटर tomato आलू झुलसा blight धब्बा काला भूरा",
            answer = "• पहचान: निचली पत्तियों पर गहरे भूरे गोल छल्ले (टारगेट जैसे धब्बे)।\n• उपाय: प्रभावित निचली पत्तियाँ हटाएँ और मैनकोज़ेब 75% WP (40 ग्राम / 15L टंकी) सुबह 6–9 बजे स्प्रे करें।\n• जैविक उपाय: ट्राइकोडर्मा व नीम अर्क का 7–10 दिन अंतराल पर छिड़काव।",
            source = "ICAR / KCC ऑफ़लाइन ज्ञानकोश"
        ),
        FaqEntity(
            crop = "प्याज़", topic = "बैंगनी धब्बा (Purple Blotch)",
            keywords = "प्याज़ onion लहसुन बैंगनी धब्बा purple blotch फफूँद",
            answer = "• पहचान: पत्तियों पर सफेद किनारों वाले बैंगनी/भूरे लंबे धब्बे।\n• उपाय: मैनकोज़ेब 75% WP (40 ग्राम) + चिपकाने वाला स्टीकर प्रति 15L टंकी में मिलाकर सुबह स्प्रे करें।\n• जल निकासी अच्छी रखें और शाम को ऊपर से पानी न डालें।",
            source = "ICAR / KCC ऑफ़लाइन ज्ञानकोश"
        ),
        FaqEntity(
            crop = "सभी फसलें", topic = "स्प्रे (छिड़काव) का सही मौसम व सुरक्षा",
            keywords = "स्प्रे spray मौसम हवा बारिश समय कब करें सुरक्षा weather",
            answer = "• सर्वोत्तम समय: सुबह 6–10 बजे या शाम 4–6 बजे जब हवा की गति 10 km/h से कम हो और बारिश की संभावना <30% हो।\n• तेज़ धूप या दोपहर में स्प्रे करने से दवा उड़ जाती है और पत्तियाँ झुलस सकती हैं।\n• स्प्रे के दौरान मास्क/दस्ताने पहनें और उत्पाद लेबल की अनुशंसित मात्रा मानें।",
            source = "KCC / राज्य कृषि विभाग"
        ),
        FaqEntity(
            crop = "मिट्टी व पानी", topic = "मुफ़्त मिट्टी जाँच व सरकारी योजनाएं",
            keywords = "मिट्टी soil health card योजना pmkisan pmfby kcc सब्सिडी मुफ़्त scheme",
            answer = "• मुफ़्त मिट्टी जाँच: soilhealth.dac.gov.in या नज़दीकी कृषि विज्ञान केंद्र (KVK) पर सैंपल दें।\n• प्रमुख योजनाएं: PM-KISAN (₹6,000/वर्ष), PMFBY (फसल बीमा), KCC (सस्ता ऋण), और राजस्थान के लिए राज किसान साथी पोर्टल।\n• ऐप में \"सरकारी योजनाएँ\" खोलकर आधिकारिक पोर्टल पर जाएँ।",
            source = "भारत सरकार / राज किसान साथी"
        )
    )
}
