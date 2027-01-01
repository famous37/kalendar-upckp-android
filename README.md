# Церковний календар · Orthodox Church Calendar

[Завантажити для Android](https://github.com/famous37/kalendar-upckp-android/releases/latest) · [Google Play](https://play.google.com/store/apps/details?id=com.shlemko.upckpcalendar.beta) · [Вебкалендар](https://famous37.github.io/kalendar-upckp-android/) · [English](#orthodox-church-calendar)

Календар за місяцесловом Української Православної Церкви Київського Патріярхату. Українською й англійською мовами. Присвячено пам’яті Святійшого Патріярха Філарета.

## Попередній огляд 4.3.0

Відкрийте календар, щоб побачити сьогоднішнє свято, церковну та цивільну дати. Торкніться імени святого, щоб відкрити житіє. Усі **1 675 житій** доступні українською й англійською без мережі. У меню **Читання дня і піст** знайдете біблійні уривки, порядок богослужінь, Псалтир і пісні приписи.

<p>
<img src="fastlane/metadata/android/uk/images/phoneScreenshots/01-day.png" alt="Різдво Христове" width="23%">
<img src="fastlane/metadata/android/uk/images/phoneScreenshots/02-month.png" alt="Місяць" width="23%">
<img src="fastlane/metadata/android/uk/images/phoneScreenshots/03-prayerbook.png" alt="Молитовник" width="23%">
<img src="fastlane/metadata/android/uk/images/phoneScreenshots/04-readings.png" alt="Читання дня" width="23%">
</p>

- **Церковний рік.** Юліянський, новоюліянський і григоріянський стилі. Порівняння дат, огляд місяця й року, обчислення Пасхи та рухомих свят.
- **Молитовник.** 52 молитви й правила українською, церковнослов’янською та англійською. Церковнослов’янський текст можна також читати українськими літерами.
- **Дім і парафія.** Пом’яник, іменини, храмове свято, нагадування й віджети. Листівки зі словами Святого Письма й Отців Церкви.
- **Друк.** Календар, молитовник і парафіяльний вісник із попереднім переглядом та збереженням у PDF.

[Усі зміни 4.3.0](RELEASE_NOTES_4.3.0.md) · [Знімки екрана](fastlane/metadata/android/uk/images/phoneScreenshots) · [Джерела молитовника](https://github.com/famous37/kalendar-upckp-android/blob/dev/calendar-next/audit/prayerbook-audit.md)

Для Android 7.0 і новіших версій. На сторінці випуску виберіть файл `-signed.apk`. Щоб перенести записи з окремої тестової версії, відкрийте **Налаштування → Дані й оновлення → Резервна копія**. Збережіть копію у приватній теці й виберіть її в новому застосунку.

## Orthodox Church Calendar

[Android releases](https://github.com/famous37/kalendar-upckp-android/releases/latest) · [Google Play](https://play.google.com/store/apps/details?id=com.shlemko.upckpcalendar.beta) · [Web calendar](https://famous37.github.io/kalendar-upckp-android/) · [Screenshots](fastlane/metadata/android/en-US/images/phoneScreenshots)

**4.3.0 preview**

Follow the church year in Ukrainian or English with the commemorations of the Ukrainian Orthodox Church of the Kyiv Patriarchate. Read **1,675 lives of saints** in both languages from the day page, follow the order of services and read the appointed Scripture passages offline.

<p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01-day.png" alt="Nativity of Christ" width="23%">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02-month.png" alt="Month" width="23%">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03-prayerbook.png" alt="Prayer book" width="23%">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04-readings.png" alt="Daily readings" width="23%">
</p>

Compare Julian, Revised Julian and Gregorian dates, calculate movable feasts and keep a personal prayer list. The prayer book includes 52 prayers and rules in Ukrainian, Church Slavonic and English. Prepare cards with daily quotations, publish a parish bulletin or save the calendar and prayer book as PDFs.

Requires Android 7.0 or later. If you used a separate test app, use **Settings → Data and updates → Local backup** to transfer your personal entries. The web edition is deployed separately.

**Уклав і розробив Василь Шлемко · Compiled and developed by Vasyl Shlemko**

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

