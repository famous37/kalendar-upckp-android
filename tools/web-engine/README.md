# Shared Android calendar engine

The Pages workflow checks out the exact Android 4.2.4-r2 commit 98f801ef0c1b57292be25f1f344f45f19c9dd629. The 23 selected Java files are copied by prepare.py (the fasting-label translator visibility and equivalent Locale constructor are adapted for TeaVM), and TeaVM compiles them to an offline JavaScript module. The adapter records Android's existing LiturgicalDetails UI rows and fasting guidance; it does not replace the rubrics with a second algorithm. Data, article and icon inventory come from the same source commit. Android-only operating-system services such as home-screen widgets and scheduled WorkManager reminders are not browser features.

The Pages workflow must pass the JS unit tests, engine regression test and Playwright responsive/offline tests before deployment. To update the shared engine, advance the pinned Android commit and rerun the full workflow.

The web build compiles CalendarPrintPdf, PrintCredits and the calculation methods of FeastCalculator. WebGraphics adapts the Android canvas and line layout to PDFKit in a dedicated worker. The Android template controls page geometry, artwork choice, decoration and pagination. Browser font metrics and line breaking can differ from Android StaticLayout. Test PDF output before updating PDFKit because glyph metrics depend on its embedded font interface.
