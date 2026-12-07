package android.widget;
public final class TextView {
    public final String kind,text;
    public final Runnable action;
    public TextView(String kind,String text){this(kind,text,null);}
    public TextView(String kind,String text,Runnable action){this.kind=kind;this.text=text;this.action=action;}
    public void setAccessibilityHeading(boolean value){}
    public void setTextIsSelectable(boolean value){}
}
