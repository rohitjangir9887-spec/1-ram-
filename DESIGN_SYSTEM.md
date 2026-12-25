# Ram Agro AI — Design System (`DESIGN_SYSTEM.md`)

**Design Language:** Modern Card Design 03 — Professional 2D Flat Native Android Agriculture Product  
**Typography:** Offline-bundled `Noto Sans Devanagari` (Hindi) + `Inter` (English)  
**Icons:** `lucide-react` (stroke `1.8px`, compact 2D outline) + custom agriculture SVG marks (`src/components/AgriIcons.jsx`)

---

## 1. Color Tokens (`src/styles/tokens.css`)

### Light Theme (Default — Warm Cream & Soft Pastel Cards)
| Token | Value | Usage |
| --- | --- | --- |
| `--bg` | `#FAF8F1` | Application background |
| `--surface` | `#FFFFFF` | Primary elevated/bordered surface |
| `--surface-2` | `#F5F3EB` | Secondary surface / input wells |
| `--cream` | `#F8F5E9` | Warm cream highlights |
| `--text` | `#181A17` | Primary text |
| `--text-2` | `#535951` | Secondary description text |
| `--text-muted` | `#687065` | Metadata / captions |
| `--primary` | `#176B43` | Primary Agriculture Green |
| `--primary-dark` | `#124D34` | Pressed / deep accent green |
| `--active-green` | `#087B50` | Active tab / status emphasis |
| `--green-tint` | `#E4F2DF` | Light green background / nav pill |
| `--sage-card` | `#E2EBCF` | `मेरा खेत` & `आज की सलाह` cards |
| `--mint-card` | `#DDF3E8` | Mint green accents |
| `--pistachio-card` | `#EAF2D8` | Pale pistachio surface |
| `--yellow` | `#FFE795` | Sunny weather highlight |
| `--yellow-card` | `#FFF0B8` | `मेरी फसलें` soft yellow card |
| `--yellow-pale` | `#FFF6D9` | Pale yellow status card |
| `--sand` | `#F1EBDD` | `आज के काम` warm sand card |
| `--beige` | `#F3EEE3` | Light beige surface |
| `--sky-card` | `#E2EFF9` | Clear daytime weather card |
| `--blue-soft` | `#DDECF8` | Cloudy/rain muted blue card |
| `--info` | `#225A97` | Information blue |
| `--peach` | `#FCEADB` | Subtle alert/warm accent |
| `--btn-dark` | `#1C1D1B` | Primary Black Action Button (Scanner) |
| `--btn-dark-fg` | `#FFFFFF` | Text on black button |
| `--border` | `#E0E3DA` | Card border (`1px`) |
| `--divider` | `#E8E9E2` | List hairline divider |
| `--success` / `--success-bg` | `#18723D` / `#E5F5E9` | Positive semantic state |
| `--warning` / `--warning-bg` | `#895000` / `#FFF1CF` | Warning / caution / cached state |
| `--error` / `--error-bg` | `#B42318` / `#FDE8E6` | Error / critical risk |
| `--price-up` / `--price-down` / `--price-flat` | `#11753F` / `#BD302C` / `#686D68` | Mandi price direction |

### Dark Theme (`[data-theme="dark"]` — Deliberately Crafted)
| Token | Value |
| --- | --- |
| `--bg` | `#101411` |
| `--surface` | `#191F1B` |
| `--surface-2` | `#202822` |
| `--text` | `#F3F6EF` |
| `--text-2` | `#BEC9BF` |
| `--text-muted` | `#A6B2A8` |
| `--primary` | `#78D6A1` |
| `--sage-card` | `#223C2C` |
| `--yellow-card` | `#40391F` |
| `--sky-card` | `#203543` |
| `--sand` | `#353027` |
| `--border` | `#354139` |
| `--divider` | `#2B352E` |
| `--btn-dark` | `#D8F3DE` |
| `--btn-dark-fg` | `#14271A` |

---

## 2. Typography Scale
- Brand: `19–21px`, SemiBold `600`
- Main Screen Title: `22–24px`, Bold `700`
- Section Heading: `17–19px`, SemiBold `600`
- Card Heading: `15–17px`, SemiBold `600`
- Body: `14–16px`, Regular `400`, line-height `1.55` (Hindi matra safe!)
- Secondary: `13–14px` | Metadata: `12–13px`
- Buttons: `14–16px`, SemiBold `600`
- Bottom Nav: `11–12px`, Medium `500`
- Weather Temp: `34–40px`, Bold `700`, tabular numerals
- Important KPIs: `20–26px`, Bold `700`, tabular numerals

---

## 3. Icon Sizes & Touch Targets
- Header / Bottom Nav: `20–22px` icon inside `>= 44–48px` tap target
- Service Grid Icons: `22–24px` inside `44px` soft circular/rounded surface
- Card / Inline Icons: `18–20px` / `16px`
- Weather Hero Symbol: `32–36px`
- Stroke width: `1.8px`, uniform 2D flat outline, zero emoji fallbacks

---

## 4. Spacing, Radii & Motion
- Screen horizontal padding: `15px` | Card padding: `14px` | Card gap: `10px` | Section gap: `20px`
- Radii: Card `16px`, Button `12px`, Input `12px`, Bottom Sheet `24px`, Nav pill `999px`
- Motion (respecting `prefers-reduced-motion`): Button press `110ms`, Tab switch `160ms`, Screen fade `190ms`, Sheet `240ms`. No continuous bouncing or glowing effects.
