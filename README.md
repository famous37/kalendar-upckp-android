# Церковний календар

Створено на основі церковного календаря Української Православної Церкви Київського Патріярхату та в пам'ять Святійшого Патріярха Філарета, який до останніх днів свого життя дотримувався цього календаря.

**Розробник: Василь Шлемко**

## Android · 4.1.1

[Останній реліз / Latest release](https://github.com/famous37/kalendar-upckp-android/releases/latest) · [Вебверсія / Web app](https://famous37.github.io/kalendar-upckp-android/) · [Відгуки / Feedback](https://github.com/famous37/kalendar-upckp-android/issues)

Православний церковний календар на основі видань УПЦ Київського Патріархату. Церковні свята, щоденні пам’яті святих, пости, місячний огляд, пошук, вибране, історичні ікони та віджети. Українська й англійська мови; юліанський (усталено), новоюліанський і григоріанський календарі. Світла й темна теми, автономний доступ до календарних даних. Підписані APK та AAB доступні в останньому релізі.

**English:** Orthodox Church Calendar based on publications of the Ukrainian Orthodox Church – Kyiv Patriarchate, dedicated to the memory of Patriarch Filaret. Daily feasts and commemorations, fasting periods, monthly overview, search, favourites, icons and widgets. Ukrainian and English; Julian (default), Revised Julian and Gregorian calendar options. Offline calendar data, light and dark themes, Android and web editions.

[Політика конфіденційності / Privacy policy](https://famous37.github.io/kalendar-upckp-android/privacy-calendar.html)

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

****GitHub Pages:** [Відкрити вебкалендар / Open web calendar](https://famous37.github.io/kalendar-upckp-android/)

[Сценарій розгортання](https://github.com/famous37/kalendar-upckp-android/actions/workflows/deploy-calendar-pages.yml)


