package org.chargajoe.chajajwo;

import android.opengl.*;
import android.widget.ImageView;
import android.view.View;
import com.google.ar.core.*;
import java.nio.*;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** Optional ARCore camera and a one-metre world anchor, matching iOS's no-target mode.
 * The pinned TreasureTargets group is empty; proximity discovers the chest on both OSes.
 */
final class ArTreasureCamera extends GLSurfaceView implements GLSurfaceView.Renderer {
    private final TreasureActivity activity;private volatile Session session;private Anchor anchor;private volatile boolean running;private boolean wanted,installRequested;private int availabilityRetries;private final Runnable retry=()->{if(wanted)resume();};private int texture,program,width=1,height=1;ImageView chest;
    private final FloatBuffer vertices=buffer(new float[]{-1,-1,1,-1,-1,1,1,1}),uv=buffer(new float[8]);
    private final float[] view=new float[16],projection=new float[16],vp=new float[16],point=new float[4];
    ArTreasureCamera(TreasureActivity a){super(a);activity=a;setEGLContextClientVersion(2);setPreserveEGLContextOnPause(true);setRenderer(this);setAlpha(0);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
    static FloatBuffer buffer(float[] values){FloatBuffer b=ByteBuffer.allocateDirect(values.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();b.put(values).position(0);return b;}
    void resume(){wanted=true;if(running)return;try{
        ArCoreApk.Availability available=ArCoreApk.getInstance().checkAvailability(activity);if(available.isTransient()&&availabilityRetries++<25){removeCallbacks(retry);postDelayed(retry,200);return;}if(!available.isSupported())return;
        if(session==null){ArCoreApk.InstallStatus result=ArCoreApk.getInstance().requestInstall(activity,!installRequested);if(result==ArCoreApk.InstallStatus.INSTALL_REQUESTED){installRequested=true;return;}session=new Session(activity);Config config=new Config(session);config.setFocusMode(Config.FocusMode.AUTO);session.configure(config);}
        session.resume();running=true;onResume();
    }catch(Exception e){android.util.Log.i("CampusTreasure","AR unavailable: "+e.getClass().getSimpleName());setAlpha(0);}}
    void pause(){wanted=false;removeCallbacks(retry);if(!running)return;onPause();running=false;if(session!=null)session.pause();}
    void close(){pause();if(anchor!=null){anchor.detach();anchor=null;}if(session!=null){session.close();session=null;}}
    @Override public void onSurfaceCreated(GL10 gl,EGLConfig config){int[] ids=new int[1];GLES20.glGenTextures(1,ids,0);texture=ids[0];GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,texture);GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_LINEAR);GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,GLES20.GL_TEXTURE_MAG_FILTER,GLES20.GL_LINEAR);GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,GLES20.GL_TEXTURE_WRAP_S,GLES20.GL_CLAMP_TO_EDGE);GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,GLES20.GL_TEXTURE_WRAP_T,GLES20.GL_CLAMP_TO_EDGE);
        String vertex="attribute vec2 position;attribute vec2 texcoord;varying vec2 uv;void main(){gl_Position=vec4(position,0.0,1.0);uv=texcoord;}";
        String fragment="#extension GL_OES_EGL_image_external : require\nprecision mediump float;uniform samplerExternalOES camera;varying vec2 uv;void main(){gl_FragColor=texture2D(camera,uv);}";
        program=GLES20.glCreateProgram();GLES20.glAttachShader(program,shader(GLES20.GL_VERTEX_SHADER,vertex));GLES20.glAttachShader(program,shader(GLES20.GL_FRAGMENT_SHADER,fragment));GLES20.glLinkProgram(program);
    }
    int shader(int type,String code){int shader=GLES20.glCreateShader(type);GLES20.glShaderSource(shader,code);GLES20.glCompileShader(shader);return shader;}
    @Override public void onSurfaceChanged(GL10 gl,int w,int h){width=w;height=h;GLES20.glViewport(0,0,w,h);}
    @Override public void onDrawFrame(GL10 gl){GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);Session current=session;if(current==null||!running)return;try{
        current.setDisplayGeometry(activity.getWindowManager().getDefaultDisplay().getRotation(),width,height);current.setCameraTextureName(texture);Frame frame=current.update();if(frame.getTimestamp()==0)return;
        vertices.position(0);uv.position(0);frame.transformCoordinates2d(Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES,vertices,Coordinates2d.TEXTURE_NORMALIZED,uv);vertices.position(0);uv.position(0);
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);GLES20.glUseProgram(program);int pos=GLES20.glGetAttribLocation(program,"position"),tex=GLES20.glGetAttribLocation(program,"texcoord");GLES20.glEnableVertexAttribArray(pos);GLES20.glEnableVertexAttribArray(tex);GLES20.glVertexAttribPointer(pos,2,GLES20.GL_FLOAT,false,0,vertices);GLES20.glVertexAttribPointer(tex,2,GLES20.GL_FLOAT,false,0,uv);GLES20.glActiveTexture(GLES20.GL_TEXTURE0);GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,texture);GLES20.glUniform1i(GLES20.glGetUniformLocation(program,"camera"),0);GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4);GLES20.glDisableVertexAttribArray(pos);GLES20.glDisableVertexAttribArray(tex);
        Camera camera=frame.getCamera();if(camera.getTrackingState()!=TrackingState.TRACKING)return;if(anchor==null)anchor=current.createAnchor(camera.getPose().compose(Pose.makeTranslation(0,-.05f,-1)));
        camera.getViewMatrix(view,0);camera.getProjectionMatrix(projection,0,.1f,100);Matrix.multiplyMM(vp,0,projection,0,view,0);float[] xyz=anchor.getPose().getTranslation();Matrix.multiplyMV(point,0,vp,0,new float[]{xyz[0],xyz[1],xyz[2],1},0);float depth=point[3],x=point[0]/depth,y=point[1]/depth,scale=Math.max(.15f,Math.min(3f,width*projection[0]*.30f/(2*depth*activity.dp(190))));
        activity.runOnUiThread(()->{if(!running||activity.isDestroyed())return;setAlpha(1);if(chest!=null){chest.setVisibility(depth>.1&&Math.abs(x)<1.5&&Math.abs(y)<1.5?View.VISIBLE:View.INVISIBLE);chest.setTranslationX(x*width/2);chest.setTranslationY(-y*height/2);chest.setScaleX(scale);chest.setScaleY(scale);}});
    }catch(Exception e){android.util.Log.w("CampusTreasure","AR frame unavailable: "+e.getClass().getSimpleName());}}
}
