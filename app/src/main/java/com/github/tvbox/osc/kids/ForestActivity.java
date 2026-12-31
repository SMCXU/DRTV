package com.github.tvbox.osc.kids;

import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.github.tvbox.osc.R;
import com.github.tvbox.osc.util.RemoteFeedback;
import com.bumptech.glide.Glide;

/** Coordinates use a 1600 x 900 design surface, letterboxed on wider screens. */
abstract class ForestActivity extends AppCompatActivity {
    static final int MINT=0xff9ef1c8, CREAM=0xfffff9e9, GOLD=0xffffdf78, INK=0xff08282b;
    FrameLayout stage;
    private Bitmap sheet;
    private float scale;
    private View target;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(null);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        immersive();
        android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
        scale=Math.min(metrics.widthPixels/1600f,metrics.heightPixels/900f);
        FrameLayout root=new FrameLayout(this);
        root.setBackgroundColor(INK);
        stage=new FrameLayout(this);
        root.addView(stage,new FrameLayout.LayoutParams(px(1600),px(900),Gravity.CENTER));
        setContentView(root);
        sheet=BitmapFactory.decodeResource(getResources(),R.drawable.kids_forest);
    }

    void immersive() { getWindow().getDecorView().setSystemUiVisibility(5894); }
    @Override public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if(has) immersive();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        return RemoteFeedback.dispatch(this,getCurrentFocus(),event,super::dispatchKeyEvent);
    }

    int px(int n) {return Math.round(n*scale);}
    <T extends View> T put(T v,int x,int y,int w,int h) {
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(px(w),px(h));
        p.leftMargin=px(x); p.topMargin=px(y);
        stage.addView(v,p);
        return v;
    }

    GradientDrawable shape(int color,int radius) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color); d.setCornerRadius(px(radius));
        return d;
    }
    View panel(int x,int y,int w,int h,int color,int radius) {
        View v=put(new View(this),x,y,w,h);
        v.setBackground(shape(color,radius));
        return v;
    }

    View art(int index,int x,int y,int w,int h) {
        int a=sheet.getWidth()/2,b=sheet.getHeight()/2;
        int left=index%2*a, top=index/2*b;
        Rect crop=new Rect(left+2,top+2,left+a-2,top+b-2);
        if(w==65)crop.set(a*45/100,b/10,a*85/100,b*81/100);
        return put(new View(this) {
            final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
            @Override protected void onDraw(Canvas c) {
                c.drawBitmap(sheet,crop,new Rect(0,0,getWidth(),getHeight()),paint);
            }
        },x,y,w,h);
    }
    void gradient(int y,int h,GradientDrawable.Orientation direction,int... colors) {
        put(new View(this),0,y,1600,h).setBackground(new GradientDrawable(direction,colors));
    }
    void scene(int index) {
        stage.removeAllViews();
        target=null;
        stage.setBackgroundColor(INK);
        if(index<0) {
            gradient(0,900,GradientDrawable.Orientation.TL_BR,0xff225949,INK,0xff061e26);
            return;
        }
        art(index,0,0,1600,900);
        gradient(0,900,GradientDrawable.Orientation.LEFT_RIGHT,0xff06272b,0xd0082a2b,0x09051d21,0);
        gradient(540,360,GradientDrawable.Orientation.BOTTOM_TOP,0xed061e26,0);
    }
    TextView label(String s,int size,int color) {
        TextView v=new TextView(this);
        v.setText(s); v.setTextColor(color); v.setGravity(Gravity.CENTER_VERTICAL);
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX,px(size));
        v.setEllipsize(TextUtils.TruncateAt.END); v.setMaxLines(1);
        v.getPaint().setFakeBoldText(size>=29);
        return v;
    }
    TextView text(String s,int x,int y,int w,int h,int size,int color) {
        return put(label(s,size,color),x,y,w,h);
    }
    TextView center(String s,int x,int y,int w,int h,int size,int color) {
        TextView v=text(s,x,y,w,h,size,color); v.setGravity(Gravity.CENTER); return v;
    }
    void header(String title) {
        View avatar=art(0,79,45,65,65);
        avatar.setBackground(shape(INK,32));
        if(android.os.Build.VERSION.SDK_INT>=21) avatar.setClipToOutline(true);
        text(title,165,42,850,70,32,CREAM);
    }
    void footer(String msg) { text(msg,80,815,1450,60,24,0xffc0ded5); }
    void focus(View v) {
        target=v;
        v.post(()->{if(target==v && v.isShown())v.requestFocusFromTouch();});
    }
    void style(TextView v,boolean focused) {
        boolean selected=v.isSelected();
        GradientDrawable bg=shape(selected?0xff285c4c:0xf01b4442,24);
        if(focused) {
            bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xfffff2aa,0xffffc449});
            bg.setCornerRadius(px(24));
            bg.setStroke(px(4),0xfffff3c9);
        } else bg.setStroke(px(2),selected?MINT:0x30ffffff);
        v.setBackground(bg);
        v.setTextColor(focused?0xff31270e:selected?MINT:CREAM);
        float s=focused?1.035f:1f;
        v.animate().scaleX(s).scaleY(s).setDuration(110).start();
    }
    TextView control(String title,boolean selected,Runnable action) {
        TextView v=label(title,29,CREAM);
        v.setId(View.generateViewId()); v.setSingleLine(); v.setGravity(Gravity.CENTER); v.setFocusable(true); v.setSelected(selected);
        v.setPadding(px(10),0,px(10),0);
        v.setOnFocusChangeListener((a,f)->style(v,f));
        v.setOnClickListener(a->action.run());
        style(v,false);
        return v;
    }
    TextView button(String title,int x,int y,int w,int h,Runnable action) {
        return put(control(title,false,action),x,y,w,h);
    }
    LinearLayout strip(int x,int y,int w,int h,boolean horizontal) {
        FrameLayout scroll=horizontal?new HorizontalScrollView(this):new ScrollView(this);
        scroll.setFocusable(false); scroll.setClipToPadding(false);
        scroll.setClipChildren(false);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout list=new LinearLayout(this);
        list.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        list.setClipChildren(false);
        list.setClipToPadding(false);
        list.setPadding(px(16),px(10),px(16),px(10));
        scroll.addView(list);
        put(scroll,x,y,w,h);
        return list;
    }
    void append(LinearLayout list,View v,int w,int h) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(px(w),px(h));
        if(list.getOrientation()==LinearLayout.HORIZONTAL)p.rightMargin=px(24);
        else p.bottomMargin=px(17);
        list.addView(v,p);
    }
    View card(String name,String url,Runnable click) {
        FrameLayout card=new FrameLayout(this);
        card.setFocusable(true);
        card.setOnClickListener(v->click.run());
        card.setPadding(px(8),px(8),px(8),px(8));
        card.setBackground(shape(0xff205247,22));
        ImageView image=new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        card.addView(image);
        Glide.with(this).load(url).centerCrop().into(image);
        TextView title=label(name,27,CREAM);
        title.setPadding(px(16),0,px(16),0);
        title.setBackgroundColor(0xe3072427);
        card.addView(title,new FrameLayout.LayoutParams(-1,px(60),Gravity.BOTTOM));
        card.setOnFocusChangeListener((v,f)->{
            v.setBackground(shape(f?GOLD:0xff205247,22));
            title.setTextColor(f?GOLD:CREAM);
            float s=f?1.05f:1f; v.animate().scaleX(s).scaleY(s).setDuration(120).start();
        });
        return card;
    }
    void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }
}
