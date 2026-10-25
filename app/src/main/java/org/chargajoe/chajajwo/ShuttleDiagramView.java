package org.chargajoe.chajajwo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import java.util.List;

/** Draws the operator schematic in its own coordinates, avoiding false GPS precision. */
final class ShuttleDiagramView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private ShuttleTracker.Route route;
    private List<ShuttleTracker.Bus> buses;
    ShuttleDiagramView(Context context){super(context);}
    void setData(ShuttleTracker.Route route,List<ShuttleTracker.Bus> buses){this.route=route;this.buses=buses;invalidate();}
    private float dp(float value){return value*getResources().getDisplayMetrics().density;}
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        canvas.drawColor(Color.rgb(248,251,252));
        if(route==null||route.stops.isEmpty())return;
        double minX=Double.POSITIVE_INFINITY,minY=Double.POSITIVE_INFINITY,maxX=Double.NEGATIVE_INFINITY,maxY=Double.NEGATIVE_INFINITY;
        for(ShuttleTracker.Stop stop:route.stops){minX=Math.min(minX,stop.x);minY=Math.min(minY,stop.y);maxX=Math.max(maxX,stop.x);maxY=Math.max(maxY,stop.y);}
        float left=dp(40),top=dp(35),width=getWidth()-dp(80),height=getHeight()-dp(82);
        float scale=(float)Math.min(width/Math.max(1,maxX-minX),height/Math.max(1,maxY-minY));
        float offsetX=(getWidth()-(float)(maxX-minX)*scale)/2;
        float offsetY=top+(height-(float)(maxY-minY)*scale)/2;
        Path path=new Path();
        for(int i=0;i<route.stops.size();i++){
            ShuttleTracker.Stop s=route.stops.get(i);
            float x=offsetX+(float)(s.x-minX)*scale,y=offsetY+(float)(s.y-minY)*scale;
            if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
        }
        ShuttleTracker.Stop first=route.stops.get(0);
        path.lineTo(offsetX+(float)(first.x-minX)*scale,offsetY+(float)(first.y-minY)*scale);
        paint.setColor(Color.rgb(216,228,235));paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(13));paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);canvas.drawPath(path,paint);
        paint.setColor(Color.rgb(15,127,116));paint.setStrokeWidth(dp(5));canvas.drawPath(path,paint);paint.setStyle(Paint.Style.FILL);
        paint.setTextSize(dp(10));paint.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));
        for(int i=0;i<route.stops.size();i++){
            ShuttleTracker.Stop s=route.stops.get(i);
            float x=offsetX+(float)(s.x-minX)*scale,y=offsetY+(float)(s.y-minY)*scale;
            paint.setColor(Color.WHITE);canvas.drawCircle(x,y,dp(7),paint);
            paint.setColor(Color.rgb(15,127,116));canvas.drawCircle(x,y,dp(4.5f),paint);
            if(i==0||i%Math.max(2,(int)Math.ceil(route.stops.size()/4.0))==0){
                String label=s.name.length()>8?s.name.substring(0,8):s.name;
                float textWidth=paint.measureText(label);
                float tx=s.x<(minX+maxX)/2?x-textWidth-dp(11):x+dp(11);
                tx=Math.max(dp(5),Math.min(getWidth()-textWidth-dp(5),tx));
                paint.setColor(Color.rgb(71,87,96));canvas.drawText(label,tx,y-dp(8),paint);
            }
        }
        if(buses!=null){
            int index=0;
            boolean animating=false;
            for(ShuttleTracker.Bus bus:buses){
                if(android.os.SystemClock.elapsedRealtime()-bus.animationAt<1200)animating=true;
                double[] point=route.point(bus.display(android.os.SystemClock.elapsedRealtime()));
                float x=offsetX+(float)(point[0]-minX)*scale,y=offsetY+(float)(point[1]-minY)*scale;
                // Offset coincident buses slightly so each vehicle remains visible.
                x+=dp((index%3-1)*7);index++;
                paint.setColor(0x330F7F74);canvas.drawCircle(x,y,dp(18),paint);
                paint.setColor(Color.WHITE);canvas.drawCircle(x,y,dp(14),paint);
                paint.setColor(Color.rgb(15,127,116));canvas.drawCircle(x,y,dp(11),paint);
                paint.setColor(Color.WHITE);paint.setTextSize(dp(12));
                String label="버스";canvas.drawText(label,x-paint.measureText(label)/2,y+dp(4),paint);
            }
            if(animating)postInvalidateDelayed(16);
        }
    }
}
