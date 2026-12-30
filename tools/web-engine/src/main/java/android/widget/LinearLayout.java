package android.widget;
import java.util.ArrayList;
public final class LinearLayout {
    public final ArrayList<TextView> rows=new ArrayList<>();
    public void addView(TextView view){rows.add(view);}
}
