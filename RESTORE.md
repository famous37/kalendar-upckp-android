# Відновлення календаря · Calendar recovery

Кожен етап має окремий коміт у `dev/calendar-next`. Щоб продовжити з останнього збереження, клонуйте гілку до **нової** теки. Для повернення до перевіреного стану знайдіть повний SHA коміту в [огляді](STATUS-NEXT.md) або журналі GitHub Actions і виберіть його в окремій місцевій гілці. Не скидайте робочої гілки, якщо маєте незбережені зміни.

Each stage has its own commit. Clone into a **new** directory. To resume from a tested revision, replace FULL_COMMIT_SHA below with its full ID from [the review](STATUS-NEXT.md) or GitHub Actions. Leave your existing working directory untouched.

```sh
git clone --single-branch --branch dev/calendar-next https://github.com/famous37/kalendar-upckp-android.git calendar-recovery
cd calendar-recovery
git fsck --full
git log -12 --oneline
# Optional / За потреби
git switch -c local-recovery FULL_COMMIT_SHA
git rev-parse HEAD 'HEAD^{tree}'
git status --short
```

## Окрема копія · Standalone source

Кожна перевірка вебверсії звіряє вміст і права на виконання всіх файлів архіву з Git перед завантаженням зовнішніх даних. Позначка `[checkpoint]` у повідомленні коміту або ручний запуск перевірки створює на сім днів артефакт `calendar-source`. Завантажте та розпакуйте **зовнішній** архів. Звірте SHA коміту з GitHub і виконайте наведені нижче команди в теці з REVISION.txt. Розпаковуйте до порожньої теки. Після закінчення терміну копію можна знову створити з відповідного коміту.

Each web run checks file contents and executable flags against Git before fetching dependencies. The `[checkpoint]` commit marker or a manual run retains a `calendar-source` artifact for seven days. Extract the outer artifact, match REVISION.txt against the expected GitHub revision and verify the inner archive before extracting into an empty directory. Regenerate from Git at any time with Python 3.11+ and a fresh output path.

```sh
cat REVISION.txt
sha256sum --check SHA256SUMS.txt && mkdir restored && unzip -q 'Calendar-UPCKP-*.zip' -d restored
# From a Git checkout / У клоні Git
python3 tools/calendar-checkpoint.py ../calendar-source-copy
```

ZIP містить стан вихідних файлів одного коміту. Історія зберігається в Git. Пакети Писання, Псалтиря, тлумачень і вебрушій створюються під час [перевірки](.github/workflows/calendar-next.yml) із зовнішніми залежностями. Особисті записи з телефона чи браузера слід окремо експортувати в застосунку.

The ZIP contains one source revision. Git retains the history. Rebuilding the generated Scripture, Psalter, commentary and browser engine requires external dependencies listed in the [workflow](.github/workflows/calendar-next.yml). Export personal data separately from the app.

## Браузерна версія · Web build

Відновлюйте браузерну версію з артефакту `calendar-web-preview` потрібного коміту. Перевірте, що назва кешу в sw.js закінчується першими 12 знаками SHA. Для відкриття з комп’ютера розпакуйте архів і запустіть `python3 -m http.server 8000 --bind 127.0.0.1` у теці з index.html. Відкрийте http://127.0.0.1:8000/ у браузері.

The development workflow builds a temporary preview. Its source checkout alone lacks generated files. In this revision, Pages can run only on main and uses the same run’s validated preview after both Android and browser checks pass. Restoring a preview requires no deployment.

Архівні читанки в `archive/services` не входять до APK або вебверсії. Для незалежної перевірки історичного корпусу використовуйте `python3 tools/build-octoechos.py /tmp/archived-octoechos`. Не розміщуйте результат у теках застосунку.

## Особиста збірка з житіями в APK

Код і власні українські статті зберігаються в цій гілці. Особиста копія бібліотеки для читання залишається у власника всередині встановного файла. Не додавайте приватні тексти та ключ підпису до відкритого репозиторію. Пакет GitHub Actions із вибраними статтями призначено для випробувань.

Для повторного складання на комп’ютері збережіть повний APK попередньої версії. Звірте його контрольну суму із записом у STATUS-NEXT.md. Відновлюйте збірку на тому самому етапі коду, де її створено. Якщо змінився покажчик, перенесіть відновлений файл до нового складання й перевірте наявність усіх нових статей.

```sh
python3 tools/test-calendar-lives.py
python3 tools/personal_reading.py --apk "$PERSONAL_APK" --output "$HOME/Lives-UA.json"
python3 tools/calendar_lives.py --archive "$HOME/Lives-UA.json" --verify "$PERSONAL_APK"
node tools/verify-life-apk.mjs "$PERSONAL_APK" "$EXTRACTED_WEB_PREVIEW"
```

Для перевірки дат EXTRACTED_WEB_PREVIEW вказує на розпаковану контрольну вебзбірку відповідного етапу. Підготуйте спільні ресурси календаря згідно з calendar-next.yml. Параметр personalLives вказує на читацьку копію за межами робочого каталогу.

```sh
gradle -PpersonalTest -PpersonalLives="$HOME/Lives-UA.json" :app:assembleDebug
python3 tools/calendar_lives.py --archive "$HOME/Lives-UA.json" --verify app/build/outputs/apk/debug/app-debug.apk
```

Для контрольного APK цього самого етапу можна скористатися tools/package_personal_calendar.py. Програма перевіряє контрольну суму, підпис, ідентифікатор, відсутність дозволу INTERNET та всі вихідні тексти контрольної вибірки. Після пакування вона перевіряє кожен ресурс і незмінність файлів поза збіркою. Для оновлення поверх попередньої версії потрібен той самий сертифікат. Ключ ніколи не кладуть в APK.

У телефоні додаткових дій для читання житій немає. Особисті записи пом’яника зберігаються окремо.
