package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
public class WidgetOwnershipTest {
    @Test public void acceptsOwnedId(){assertTrue(CalendarWidget.ownsWidget(new int[]{4,7},7));}
    @Test public void rejectsForeignId(){assertFalse(CalendarWidget.ownsWidget(new int[]{4,7},8));}
    @Test public void rejectsInvalidId(){assertFalse(CalendarWidget.ownsWidget(new int[]{0,7},0));}
    @Test public void rejectsMissingIds(){assertFalse(CalendarWidget.ownsWidget(null,7));assertFalse(CalendarWidget.ownsWidget(new int[0],7));}
}
