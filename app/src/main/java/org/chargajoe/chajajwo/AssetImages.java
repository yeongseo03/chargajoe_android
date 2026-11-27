package org.chargajoe.chajajwo;

import android.content.Context;
import android.graphics.*;
import android.util.LruCache;
import android.widget.ImageView;
import org.json.JSONObject;

/** Bundled iOS originals, bounded decoding and memory cache. */
final class AssetImages {
    private static final LruCache<String,Bitmap> CACHE=new LruCache<String,Bitmap>(12*1024*1024){protected int sizeOf(String k,Bitmap b){return b.getByteCount();}};
    private static JSONObject media;
    static Bitmap bitmap(Context c,String name,int maxPixels){
        String key=name+":"+maxPixels;Bitmap existing=CACHE.get(key);if(existing!=null)return existing;
        try{if(media==null)media=PlaceDirectory.object(c,"ios-media.json");JSONObject entry=media.optJSONObject(name);if(entry==null)return null;String path=entry.getString("path");
            BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(java.io.InputStream in=c.getAssets().open(path)){BitmapFactory.decodeStream(in,null,o);}
            o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>Math.max(1,maxPixels)*2)o.inSampleSize*=2;o.inJustDecodeBounds=false;
            Bitmap b;try(java.io.InputStream in=c.getAssets().open(path)){b=BitmapFactory.decodeStream(in,null,o);}if(b!=null)CACHE.put(key,b);return b;
        }catch(Exception e){return null;}
    }
    static ImageView view(UiActivity a,String name,int height,boolean crop){ImageView image=new ImageView(a);image.setAdjustViewBounds(!crop);image.setScaleType(crop?ImageView.ScaleType.CENTER_CROP:ImageView.ScaleType.FIT_CENTER);image.setImageBitmap(bitmap(a,name,a.dp(Math.max(height,400))));image.setBackground(a.shape(UiActivity.WHITE,16));image.setClipToOutline(true);image.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);return image;}
}
