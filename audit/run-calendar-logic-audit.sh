#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
src=app/src/main/java/com/shlemko/upckpcalendar
tests=app/src/test/java/com/shlemko/upckpcalendar
qa=$(mktemp -d)
trap 'rm -rf "$qa"' EXIT
mkdir -p "$qa/classes"
main=(CalendarMath CalendarStyle MonthGrid LiturgicalCalendar FeastNames Menologion2019 TypikonRules SundayCycle MeetingCycle SaintCoincidences FixedLectionary LectionaryCycle ServiceRank PsalterCycle PsalterOnline AnnunciationCycle AnnunciationHolyWeek AnnunciationPaschal)
standalone=(CalendarFormulaTest FixedLectionaryFormulaTest CivilDateWindowAudit UniversalCalendarAudit)
unit=(PublishedPaschalDatesTest PsalterOnlineTest CalendarStyleTest SourceCalendarParityTest MarkChapterTest MeetingCycleTest SaintCoincidencesTest LectionaryCycleTest PsalterCycleTest AnnunciationCycleTest AnnunciationHolyWeekTest AnnunciationPaschalTest AnnunciationLiturgyTest DormitionFastTest LentenCollisionTest LentenFastRegressionTest ModerateFastRankTest PassionGospelsTest RoyalHoursTest)
files=()
for c in "${main[@]}"; do files+=("$src/$c.java"); done
for c in "${standalone[@]}"; do files+=("$tests/$c.java"); done
javac -encoding UTF-8 -d "$qa/classes" "${files[@]}"
for c in "${standalone[@]}"; do
  echo "::group::$c"
  java -Xmx512m -ea -cp "$qa/classes" "com.shlemko.upckpcalendar.$c"
  echo "::endgroup::"
done
curl --fail --silent --show-error --location --retry 3 https://repo.maven.apache.org/maven2/junit/junit/4.13.2/junit-4.13.2.jar -o "$qa/junit.jar"
curl --fail --silent --show-error --location --retry 3 https://repo.maven.apache.org/maven2/org/hamcrest/hamcrest-core/1.3/hamcrest-core-1.3.jar -o "$qa/hamcrest.jar"
cp="$qa/classes:$qa/junit.jar:$qa/hamcrest.jar"
files=()
classes=()
for c in "${unit[@]}"; do
  files+=("$tests/$c.java")
  classes+=("com.shlemko.upckpcalendar.$c")
done
javac -encoding UTF-8 -cp "$cp" -d "$qa/classes" "${files[@]}"
java -Xmx512m -ea -cp "$cp" org.junit.runner.JUnitCore "${classes[@]}"
