# Ram Agro AI (Native Android)

Offline-first smart farming assistant built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, and **DataStore** for Indian farmers (bilingual Hindi / English).

## Core Features
- **Bilingual Onboarding & Home**: 6-step Hindi/English setup, live weather card with spray window status, quick access grid, mandi preview, and farming guides.
- **Smart Agricultural Weather (Module 2)**: Zero-cost Open-Meteo primary forecast (48h IST hourly, 7-day daily, wind gusts/dir, UV, pressure, visibility, ET0, soil depth estimates) with automatic MET Norway fallback (`If-Modified-Since`/`Expires`, no fabricated `rainProb`), hourly spray suitability, model-based warnings separated from official IMD alerts, saved locations, NASA POWER historical climate, and Hindi/English TTS summaries.
- **Crop Scanner & Reports**: CameraX live preview with flash, lens toggle, and Android Photo Picker (`PickVisualMedia`), offline ICAR symptom guide, chemical/organic treatment cards, TTS playback, direct **Report to Pest Radar** flow, and Room-backed report history.
- **My Farms, Diary & Advanced Live Map (Module 1)**: Local farm plot & activity diary management, native Compose `Canvas` slippy-tile map with 6 modes (Normal, Light, Dark, Satellite, Hybrid, Terrain), visual Layers sheet, Mapterhorn TileJSON & `OVERZOOM` badge, GPS accuracy halo, walk-with-GPS boundary recording, geodesic area/perimeter with duplicate & self-intersection validation, configurable regional/custom Bigha, GeoJSON import/export, SoilGrids coarse reference, Sentinel-2 NDVI/NDWI formula & quota card, official BhuNaksha/Bhuvan links, and ZXing Plot QR codes.
- **Nearby Crop Pest & Disease Radar (Module 3)**: Dedicated “आसपास के कीट एवं रोग” module with 3 strict categories (Verified Official / Unverified Farmer / Weather Risk), List & Radar Ring views, distance/date/crop/severity filters, privacy-first local submission (~1.1 km fuzzing + GPS consent), opt-in GBIF toggle, disabled-by-default official surveillance portal adapters (ICAR NPSS, ISRO Bhuvan Pest, IMD KALP, Raj Kisan), and KCC `1800-180-1551` quick dial.
- **Calculators & Local QR Token**: NPK Fertilizer (Urea/DAP/MOP) calculator, Seed & Water Budget calculator (using real ET0 when available), Rajasthan Bigha converter, and 4-step offline QR slip generator with WhatsApp sharing.
- **Natural Farming Hub**: All 18 organic formulations with live acreage dosage scaling, ingredients, preparation steps, and NFSM/video links.
- **Mandi, Bazaar & Dealers**: Offline mandi rates with price comparison chart, e-NAM portal link, agri product catalog with WhatsApp inquiry list, and local dealer/PACS directory.
- **Community & AgriGPT Offline Guide**: Local Q&A posts with photo attachments and replies, plus certified offline ICAR/KCC FAQ chat with Android SpeechRecognizer voice input and TextToSpeech output.
- **Schemes, Guides & Profile**: Government scheme bookmarks with official links, articles with audio reading, Light/Dark/System theme toggle, and optional Admin settings for a custom backend URL or API key.

## Tech Stack
- Kotlin + Jetpack Compose (Material 3)
- Bundled fonts: `Inter` & `Noto Sans Devanagari`
- Room Database (v2 with `MIGRATION_1_2`) + DataStore Preferences
- OkHttp + Kotlinx Serialization + Coil 3 + ZXing + CameraX

## Data Sources & Licenses
See [DATA_SOURCES_AND_LICENSES.md](DATA_SOURCES_AND_LICENSES.md) for full provider details, free-tier quotas, attribution requirements, official portal limits, and real-device test notes.
