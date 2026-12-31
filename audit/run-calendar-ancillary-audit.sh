#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
src=app/src/main/java/com/shlemko/upckpcalendar
tests=app/src/test/java/com/shlemko/upckpcalendar
qa=$(mktemp -d)
trap 'rm -rf "$qa"' EXIT
mkdir -p "$qa/classes" "$qa/adapter/android/content/res"
JUNIT_JAR=${JUNIT_JAR:-$qa/junit.jar}
HAMCREST_JAR=${HAMCREST_JAR:-$qa/hamcrest.jar}
JSON_JAR=${JSON_JAR:-$qa/json.jar}
fetch(){
  [ -s "$2" ] || curl --fail --silent --show-error --location --retry 3 "$1" -o "$2"
}
fetch https://repo.maven.apache.org/maven2/junit/junit/4.13.2/junit-4.13.2.jar "$JUNIT_JAR"
fetch https://repo.maven.apache.org/maven2/org/hamcrest/hamcrest-core/1.3/hamcrest-core-1.3.jar "$HAMCREST_JAR"
fetch https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar "$JSON_JAR"
# Adapt only Android asset-file IO; compile the actual production CalendarData
# and every actual date/hymn module with ordinary JVM org.json.
cat > "$qa/adapter/android/content/Context.java" <<'JAVA'
package android.content;
public class Context {
    public android.content.res.AssetManager getAssets(){return new android.content.res.AssetManager();}
}
JAVA
cat > "$qa/adapter/android/content/res/AssetManager.java" <<'JAVA'
package android.content.res;
public class AssetManager {
    public java.io.InputStream open(String filename)throws java.io.IOException{
        return java.nio.file.Files.newInputStream(
            java.nio.file.Path.of(System.getProperty("calendar.assets"),filename));
    }
}
JAVA
main=(CalendarMath CalendarStyle ChurchDate CalendarData TextCorrections DayAppearance CommemorationUi
      MonthGrid LiturgicalCalendar FeastNames Menologion2019 TypikonRules SundayCycle MeetingCycle
      SaintCoincidences FixedLectionary LectionaryCycle ServiceRank PsalterCycle
      AnnunciationCycle AnnunciationHolyWeek AnnunciationPaschal FeastIcon
      HymnCycle HymnAccents CommonMenaion MenaionHymns KatavasiaCycle LiturgyChants SundayStichera ServiceTexts)
unit=(PsalterReadingsTest CommemorationUiTest HymnCycleTest HymnAccentsTest CommonMenaionTest MenaionHymnsTest
      KatavasiaCycleTest LiturgyChantsTest SundaySticheraTest ApostleHymnsTest FixedHymnsTest PsalmSelectionTest ServiceTextsTest)
files=("$qa/adapter/android/content/Context.java" "$qa/adapter/android/content/res/AssetManager.java" audit/BilingualCalendarLinksAudit.java)
classes=()
for c in "${main[@]}"; do files+=("$src/$c.java"); done
for c in "${unit[@]}"; do files+=("$tests/$c.java"); classes+=("com.shlemko.upckpcalendar.$c"); done
cp="$qa/classes:$JUNIT_JAR:$HAMCREST_JAR:$JSON_JAR"
javac -encoding UTF-8 -cp "$cp" -d "$qa/classes" "${files[@]}"
java -Xmx512m -ea -cp "$cp" org.junit.runner.JUnitCore "${classes[@]}"
java -Xmx512m -ea -Dcalendar.assets="$PWD/app/src/main/assets" -cp "$cp" com.shlemko.upckpcalendar.BilingualCalendarLinksAudit
