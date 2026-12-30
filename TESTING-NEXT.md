# Церковний календар УПЦ КП · 4.3.0-alpha.2

Ця інструкція стосується попередньої тестової версії. [Поточна перевірка · Current development report](STATUS-NEXT.md). This page describes the previous APK only.

## Перехід з alpha.1 · Moving from alpha.1

У цих двох тестових APK різні сертифікати. Перед вилученням **лише попередньої тестової версії** експортуйте JSON, збережіть його поза текою застосунку та перевірте вміст. Налаштування й нагадування запишіть окремо. Після встановлення alpha.2 імпортуйте записи. Стабільний календар залиште на телефоні.

The two test APKs have different signing certificates. Export the JSON to a separate folder and check it before uninstalling **only the older test app**. Record preferences and reminders separately. Install alpha.2 and import the saved entries. Leave the stable app installed.

## Як перевірити

Тестовий випуск працює окремо від основного календаря. Дані на телефоні й у браузері зберігаються окремо. Для перевірки пом’яника використовуйте вигадані імена.

- **Android.** Встановіть APK з успішної збірки. Відкрийте «Церковний календар (тест)». Стабільна версія залишається на пристрої. Для переходу з alpha.1 дивіться інструкцію вище.
- **Браузер.** Розпакуйте вебархів. У теці з файлом index.html виконайте `python3 -m http.server 8743 --bind 127.0.0.1`. На Windows можна скористатися `py -m http.server 8743 --bind 127.0.0.1`. Відкрийте [локальний календар](http://127.0.0.1:8743/). Звичайне відкриття HTML з диска не підтримує всіх функцій вебзастосунку.
- **Без інтернету.** У браузері спершу відкрийте «Налаштування» → «Матеріяли офлайн». Дозавантажте за потреби ілюстрації й тлумачення. Дочекайтеся завершення та перевірте наявність. На Android матеріяли входять до APK.

## Що перевірити обома мовами

1. Виберіть юліянський стиль і цивільну дату 2 травня 2027 року. Відкрийте «До богослужіння» → «Читання та устав» → Ін. 1:1–17. Розгорніть тлумачення і поверніться до попереднього вікна.
2. Відкрийте Псалтир → кафизма 17 → псалом 118. Перейдіть до синаксаря, виберіть покажчик святих, відкрийте житіє та джерела.
3. Знайдіть Ін. 1:1 за травень 2027 року. Окремо перевірте фільтр за ранґом служби, три календарні стилі й перехід між роками.
4. Створіть вигаданий запис, збережіть копію JSON, перегляньте її перед імпортом на другому пристрої. Повторний імпорт не повинен дублювати записи. Файл містить імена й дати у відкритому вигляді.
5. Перевірте друк записок і парафіяльного вісника A4. Збережіть листівку у форматі PNG. Імен з пом’яника у віснику та на листівці бути не повинно.
6. На телефоні додайте віджети, змініть мову, календарний стиль і розмір тексту. Перевірте зміну дати після опівночі та перезавантаження. Для нагадувань ICS перевірте час у календарі, куди імпортували події.

## English test notes

The test APK is installed separately from the regular calendar. Open **Church Calendar (Test)**. For alpha.1, see the migration instructions above.

Extract the web archive. In the directory containing index.html, run `python3 -m http.server 8743 --bind 127.0.0.1` or, on Windows, `py -m http.server 8743 --bind 127.0.0.1`. Open [the local calendar](http://127.0.0.1:8743/). In **Settings → Offline content**, download any desired artwork and commentaries before disconnecting. The Android app bundles the texts and artwork.

1. In Julian mode, select civil 2 May 2027. Open Service preparation → Readings and rubrics → John 1:1–17. Expand a commentary and return to the previous screen.
2. Open Psalter → Kathisma 17 → Psalm 118. Try the Synaxarion index, a life and its sources.
3. Search for John 1:1 in May 2027. Check Menaion rank, compare three styles and cross a year boundary.
4. Back up a fictional prayer entry and preview the import on the other device. Repeating the import should create no duplicates. JSON backups contain names and dates in plain text.
5. Print prayer slips and preview a weekly A4 bulletin. Export a PNG. Private names must stay out of the bulletin and PNG.
6. On Android check widgets, language, calendar style, text size, rollover at midnight and behaviour after reboot. Check alarm times after importing ICS into your chosen calendar.

## Межі цієї версії · Coverage

- Синаксар містить першу добірку з 12 житій. The initial selection contains 12 lives and 7 historical events.
- Кількість тлумачень залежить від мовного видання. The source editions differ. The app shows attributed material only where a reference is available.
- Якщо нумерація віршів не збігається, залишається первісне покликання. Unresolved readings retain their reference. No missing verses are supplied by inference.
- Добірка піснеспівів не визначає всіх можливих поєднань служб. Use parish rubrics for local appointments and combinations.
- Посилання на день відкривають чинний публічний календар. The current public site may ignore a style parameter until it is updated.
