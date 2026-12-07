# Церковний календар · Orthodox Church Calendar

**Універсальний православний церковний календар українською та англійською мовами.**

Створено на основі календарних видань Української Православної Церкви Київського Патріархату та присвячено пам’яті Святійшого Патріарха Філарета. Призначений для православних християн різних помісних Церков і календарних традицій.

**Розробник / Developer: Василь Шлемко · Vasyl Shlemko**

[![Google Play](https://img.shields.io/badge/Google_Play-Download-414141?logo=google-play&logoColor=white)](https://play.google.com/store/apps/details?id=com.shlemko.upckpcalendar.beta)
[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://github.com/famous37/kalendar-upckp-android/releases/latest)
[![Web](https://img.shields.io/badge/Web-PWA-476582)](https://famous37.github.io/kalendar-upckp-android/)

**[Google Play](https://play.google.com/store/apps/details?id=com.shlemko.upckpcalendar.beta) · [Завантажити APK / Download APK](https://github.com/famous37/kalendar-upckp-android/releases/latest) · [Відкрити вебкалендар / Open web calendar](https://famous37.github.io/kalendar-upckp-android/)**

## Українська

Церковний календар поєднує православний місяцеслов, календарні обчислення та зручний сучасний інтерфейс для щоденного користування. Дата рухомих свят обчислюється для вибраного року; календар не обмежений одним друкованим виданням.

### Можливості

- Великі, дванадесяті, рухомі та нерухомі свята.
- Щоденні пам’яті святих, церковні пости та календарні періоди.
- Юліанський (усталено), новоюліанський і григоріанський календарні стилі; відображення цивільної та церковної дат.
- Місячний огляд, перехід до потрібної дати, калькулятор свят, пошук і вибране.
- Історичні православні ікони та літургійні кольори.
- Українська й англійська мови; світле, темне та AMOLED-оформлення.
- Автономний доступ до календарних даних, віджети й нагадування в Android.
- Адаптивна браузерна версія (PWA) для телефонів, планшетів і комп’ютерів.

Календар розрахований на широке православне користування. Водночас місцеві пам’яті святих, окремі богослужбові приписи та практика посту можуть відрізнятися між помісними Церквами. Для богослужбового використання слід враховувати чинний устав своєї Церкви.

## English

A universal Orthodox Christian calendar in Ukrainian and English, based on calendar publications of the Ukrainian Orthodox Church – Kyiv Patriarchate and dedicated to the memory of Patriarch Filaret. Designed for Orthodox Christians across local Churches and calendar traditions.

### Features

- Great feasts, the Twelve Great Feasts, movable and fixed celebrations.
- Daily commemorations of saints, fasting periods and liturgical seasons.
- Julian (default), Revised Julian and Gregorian calendar styles, with civil and ecclesiastical dates.
- Monthly overview, date navigation, feast calculator, search and bookmarks.
- Historical Orthodox icons and liturgical colours.
- Ukrainian and English; light, dark and AMOLED themes.
- Offline calendar data, Android home-screen widgets and reminders.
- Responsive progressive web app for phones, tablets and computers.

Movable feasts are calculated for the selected year. Local commemorations, liturgical rubrics and fasting practices may vary among Orthodox Churches; consult the applicable local liturgical calendar and typikon when necessary.

## Інтерфейс / Interface

Знімки попередньої версії Android / Screenshots from an earlier Android version.

| Світла / Light | Темна / Dark | AMOLED |
| --- | --- | --- |
| ![Світла тема](screenshots/day-light.webp) | ![Темна тема](screenshots/day-dark.webp) | ![AMOLED](screenshots/day-amoled.webp) |

| Місяць / Month | Пошук / Search | Налаштування / Settings |
| --- | --- | --- |
| ![Календар місяця](screenshots/month.webp) | ![Пошук](screenshots/search.webp) | ![Налаштування](screenshots/settings.webp) |

[Вибране / Favourites](screenshots/favorites.webp) · [Про застосунок / About](screenshots/about.webp)

## Завантаження та посилання / Downloads and links

- [Google Play — Церковний календар / Orthodox Church Calendar](https://play.google.com/store/apps/details?id=com.shlemko.upckpcalendar.beta)
- [Android — GitHub Releases (APK / AAB)](https://github.com/famous37/kalendar-upckp-android/releases/latest)
- [Вебкалендар / Web calendar](https://famous37.github.io/kalendar-upckp-android/)
- [Політика конфіденційності / Privacy policy](https://famous37.github.io/kalendar-upckp-android/privacy-calendar.html)
- [Відгуки та повідомлення про помилки / Feedback and issues](https://github.com/famous37/kalendar-upckp-android/issues)
- [Документація перевірок попередніх збірок / Previous build validation](VALIDATION.md)

## Збірка / Build

JDK 17, Gradle 8.11.1, Android SDK 36; Android 7.0 (API 24) or later.

```sh
gradle :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease
gradle :app:connectedDebugAndroidTest
```

Release signing uses `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`. Application ID: `com.shlemko.upckpcalendar.beta`.

### Вебверсія / Web edition

The web application is maintained in [`docs/`](https://github.com/famous37/kalendar-upckp-android/tree/main/docs), with a web manifest and service worker for offline access.

[GitHub Pages deployment workflow](https://github.com/famous37/kalendar-upckp-android/actions/workflows/deploy-calendar-pages.yml)
