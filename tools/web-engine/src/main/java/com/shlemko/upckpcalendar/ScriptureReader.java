package com.shlemko.upckpcalendar;

/** Compile-only Android UI shim. The web reader binds rows in docs/scripture-reader.mjs. */
final class ScriptureReader {
    private ScriptureReader() {}
    static void bind(MainActivity a, android.widget.TextView view, String text, boolean en) {}
}
