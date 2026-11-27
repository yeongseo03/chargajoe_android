package org.chargajoe.chajajwo;

import android.content.Context;
import android.view.*;

/** Wrap measured chips, including large accessibility text. */
final class FlowRow extends ViewGroup {
    final int gap;
    FlowRow(Context context,int spacing){super(context);gap=spacing;}
    @Override protected void onMeasure(int widthSpec,int heightSpec){int width=MeasureSpec.getSize(widthSpec),x=0,y=0,rowHeight=0;for(int i=0;i<getChildCount();i++){View child=getChildAt(i);measureChild(child,widthSpec,heightSpec);int w=Math.min(child.getMeasuredWidth(),width),h=child.getMeasuredHeight();if(x>0&&x+w>width){x=0;y+=rowHeight+gap;rowHeight=0;}x+=w+gap;rowHeight=Math.max(rowHeight,h);}setMeasuredDimension(resolveSize(width,widthSpec),resolveSize(y+rowHeight,heightSpec));}
    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){int width=right-left,x=0,y=0,rowHeight=0;for(int i=0;i<getChildCount();i++){View child=getChildAt(i);int w=Math.min(width,child.getMeasuredWidth()),h=child.getMeasuredHeight();if(x>0&&x+w>width){x=0;y+=rowHeight+gap;rowHeight=0;}child.layout(x,y,x+w,y+h);x+=w+gap;rowHeight=Math.max(rowHeight,h);}}
    @Override protected LayoutParams generateDefaultLayoutParams(){return new LayoutParams(LayoutParams.WRAP_CONTENT,LayoutParams.WRAP_CONTENT);}
}
