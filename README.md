# Церковний календар

Створено на основі церковного календаря Української Православної Церкви Київського Патріярхату та в пам'ять Святійшого Патріярха Філарета, який до останніх днів свого життя дотримувався цього календаря.

**Розробник: Василь Шлемко**

## Android · 4.0.0 Бета 2

[Завантажити APK](https://github.com/famous37/kalendar-upckp-android/releases/download/v4.0.0-beta.2/Tserkovnyi-Kalendar-4.0.0-beta.2.apk) · [AAB для Google Play](https://github.com/famous37/kalendar-upckp-android/releases/download/v4.0.0-beta.2/Tserkovnyi-Kalendar-4.0.0-beta.2.aab) · [Сторінка випуску](https://github.com/famous37/kalendar-upckp-android/releases/tag/v4.0.0-beta.2)

Церковний день відкривається з датами за двома стилями, пам’яттю святих і позначенням посту. У дні відповідних свят можна роздивитися історичну ікону на повному екрані. Походження кожного зображення зазначене у розділі «Про застосунок → Джерела та ліцензії».

Місячний огляд показує великі свята, пости та суцільні періоди. Є пошук, вибране, три віджети й необов’язкове щоденне нагадування. Ікони, шрифт і календар доступні офлайн. Місяцеслов охоплює 366 юліянських дат. Біблійні читання подано для дат друкованого видання 2018 року.

## Інтерфейс

Знімки з Android 17. Різдво 25 грудня 2026 року за юліянським календарем припадає на четвер, 7 січня 2027 року за цивільним.

| Світла тема | Темна тема | AMOLED |
| --- | --- | --- |
| ![Сторінка Різдва у світлій темі](screenshots/day-light.webp) | ![Сторінка Різдва у темній темі](screenshots/day-dark.webp) | ![Сторінка Різдва на чорному тлі](screenshots/day-amoled.webp) |

| Календар місяця | Пошук | Налаштування |
| --- | --- | --- |
| ![Січень із двома датами та оглядом вибраного дня](screenshots/month.webp) | ![Пошук святих і свят](screenshots/search.webp) | ![Налаштування оформлення й читабельності](screenshots/settings.webp) |

[Вибрані дні](screenshots/favorites.webp) · [Про застосунок](screenshots/about.webp) · [Перевірка збірки й оновлення](VALIDATION.md)

## Збірка

Потрібні JDK 17, Gradle 8.11.1 і Android SDK 36. Мінімальна версія Android — 7.0 (API 24).

```sh
gradle :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease
gradle :app:connectedDebugAndroidTest
```

Для підписаної збірки Gradle використовує змінні `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` і `ANDROID_KEY_PASSWORD`. Ідентифікатор застосунку — `com.shlemko.upckpcalendar.beta`.

## Вебкалендар (HTML / PWA)

Вебверсія календаря доступна у папці [`docs/`](https://github.com/famous37/kalendar-upckp-android/tree/main/docs). Вона містить самодостатній HTML-календар, вебманіфест, іконку та service worker для роботи офлайн.

**GitHub Pages:** `https://famous37.github.io/kalendar-upckp-android/` — посилання стане активним після одноразового ввімкнення **Settings → Pages → Build and deployment → GitHub Actions**.

[Сценарій розгортання](https://github.com/famous37/kalendar-upckp-android/actions/workflows/deploy-calendar-pages.yml)

> Це окрема вебверсія 3.0; її календарні приписи слід звіряти з офіційним виданням.
