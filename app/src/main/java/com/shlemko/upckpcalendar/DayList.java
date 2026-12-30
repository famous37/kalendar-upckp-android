package com.shlemko.upckpcalendar;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import java.util.List;

/** Only visible memorial rows are bound; header and footer keep the existing calendar actions. */
final class DayList extends RecyclerView {
    private final LinearLayoutManager layout;
    DayList(MainActivity a,View header,List<String> saints,View footer){
        super(a);
        CalendarUi ui=a.ui;
        ChurchDate viewedDate=a.date;
        setTag("day_list");
        int gutter=ui.page().getPaddingLeft();
        setPadding(gutter,0,gutter,0);
        setClipToPadding(false);
        setVerticalScrollBarEnabled(false);
        setItemAnimator(null);
        setPreserveFocusAfterLayout(false);
        setHasFixedSize(true);
        layout=new LinearLayoutManager(a);
        setLayoutManager(layout);
        setAdapter(new Adapter<Holder>(){
            @Override public int getItemCount(){return saints.size()+2;}
            @Override public int getItemViewType(int position){
                return position==0?0:position==getItemCount()-1?2:1;
            }
            @Override public Holder onCreateViewHolder(ViewGroup parent,int type){
                if(type==0 || type==2){
                    View content=type==0?header:footer;
                    if(content.getParent()!=null)((ViewGroup)content.getParent()).removeView(content);
                    content.setLayoutParams(new RecyclerView.LayoutParams(-1,-2));
                    return new Holder(content,null);
                }
                LinearLayout row=ui.column();
                row.setLayoutParams(new RecyclerView.LayoutParams(-1,-2));
                TextView text=ui.reading("",CalendarUi.READING_SP,ui.ink);
                text.setTextIsSelectable(true);
                ui.pad(text,0,8,0,8);
                LinearLayout line=ui.row();
                line.setGravity(android.view.Gravity.CENTER_VERTICAL);
                line.addView(text,ui.flex());
                line.addView(ui.icon(R.drawable.ic_date_jump,ui.accent,"",()->{}),ui.box(48,48));
                row.addView(line,ui.box(-1,-2));
                ui.rule(row);
                return new Holder(row,text);
            }
            @Override public void onBindViewHolder(Holder holder,int position){
                if(holder.text!=null){
                    String saint=saints.get(position-1);
                    holder.text.setText(saint);
                    View add=((ViewGroup)holder.text.getParent()).getChildAt(1);
                    add.setContentDescription(("en".equals(viewedDate.locale.getLanguage())?
                            "Add name day · ":"Додати іменини · ")+saint);
                    add.setOnClickListener(v->PersonalCalendar.addSaint(a,viewedDate,saint));
                }
            }
        });
    }
    private static final class Holder extends ViewHolder{
        final TextView text;
        Holder(View root,TextView text){super(root);this.text=text;}
    }
    void setPanelInsets(int top,int bottom){
        if(getPaddingTop()==top&&getPaddingBottom()==bottom&&!getClipToPadding())return;
        // Relayout after a status-bar or title-size change without hiding
        // the current record beneath the toolbar or losing the saved offset.
        int position=layout.findFirstVisibleItemPosition();
        View anchor=position==NO_POSITION?null:layout.findViewByPosition(position);
        int offset=anchor==null?0:layout.getDecoratedTop(anchor)-getPaddingTop();
        setPadding(getPaddingLeft(),top,getPaddingRight(),bottom);
        setClipToPadding(false);
        if(anchor!=null)layout.scrollToPositionWithOffset(position,offset);
    }
    int firstRow(){return Math.max(0,layout.findFirstVisibleItemPosition());}
    int rowOffset(){
        View row=layout.findViewByPosition(firstRow());
        return row==null?0:layout.getDecoratedTop(row)-getPaddingTop();
    }
    void restore(int position,int offset){
        int max=getAdapter()==null?0:getAdapter().getItemCount()-1;
        layout.scrollToPositionWithOffset(Math.max(0,Math.min(max,position)),offset);
    }
    void showFooter(){
        if(getAdapter()!=null)restore(getAdapter().getItemCount()-1,0);
    }
}
