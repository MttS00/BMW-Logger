package it.mappab.logger;

import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import java.util.*;

/** Native chart. Blank values break a line; never interpolates absent measurements. */
final class PlotView extends View {
    interface CursorListener { void onSelected(int index, LogData.Row row); }
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final int ink, muted, grid, accent = 0xff4a9cff, second = 0xffec9852;
    List<LogData.Row> a = Collections.emptyList(), b = Collections.emptyList();
    int ca, cb = -1, selected = -1;
    double minT = 0, maxT = 1, start = 0, end = 1;
    String axis = "s", label = "";
    CursorListener listener;
    boolean touching = false;

    PlotView(Context c, int ink, int muted, int grid) {
        super(c);
        this.ink = ink; this.muted = muted; this.grid = grid;
        setContentDescription("Grafico interattivo dei log. Tocca e trascina per selezionare un campione.");
        setClickable(true);
    }
    void setListener(CursorListener l) { listener = l; }
    void set(List<LogData.Row> a, int col, List<LogData.Row> b, int colB, double max, String axis, String label) {
        setRange(a, col, b, colB, 0, Math.max(1, max), axis, label);
    }
    void setRange(List<LogData.Row> a, int col, List<LogData.Row> b, int colB, double min, double max, String axis, String label) {
        if (this.a != a) selected = -1;
        this.a = a; this.b = b == null ? Collections.emptyList() : b;
        ca = col; cb = colB; minT = min; maxT = Math.max(min + .001, max);
        this.axis = axis; this.label = label; invalidate();
    }
    void selectIndex(int index) {
        selected = index >= 0 && index < a.size() ? index : -1;
        invalidate();
    }
    void window(double left, double fraction) {
        start = Math.max(0, Math.min(.999, left));
        end = Math.min(1, start + Math.max(.001, fraction));
        invalidate();
    }
    double from() { return start==0?minT:minT + (maxT-minT)*start; }
    double to() { return end==1?maxT:minT + (maxT-minT)*end; }
    float d(float x) { return x * getResources().getDisplayMetrics().density; }
    void text(Canvas c, String s, float x, float y, int clr, float size) {
        paint.setColor(clr); paint.setTextSize(d(size)); paint.setStyle(Paint.Style.FILL); c.drawText(s, x, y, paint);
    }
    void touch(float x) {
        float l = d(54), r = getWidth() - d(12);
        if (r <= l) return;
        double f = Math.max(0, Math.min(1, (x-l)/(r-l)));
        int index = GraphSelection.nearest(a, from(), to(), from()+f*(to()-from()));
        if (index < 0) return;
        selected = index;
        if (listener != null) listener.onSelected(index, a.get(index));
        invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touching = true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                touch(e.getX());
                return true;
            case MotionEvent.ACTION_MOVE:
                if (touching) touch(e.getX());
                return true;
            case MotionEvent.ACTION_UP:
                if (touching) touch(e.getX());
                touching = false;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                touching = false;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            default: return touching;
        }
    }
    @Override public boolean performClick() { super.performClick(); return true; }
    static Double value(LogData.Row row, int col) {
        if (col < 0 || col >= row.values.length) return null;
        Double v = row.values[col]; return v != null && Double.isFinite(v) ? v : null;
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float l = d(54), r = getWidth()-d(12), t = d(24), bottom = getHeight()-d(34);
        if (r <= l || bottom <= t) return;
        double from = from(), to = to(), span = Math.max(.001, to-from);
        double min = Double.POSITIVE_INFINITY, max = Double.NEGATIVE_INFINITY;
        for (int series=0; series<2; series++) {
            List<LogData.Row> q = series==0 ? a : b; int col=series==0?ca:cb;
            for (LogData.Row row:q) {
                if (row.t<from||row.t>to) continue;
                Double v=value(row,col); if(v==null) continue;
                min=Math.min(min,v); max=Math.max(max,v);
            }
        }
        boolean hasValues=Double.isFinite(min);
        if (hasValues) {
            if(max==min){max+=1;min-=1;}
            double pad=(max-min)*.05; max+=pad;min-=pad;
        }
        paint.setTextSize(d(12));
        c.save(); c.clipRect(l,0,r,t);
        text(c,label,l,d(16),ink,12); c.restore();
        paint.setStrokeWidth(d(1));
        for(int j=0;j<=4;j++){
            float y=bottom-(bottom-t)*j/4; paint.setColor(grid); c.drawLine(l,y,r,y,paint);
            if(hasValues) text(c,String.format(Locale.ITALY,"%.1f",min+(max-min)*j/4),d(2),y+d(4),muted,10);
        }
        String tf=span<1?"%.2f":span<10?"%.1f":"%.0f";
        for(int j=0;j<=4;j++){
            float xx=l+(r-l)*j/4;
            String val=String.format(Locale.ITALY,tf,from+span*j/4);
            paint.setTextSize(d(10));
            text(c,val,Math.max(l, Math.min(xx-paint.measureText(val)/2,r-paint.measureText(val))),bottom+d(15),muted,10);
        }
        text(c,axis,r-d(28),getHeight()-d(3),muted,10);
        if (!hasValues) text(c,a.isEmpty()?"In attesa di campioni":"Nessun valore per questo parametro",l,t+d(28),muted,12);
        else {
            c.save(); c.clipRect(l-d(2),t-d(2),r+d(2),bottom+d(2));
            for(int series=0;series<2;series++){
                List<LogData.Row> q=series==0?a:b;int col=series==0?ca:cb;
                if(col<0)continue;
                Path path=new Path();boolean open=false;int count=0;float lastX=0,lastY=0;
                for(LogData.Row row:q){
                    Double v=value(row,col);
                    if(row.t<from||row.t>to||v==null){open=false;continue;}
                    float xx=l+(float)((row.t-from)/span)*(r-l),yy=bottom-(float)((v-min)/(max-min))*(bottom-t);
                    if(!open){path.moveTo(xx,yy);open=true;}else path.lineTo(xx,yy);
                    lastX=xx;lastY=yy;count++;
                }
                paint.setColor(series==0?accent:second);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(d(2));c.drawPath(path,paint);paint.setStyle(Paint.Style.FILL);
                if(count==1)c.drawCircle(lastX,lastY,d(3),paint);
            }
            c.restore();
        }
        if(selected>=0 && selected<a.size()){
            LogData.Row row=a.get(selected);
            if(row.t<from||row.t>to)return;
            float x=l+(float)((row.t-from)/span)*(r-l);
            paint.setColor(ink);paint.setStrokeWidth(d(1.5f));c.drawLine(x,t,x,bottom,paint);
            Double v=value(row,ca);
            if(hasValues&&v!=null){
                float y=bottom-(float)((v-min)/(max-min))*(bottom-t);
                paint.setColor(ink);c.drawCircle(x,y,d(5),paint);
                paint.setColor(accent);c.drawCircle(x,y,d(3.5f),paint);
            }
            String s=String.format(Locale.ITALY,"%.3f %s  •  %s",row.t,axis,v==null?"—":String.format(Locale.ITALY,"%.2f",v));
            text(c,s,l,getHeight()-d(3),ink,11);
        }
    }
}
