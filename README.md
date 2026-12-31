# Церковний календар · Orthodox Church Calendar

Створено на основі церковного календаря Української Православної Церкви Київського Патріярхату та в пам'ять Святійшого Патріярха Філарета.

**Розробник: Василь Шлемко**

## Android

[Актуальний стабільний випуск / Latest stable release](https://github.com/famous37/kalendar-upckp-android/releases/latest)

- Юліянський, новоюліянський та григоріанський календарні стилі.
- Рухомі й нерухомі свята, пам'ять святих, пости, читання та устав.
- Український та англійський інтерфейси; автоматичний вибір за основною мовою системи.
- Щоденний і місячний огляд, пошук, вибране, калькулятор свят та історичні ікони.
- Світла, темна та AMOLED-теми; глобальне масштабування шрифту.
- Віджети й необов'язкові нагадування.

Мінімальна версія: Android 7.0 (API 24). APK з постійним підписом підтримує оновлення попередніх версій з тим самим сертифікатом. AAB призначений для Google Play.

## Browser / Вебверсія

[Відкрити вебкалендар](https://famous37.github.io/kalendar-upckp-android/)

Вебверсія є окремим розгортанням і може відрізнятися від Android.

### Розробницька гілка / Development branch

У `dev/calendar-next` додано офлайн-молитовник: 52 молитви й правила українською, церковнослов’янською та англійською, з окремим вибором мови, пошуком, розміром тексту і джерелами. Для церковнослов’янської мови є окремий режим читання українськими літерами зі збереженням ориґіналу. Див. [джерельний реєстр молитовника](audit/prayerbook-audit.md) та [методику читання](audit/prayerbook-translit-method.md).

The development branch includes the offline prayer book: 52 prayers and rules in all three languages, with independent text language, search, adjustable reading size and source attribution. Church Slavonic also has an independent Ukrainian-letter reading aid alongside the unchanged original. These changes are not yet a released APK or deployed browser version.


## Build / Збірка

JDK 17, Gradle 8.11.1, Android SDK 36. Ідентифікатор пакета: `com.shlemko.upckpcalendar.beta`.

```sh
gradle :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease
gradle :app:connectedDebugAndroidTest
```
