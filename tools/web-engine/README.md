# Shared Android calendar engine

The Pages workflow checks out the exact Android 4.2.2 commit 26f84817144eb6d622da700704203f18234cb34d. The 23 selected Java files are copied by prepare.py (the fasting-label translator visibility and equivalent Locale constructor are adapted for TeaVM), and TeaVM compiles them to an offline JavaScript module. The adapter records Android's existing LiturgicalDetails UI rows and fasting guidance; it does not replace the rubrics with a second algorithm. Data, article and icon inventory come from the same source commit. Android-only operating-system services such as home-screen widgets and scheduled WorkManager reminders are not browser features.

The Pages workflow must pass the JS unit tests, engine regression test and Playwright responsive/offline tests before deployment. To update the shared engine, advance the pinned Android commit and rerun the full workflow.
