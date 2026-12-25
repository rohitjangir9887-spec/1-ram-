# Data Sources, Licenses, Attribution & Limits

Ram Agro AI is built with a **zero-cost-first, scientifically honest** architecture. No paid APIs, paid subscriptions, or credit-card-gated services are required. Open-source software and free hosted APIs are documented separately below.

---

## 1. Live Zero-Cost Integrations (Active Now)

| Service | Purpose | Free Quota / Policy | Attribution & License | Key Notes / Honest Caveats |
|---|---|---|---|---|
| **Open-Meteo** (`api.open-meteo.com`) | Primary weather forecast (48h IST hourly, 7-day daily, wind gusts/direction, UV, pressure, visibility, ET0, model soil moisture/temperature) | Non-commercial free tier (~10,000 req/day fair-use; HTTP 429 backoff respected) | CC BY 4.0 — Credit *Open-Meteo.com* | Soil moisture/temp and ET0 are numerical **weather model estimates**, not physical field sensors. Model-based warnings are strictly separated from official IMD alerts. |
| **MET Norway Locationforecast 2.0** (`api.met.no`) | Automatic fallback weather forecast | Non-commercial fair-use with `User-Agent`, `If-Modified-Since` / `304`, and `Expires` caching | CC BY 4.0 / NLOD 2.0 — Credit *MET Norway* | Does **not** provide precipitation probability (`rainProb` is kept `null` / "Unknown", never fabricated). Sums only `next_1_hours` to avoid double-counting. |
| **OpenStreetMap Raster Tiles** (`tile.openstreetmap.org`) | Normal / Light / Dark basemap styles (with theme tint) | Strict tile usage policy; no bulk scraping or heavy offline dumps | © OpenStreetMap contributors (ODbL) | Displayed with attribution strip. Native Android Compose `Canvas` slippy tile renderer is used (see Section 5). |
| **Mapterhorn Satellite & Terrain** (`tiles.mapterhorn.com`) | Imagery & DEM terrain TileJSON metadata + imagery layer | Public preview / free fair-use limits subject to provider policy | Credit *Mapterhorn* & underlying sources | Not guaranteed 4K or real-time. App fetches TileJSON metadata to display actual native max zoom and marks zoomed-past levels as `OVERZOOM`. |
| **RainViewer** (`api.rainviewer.com`) | Optional precipitation radar overlay tile template | Public free API (limited history & resolution) | Credit *RainViewer* | Radar tiles reflect provider update cadence, not instant gauge readings. |
| **Nominatim (OSM)** (`nominatim.openstreetmap.org`) | Manual location search fallback | Max 1 req/sec policy, descriptive `User-Agent` | © OpenStreetMap contributors (ODbL) | Paired with bundled offline State/District/Village presets when offline or rate-limited. |
| **NASA POWER** (`power.larc.nasa.gov`) | Historical rainfall (`PRECTOTCORR`), max/min temp (`T2M_MAX`/`T2M_MIN`), solar irradiance (`ALLSKY_SFC_SW_DWN`) | Free open API (fair-use rate limits) | NASA POWER Project (Public Domain / Open Data) | Labeled strictly as **historical agro-climate data**, never as a live forecast. |
| **ISRIC SoilGrids (via WMS/WCS)** (`maps.isric.org`) | Coarse soil property reference (pH, organic carbon, sand/silt/clay by depth) | Free research/open data (avoid high-volume scraping; suspended legacy REST avoided) | CC BY 4.0 — ISRIC World Soil Information | **Coarse-resolution model data (~250m)**, NOT a laboratory soil test or Soil Health Card substitute. |
| **GBIF Occurrence API** (`api.gbif.org`) | **Opt-in toggle (OFF by default)** biodiversity/pest occurrence reference | Free open API with attribution | CC BY / CC0 per dataset via GBIF | Historical/museum/citizen biodiversity records — explicitly labeled **NOT a live crop outbreak alert**. |

---

## 2. Official Government & Satellite Portals (Disabled-by-Default Adapters / External Links)

These services do **not** offer unrestricted open anonymous APIs for third-party mobile apps or require institutional registration/credentials. Ram Agro AI **never scrapes** them and shows honest disabled-by-default status cards with direct browser links:

- **ICAR NPSS** (National Pest Surveillance System) — Official crop pest surveillance; requires authorized government integration.
- **ISRO Bhuvan Pest Surveillance / Bhuvan 2D / Panchayat** — Requires authorized WMS/API access or direct portal viewing.
- **IMD Mausamgram / IMD KALP / Block Agromet Bulletins** — Official weather & agromet warnings; app provides links and never labels Open-Meteo model warnings as official IMD alerts.
- **Rajasthan BhuNaksha** (`bhunaksha.rajasthan.gov.in`) — Official khasra/cadastral land records; direct portal link only.
- **Copernicus Data Space Ecosystem (Sentinel-2 NDVI / NDWI)** — Free tier exists with monthly processing unit quotas and OAuth account registration (`documentation.dataspace.copernicus.eu/Quotas.html`). Direct in-app tokenless Sentinel-2 raster processing is **not** active until user/server OAuth credentials are configured. Formula & 10m resolution caveats are documented in the app (`NDVI = (B08 - B04) / (B08 + B04)`, `NDWI = (B03 - B08) / (B03 + B08)`).
- **Raj Kisan Saathi & Soil Health Card Portal** — Direct official portal links.
- **Kisan Call Centre (KCC)** — Direct dial `1800-180-1551`.

---

## 3. Privacy & Farmer-Submitted Pest Radar Reports

- Unverified local sightings submitted inside **Nearby Crop Pest & Disease Radar** are stored **locally on-device in Room (`pest_reports`)** with zero external server leak.
- Requires explicit checkbox consent before attaching GPS location.
- Coordinates are automatically **fuzzed to a `0.01°` (~1.1 km) grid** before display on public-style radar rings/maps; exact private farm polygon coordinates and farmer identity/phone are never exposed.
- Duplicate submissions for the same crop/issue/location/day are detected before insert.

---

## 4. What Requires Real-Device Testing

- Live GPS walking boundary recording & horizontal accuracy halo (`LocationManager` / hardware GNSS).
- CameraX capture, flash/torch, and gallery Photo Picker (`PickVisualMedia`).
- Android `TextToSpeech` (Hindi/English voice packs) and `SpeechRecognizer`.
- Local severe weather notifications (`POST_NOTIFICATIONS` runtime permission on Android 13+).
- Offline tile caching behavior under flaky rural 2G/3G networks.

---

## 5. Known Limitations & Architecture Notes

- **Map Engine**: The repository was previously migrated from React/Vite + Capacitor/Leaflet to a **native Android Kotlin + Jetpack Compose** app. Map views therefore use a lightweight native Compose `Canvas` slippy-tile renderer with spherical geodesic math (`GeoMath`) rather than WebView MapLibre GL JS / Turf.js.
- **3D Terrain Tilted Extrusion**: Mapterhorn terrain TileJSON metadata is fetched and terrain mode uses visual elevation styling, but true WebGL/GPU 3D DEM mesh extrusion is not available inside the lightweight Compose `Canvas` renderer.
- **Unlimited Free Guarantees**: No hosted external API used by this app guarantees unlimited free uptime or throughput. Caching (`WeatherCacheEntity`), HTTP conditional requests (`If-Modified-Since` / `Expires`), and retry backoff minimize requests.
- **Not Guaranteed Free / Not Active**: Commercial 30–50 cm daily satellite imagery, real-time private farm sensor streams, live official IMD/NPSS API feeds without government onboarding, and cloud multi-user Pest Radar moderation backend.
