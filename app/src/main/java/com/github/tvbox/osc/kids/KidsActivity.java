package com.github.tvbox.osc.kids;

import com.github.tvbox.osc.util.ContentGuard;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;

import com.github.tvbox.osc.bean.VodInfo;
import com.github.tvbox.osc.kids.KidsStore.Film;
import com.github.tvbox.osc.player.ExoMediaPlayerFactory;
import com.github.tvbox.osc.player.MusicPlaybackService;
import com.github.tvbox.osc.ui.activity.HomeActivity;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import xyz.doikki.videoplayer.player.VideoView;

public final class KidsActivity extends ForestActivity {
    private static final int TASK=Intent.FLAG_ACTIVITY_CLEAR_TASK|Intent.FLAG_ACTIVITY_NEW_TASK;
    private static final ExecutorService passwords=Executors.newSingleThreadExecutor();
    private static Film pending;
    private static int pendingIndex;

    public static void resumeKids(Activity from) {
        from.startActivity(new Intent(from,KidsActivity.class).addFlags(TASK));
    }
    public static void settings(Activity from) {
        from.startActivity(new Intent(from,KidsActivity.class));
    }
    public static void privateAccess(Activity from) {
        if (from == null || KidsStore.active(from)) return;
        if (ContentGuard.unlocked()) {
            ContentGuard.lock();
            Toast.makeText(from,"已锁定",Toast.LENGTH_SHORT).show();
            from.startActivity(new Intent(from,HomeActivity.class).putExtra("useCache",true).addFlags(TASK));
        } else if (new KidsStore(from).configured()) {
            from.startActivity(new Intent(from, KidsActivity.class).putExtra("privateAccess",true));
        } else {
            Toast.makeText(from,"请先在儿童模式中设置家长密码",Toast.LENGTH_SHORT).show();
        }
    }

    public static void approve(Activity from,VodInfo info,String source) {
        if (info != null && ContentGuard.restricted(source,info.id,info.tid,info.type,info.name)) {
            Toast.makeText(from,"此影片不能加入小影院",Toast.LENGTH_SHORT).show();
            return;
        }
        List<VodInfo.VodSeries> list=info==null||info.seriesMap==null?null:info.seriesMap.get(info.playFlag);
        if(list==null||list.isEmpty()||source==null||info.id==null) {
            Toast.makeText(from,"请先选择播放线路",Toast.LENGTH_SHORT).show(); return;
        }
        Film f=new Film();
        f.name=info.name; f.id=info.id; f.source=source; f.line=info.playFlag; f.cover=info.pic;
        for(VodInfo.VodSeries episode:list) {
            f.episodes.add(new VodInfo.VodSeries(episode.name,episode.url));
        }
        pending=f;
        pendingIndex=Math.max(0,Math.min(info.playIndex,list.size()-1));
        from.startActivity(new Intent(from,KidsActivity.class).putExtra("approve",true));
    }

    private enum Page {WELCOME, HOME, DETAIL, VIDEO, REST, PIN, RECOVERY, PARENT, CHOOSE, APPROVE}
    private Page page;
    private KidsStore store;
    private boolean active, likedOnly, foreground, busy;
    private Film candidate, film;
    private int candidateIndex, episode, tab, generation;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private TextView timeText;
    private String digits="", firstPin;
    private boolean recovering;
    private TextView dots;
    private Runnable pinCancel, pinSuccess;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store=new KidsStore(this);
        store.update(0);
        active=KidsStore.active(this);
        if(active) {
            welcome();
        } else if(getIntent().getBooleanExtra("privateAccess",false)) {
            if (!store.configured()) { finish(); return; }
            authorize(() -> {
                ContentGuard.unlock();
                toast("仅本次开放，离开应用自动锁定");
                finish();
            }, this::finish);
        } else if(getIntent().getBooleanExtra("approve",false)) {
            candidate=pending; pending=null; candidateIndex=pendingIndex;
            if(candidate==null){finish();return;}
            authorize(this::approval,this::finish);
        } else if(store.configured()) {
            landing();
        } else authorize(()->parent(0),this::finish);
    }

    private void screen(Page next,int art) {
        generation++; page=next; timeText=null;
        scene(art);
        if(next!=Page.PIN && next!=Page.RECOVERY)
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    private void landing() {
        screen(Page.WELCOME,0); header("多肉的小影院");
        text("多肉的小影院",85,278,825,116,82,CREAM);
        text("奶糖在森林里等你哦！",90,405,760,68,34,MINT);
        focus(button("▶  进入小影院",90,530,300,85,()->switchMode(true)));
        button("家长中心",425,530,238,85,()->authorize(()->parent(0),this::landing));
        footer("左右选择　　确定进入　　返回设置");
    }
    private void switchMode(boolean kids) {
        if (kids) ContentGuard.lock();
        if(!store.prefs.edit().putBoolean("active",kids).commit()){toast("保存失败，请重试");return;}
        stopService(new Intent(this,MusicPlaybackService.class));
        if(kids) resumeKids(this);
        else startActivity(new Intent(this,HomeActivity.class).putExtra("useCache",true).addFlags(TASK));
    }
    private void welcome() {
        screen(Page.WELCOME,0); header("多肉的小影院");
        text("多肉的小狗  ·  森林放映员",88,254,760,62,30,MINT);
        text("我是奶糖！",82,320,760,130,100,CREAM);
        text("多肉，快来跟我击个掌！",88,469,750,56,32,CREAM);
        text("今天，想和我去哪儿探险？",88,526,750,56,32,CREAM);
        focus(button("▶  出发啦",92,640,234,88,()->home(null)));
    }
    private void parents() {
        likedOnly=false;
        authorize(()->parent(0),()->home(null));
    }
    private void home(String restore) {
        String reason=store.blocked();
        if(reason!=null){rest(reason);return;}
        screen(Page.HOME,-1);
        art(0,464,0,1136,639);
        gradient(0,640,GradientDrawable.Orientation.LEFT_RIGHT,0xff103834,0xfe103834,0x00103834,0);
        gradient(406,240,GradientDrawable.Orientation.BOTTOM_TOP,INK,0);
        panel(0,638,1600,262,INK,0);
        header("多肉的小影院");
        center("今天还剩 "+minutes()+" 分钟",980,44,320,70,27,MINT).setBackground(shape(INK,35));
        TextView manage=button("家长中心",1325,44,194,70,this::parents);
        List<Film> list=store.films();
        text("多肉，今天想看什么？",86,162,750,54,30,MINT);
        if(list.isEmpty()) {
            text("等你来选片",80,236,820,110,78,CREAM);
            text("请家长在普通模式的影片详情页",87,366,820,58,32,CREAM);
            text("选择「加入小影院」。",87,429,820,58,32,CREAM);
            focus(manage);
        } else {
            Film last=list.get(0);
            text(last.name,82,218,785,105,68,CREAM);
            int pos=store.prefs.getInt("ep"+last.key(),0);
            text(last.episodes.get(pos).name+"　·　共 "+last.episodes.size()+" 集",87,329,735,64,30,CREAM);
            TextView play=button("▶  "+(store.prefs.getLong("pos"+last.key(),0)>0?"接着看":"开始看"),90,423,236,80,()->play(last,pos));
            TextView likes=button(likedOnly?"全部影片":"♡  我喜欢的",360,423,255,80,()->{likedOnly=!likedOnly;home("likes");});
            play.setNextFocusUpId(manage.getId());
            likes.setNextFocusUpId(manage.getId());
            manage.setNextFocusDownId(play.getId());
            focus("likes".equals(restore)?likes:play);
            text(likedOnly?"我喜欢的":"我的片单",80,536,900,56,36,CREAM);
            LinearLayout row=strip(66,595,1470,219,true);
            for(Film f:list) {
                if(likedOnly&&!store.prefs.getBoolean("like"+f.key(),false))continue;
                View c=card(f.name,f.cover,()->detail(f,-1));
                append(row,c,340,190);
                if(f.key().equals(restore))focus(c);
            }
            if(row.getChildCount()==0)text("还没有喜欢的影片，在详情页按「喜欢」吧。",85,640,1240,74,30,MINT);
        }
        text("方向键移动　　确定选择　　菜单键进入家长验证",80,815,1100,60,24,0xffc0ded5);
        button("退出应用",1300,811,218,74,this::finish);
    }
    private long minutes(){return (store.remaining()+59999)/60000;}
    private void detail(Film f,int index) {
        screen(Page.DETAIL,3); film=f;
        header("我的片单");
        episode=index<0?store.prefs.getInt("ep"+f.key(),0):index;
        text("家长精选　·　共 "+f.episodes.size()+" 集",86,170,815,58,30,MINT);
        text(f.name,80,238,780,114,70,CREAM);
        text(f.episodes.get(episode).name,86,365,690,58,32,CREAM);
        boolean resume=store.prefs.getLong("pos"+f.key(),0)>0&&store.prefs.getInt("ep"+f.key(),0)==episode;
        focus(button(resume?"▶  接着看":"▶  播放",91,466,242,82,()->play(f,episode)));
        String like="like"+f.key();
        TextView likeButton=button(store.prefs.getBoolean(like,false)?"♥  已喜欢":"♡  喜欢",370,466,216,82,()->{
            boolean on=!store.prefs.getBoolean(like,false);
            store.prefs.edit().putBoolean(like,on).apply();
            ((TextView)stage.findViewWithTag("like")).setText(on?"♥  已喜欢":"♡  喜欢");
        });
        likeButton.setTag("like");
        text("选一集",80,610,840,60,38,CREAM);
        LinearLayout row=strip(66,680,1460,115,true);
        for(int i=0;i<f.episodes.size();i++) {
            final int n=i;
            TextView item=control(f.episodes.get(i).name,i==episode,()->play(f,n));
            append(row,item,159,84);
            if(index==i)focus(item);
        }
        footer("方向键选集　　确定播放　　返回片单");
    }

    private void approval() {
        screen(Page.APPROVE,-1); header("加入多肉的小影院");
        text(candidate.name,87,170,1390,98,58,CREAM);
        text("当前线路　"+candidate.line+"　·　"+candidate.episodes.size()+" 集",90,287,1390,62,32,MINT);
        text("请先确认内容适合孩子。只保存本次选择的直连剧集，不自动加入新集数。",90,390,1410,72,30,CREAM);
        text("重新添加将替换本片的旧授权和进度。第三方视频内容可能变化。",90,460,1410,66,28,CREAM);
        focus(button("取消",90,609,180,81,this::finish));
        button("仅加入 "+candidate.episodes.get(candidateIndex).name,305,609,380,81,()->saveFilm(false));
        button("加入现有 "+candidate.episodes.size()+" 集",720,609,342,81,()->saveFilm(true));
        footer("返回取消　　添加后，在设置中进入儿童模式");
    }
    private boolean direct(String url) {
        if(url==null||!url.matches("(?i)https?://[^\\s]+"))return false;
        String path=Uri.parse(url).getPath();
        return path!=null&&path.toLowerCase(Locale.ROOT).matches(".*\\.(m3u8|mp4|mkv|webm|mov|m4v|mpd|ts)$");
    }
    private void saveFilm(boolean all) {
        List<VodInfo.VodSeries> selected=all?candidate.episodes:Collections.singletonList(candidate.episodes.get(candidateIndex));
        for(VodInfo.VodSeries e:selected) if(!direct(e.url)) {
            toast("含非直连剧集，请改选单集或其他播放线路");return;
        }
        candidate.episodes=new ArrayList<>(selected);
        store.save(candidate);
        toast("已加入多肉的小影院");finish();
    }

    private void authorize(Runnable yes,Runnable no) {
        pinSuccess=yes; pinCancel=no; firstPin=null;
        pin(store.configured()?PinStep.VERIFY:PinStep.CREATE);
    }
    private enum PinStep { VERIFY, CREATE, CONFIRM, RECOVER }
    private PinStep step;
    private void pin(PinStep mode) {
        step=mode;
        String title=mode==PinStep.CREATE?"设置四位家长密码":mode==PinStep.CONFIRM?
                "再输入一次密码":mode==PinStep.RECOVER?"输入八位恢复码":"请输入家长密码";
        screen(Page.PIN,0);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        panel(0,0,1600,900,0xcc021d21,0);
        panel(434,45,732,810,0xff103938,35);
        digits=""; recovering=mode==PinStep.RECOVER;
        center(title,470,78,660,70,39,CREAM);
        dots=center("",460,157,680,68,38,MINT); showDots();
        for(int i=0;i<12;i++) {
            int n=i;
            String t=n==9?"取消":n==11?"退格":String.valueOf((n+1)%11);
            TextView v=button(t,498+n%3*210,260+n/3*116,182,91,()->{
                if(n==9)onBackPressed();
                else if(n==11)erase();
                else digit(t);
            });
            if(n==4)focus(v);
        }
        if(mode==PinStep.VERIFY)
            button("使用恢复码",656,737,288,72,()->pin(PinStep.RECOVER));
        else center("方向键选择数字，按确定输入",480,729,640,72,24,CREAM);
    }
    private void erase() {
        if(!busy&&!digits.isEmpty()){digits=digits.substring(0,digits.length()-1);showDots();}
    }
    private void showDots() {
        StringBuilder s=new StringBuilder();
        for(int i=0;i<(recovering?8:4);i++)s.append(i<digits.length()?"●  ":"○  ");
        dots.setText(s);
    }
    private void digit(String d) {
        if(busy)return;
        if(store.locked()>0){toast("请在 "+(store.locked()/1000+1)+" 秒后再试");return;}
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        digits+=d;showDots();
        if(digits.length()<(recovering?8:4))return;
        if(step==PinStep.CREATE) {
            firstPin=digits;pin(PinStep.CONFIRM);return;
        }
        if(firstPin!=null&&!firstPin.equals(digits)) {
            toast("两次密码不同，请重新设置");firstPin=null;pin(PinStep.CREATE);return;
        }
        String value=digits;
        boolean setup=firstPin!=null, recovery=recovering;
        int token=generation;
        busy=true;
        passwords.execute(()->{
            try {
                String code=setup?store.setup(value):null;
                boolean ok=setup||store.verify(value,recovery);
                runOnUiThread(()->{
                    busy=false;
                    if(token!=generation||!foreground||isFinishing())return;
                    if(!ok){digits="";showDots();toast("验证失败，请重试");return;}
                    digits="";
                    if(setup)recoveryCard(code);
                    else if(recovery)pin(PinStep.CREATE);
                    else pinSuccess.run();
                });
            } catch(Exception e) {
                runOnUiThread(()->{busy=false;digits="";showDots();toast("密码处理失败，请重试");});
            }
        });
    }
    private void recoveryCard(String code) {
        screen(Page.RECOVERY,-1);
        firstPin=null;
        center("请单独保存家长恢复码",150,158,1300,90,48,CREAM);
        center(code,150,285,1300,130,88,MINT);
        center("仅显示这一次。忘记密码时可用它重设密码，请不要给孩子看。",150,450,1300,90,30,CREAM);
        focus(button("我已记下",640,612,320,86,pinSuccess));
    }

    private static final String[] TABS={"时间管理","内容片单","播放权限","观看报告","家长密码"};
    private static final String[] KEYS={"daily","session","break","start","end"};
    private static final String[] LABELS={"每日观看额度","单次观看上限","休息间隔","开始时间","结束时间"};
    private void parent(int selected) {
        tab=selected; screen(Page.PARENT,-1); header("家长管理中心");
        store.update(0);
        art(0,80,151,350,197);
        TextView[] tabs=new TextView[TABS.length];
        for(int i=0;i<TABS.length;i++) {
            int n=i;
            TextView b=put(control(TABS[i],i==tab,()->parent(n)),80,366+i*84,350,69);
            tabs[i]=b;
            if(i==tab)focus(b);
        }
        TextView back=button(active?"回到小影院":"进入小影院",954,43,251,73,()->{if(active)home(null);else switchMode(true);});
        TextView exit=button(active?"退出儿童模式":"回到普通模式",1234,43,283,73,()->{if(active)switchMode(false);else finish();});
        panel(475,151,1044,631,0xee123b39,34);
        text(TABS[tab],520,169,905,64,37,CREAM);
        LinearLayout rows=strip(506,247,986,519,false);
        if(tab==0) {
            for(int i=0;i<KEYS.length;i++) {
                int n=i, value=store.limit(KEYS[i]);
                String unit=i<3?value+" 分钟":String.format(Locale.US,"%02d:00",value);
                append(rows,control(LABELS[i]+"　　　　"+unit+"　›",false,()->choose(n)),943,64);
            }
            append(rows,control("本次加时 10 分钟并重置连续观看计时",false,()->{
                store.extend();parent(0);toast("已加时，仍遵守允许观看时段");
            }),943,64);
        } else if(tab==1) {
            append(rows,label("在普通模式的影片详情页选择「加入小影院」",27,MINT),943,62);
            for(Film f:store.films())append(rows,control("移除　"+f.name+"　·　"+f.episodes.size()+" 集",false,()->remove(f)),943,64);
        } else if(tab==2) {
            boolean auto=store.prefs.getBoolean("auto",false);
            append(rows,control("自动连播已批准的剧集　　　"+(auto?"开启":"关闭"),false,()->{
                store.prefs.edit().putBoolean("auto",!auto).apply();parent(2);
            }),943,64);
            append(rows,label("只允许播放片单内的剧集，不自动切换来源。",28,MINT),945,78);
            append(rows,label("儿童模式下关闭直播、全网搜索、弹幕及手机推送。",27,CREAM),945,78);
            append(rows,label("本应用无法限制电视桌面或其他应用。",27,CREAM),945,78);
        } else if(tab==3) {
            Calendar day=Calendar.getInstance();
            java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("yyyyMMdd",Locale.US);
            for(int i=0;i<7;i++,day.add(Calendar.DATE,-1)) {
                String d=fmt.format(day.getTime());
                long total=store.prefs.getLong("day"+d,0)/1000;
                append(rows,label((i==0?"今天":d.substring(4,6)+" 月 "+d.substring(6)+" 日")+"　　　"+total/60+" 分 "+total%60+" 秒",29,i==0?MINT:CREAM),940,53);
            }
        } else {
            append(rows,control("修改密码并生成新恢复码",false,()->{
                pinCancel=()->parent(4);pinSuccess=pinCancel;firstPin=null;pin(PinStep.CREATE);
            }),940,82);
            append(rows,label("修改密码后，原恢复码失效。",28,MINT),940,78);
        }
        tabs[0].setNextFocusUpId(back.getId());
        back.setNextFocusDownId(tabs[tab].getId());
        back.setNextFocusRightId(exit.getId());
        exit.setNextFocusLeftId(back.getId());
        View first=null;
        for(int i=0;i<rows.getChildCount();i++){
            View v=rows.getChildAt(i);
            if(!v.isFocusable())continue;
            v.setNextFocusLeftId(tabs[tab].getId());
            if(first==null)first=v;
        }
        if(first!=null){
            first.setNextFocusUpId(back.getId());
            tabs[tab].setNextFocusRightId(first.getId());
            exit.setNextFocusDownId(first.getId());
        }
        footer("今日已看 "+store.used()/60000+" 分钟　·　还剩 "+minutes()+" 分钟　　　确定修改　　返回离开管理");
    }
    private void remove(Film f) {
        screen(Page.CHOOSE,-1);
        center("从小影院移除这部影片？",150,200,1300,90,50,CREAM);
        center(f.name,150,350,1300,85,36,MINT);
        focus(button("取消",517,537,251,86,()->parent(1)));
        button("确认移除",832,537,251,86,()->{store.remove(f.key());parent(1);});
    }
    private void choose(int field) {
        screen(Page.CHOOSE,-1);
        header(LABELS[field]);
        int[] values=field==0?new int[]{1,5,15,30,45,60,90,120,180}:
            field==1?new int[]{1,5,10,15,20,30,45,60,90,120,180}:
            field==2?new int[]{1,5,10,15,20,30}:new int[24];
        int count=0;
        for(int i=0;i<values.length;i++){
            int v=field<3?values[i]:field==3?i:i+1;
            if(field==3&&v>=store.limit("end")||field==4&&v<=store.limit("start"))continue;
            boolean chosen=v==store.limit(KEYS[field]);
            String title=field<3?v+" 分钟":String.format(Locale.US,"%02d:00",v);
            TextView item=put(control(title,chosen,()->{
                store.prefs.edit().putInt(KEYS[field],v).apply();parent(0);
            }),88+count%5*287,180+count/5*116,255,90);
            if(chosen||count==0)focus(item);
            count++;
        }
        footer("确定保存　　返回取消");
    }
    private void rest(String reason) {
        screen(Page.REST,1);header("休息时间");
        text(reason,82,204,850,99,60,CREAM);
        text("奶糖先睡一会儿，你也去喝口水吧。",86,328,800,70,32,CREAM);
        timeText=text("",85,433,800,90,48,MINT);
        focus(button("好的，先退出",86,607,271,83,this::finish));
        button("找爸爸妈妈",397,607,247,83,this::parents);
        updateRest();
    }
    private void updateRest() {
        if(store.blocked()==null){home(null);return;}
        long sec=(store.rest()+999)/1000;
        timeText.setText(store.remaining()==0?"明天再来找奶糖吧":sec>0?String.format(Locale.US,"%02d:%02d 后再试",sec/60,sec%60):
                String.format(Locale.US,"观看时段  %02d:00 – %02d:00",store.limit("start"),store.limit("end")));
    }

    private VideoView video;
    private boolean running, controls;
    private long started, lastSave;
    private boolean warned;
    private View bar;
    private TextView playKey, clock, info, timeline;
    private final Runnable hide=this::hideControls;

    private void play(Film requested,int index) {
        stopPlayer();
        String block=store.blocked();
        if(block!=null){rest(block);return;}
        Film allowed=store.find(requested.key());
        if(!active||!KidsStore.active(this)||allowed==null||index<0||index>=allowed.episodes.size()){
            home(null);return;
        }
        String url=allowed.episodes.get(index).url;
        if(!direct(url)){toast("请家长重新添加影片");home(null);return;}
        film=allowed; episode=index;
        String k=film.key();
        long resume=store.prefs.getInt("ep"+k,0)==index?store.prefs.getLong("pos"+k,0):0;
        store.prefs.edit().putLong("recent"+k,System.currentTimeMillis()).putInt("ep"+k,index).putLong("pos"+k,resume).apply();
        screen(Page.VIDEO,-1);
        stage.setBackgroundColor(0xff000000);
        int token=generation;
        video=put(new VideoView(this),0,0,1600,900);
        video.setPlayerFactory(ExoMediaPlayerFactory.create());
        video.setFocusable(false);
        info=center("奶糖正在准备影片…",380,378,840,90,35,CREAM);
        info.setBackground(shape(0xdd0b3537,30));
        gradient(0,181,GradientDrawable.Orientation.TOP_BOTTOM,0xdf001617,0);
        text(film.name+"　"+film.episodes.get(index).name,80,43,1035,72,34,CREAM);
        timeText=center("今天还剩 "+minutes()+" 分钟",1197,45,320,65,27,MINT);
        timeText.setBackground(shape(0xde08282b,32));
        gradient(545,355,GradientDrawable.Orientation.BOTTOM_TOP,0xfa021a20,0);
        timeline=button("",78,613,1444,97,()->playKey.requestFocus());
        timeline.setOnFocusChangeListener((v,f)->{
            android.graphics.drawable.GradientDrawable bg=shape(f?0xdd113d3c:0x66001d22,18);
            if(f)bg.setStroke(px(5),GOLD);
            v.setBackground(bg);
        });
        timeline.setBackground(shape(0x66001d22,18));
        timeline.setOnKeyListener((v,key,event)->{
            if(key!=KeyEvent.KEYCODE_DPAD_LEFT&&key!=KeyEvent.KEYCODE_DPAD_RIGHT)return false;
            if(event.getAction()==KeyEvent.ACTION_DOWN)seek(key);
            return true;
        });
        clock=center("",74,617,1450,55,25,CREAM);
        panel(107,675,1386,10,0x88ffffff,5);
        bar=panel(107,675,2,10,MINT,5);
        int buttons=2+(index>0?1:0)+(index+1<film.episodes.size()?1:0);
        int x=(1600-buttons*247+34)/2;
        if(index>0){button("上一集",x,743,213,80,()->play(film,index-1));x+=247;}
        playKey=button("暂停",x,743,213,80,this::toggle);
        x+=247;
        if(index+1<film.episodes.size()){button("下一集",x,743,213,80,()->play(film,index+1));x+=247;}
        button("选集",x,743,213,80,this::episodes);
        timeline.setNextFocusDownId(playKey.getId());
        for(int i=stage.indexOfChild(bar)+1;i<stage.getChildCount();i++)
            stage.getChildAt(i).setNextFocusUpId(timeline.getId());
        controls=true; focus(playKey);
        video.setOnClickListener(v->showControls());
        video.addOnStateChangeListener(new VideoView.SimpleOnStateChangeListener(){
            boolean restored;
            @Override public void onPlayStateChanged(int state) {
                if(token!=generation||video==null)return;
                account();
                running=state==VideoView.STATE_PLAYING||state==VideoView.STATE_BUFFERED;
                if(running){
                    if(!restored&&resume>0)video.seekTo(resume);
                    restored=true;
                    info.setVisibility(View.GONE);
                    playKey.setText("暂停");
                    delayHide();
                } else if(state==VideoView.STATE_PAUSED) {
                    playKey.setText("继续"); showControls();
                } else if(state==VideoView.STATE_ERROR||state==VideoView.STATE_PLAYBACK_COMPLETED) {
                    handler.post(()->{
                        if(token!=generation||video==null)return;
                        boolean complete=state==VideoView.STATE_PLAYBACK_COMPLETED;
                        stopPlayer();
                        if(complete)store.prefs.edit().putLong("pos"+k,0).apply();
                        if(complete&&store.prefs.getBoolean("auto",false)&&index+1<film.episodes.size())play(film,index+1);
                        else {
                            detail(film,index);
                            toast(complete?"这集看完啦":"播放失败，请家长检查已批准的线路");
                        }
                    });
                }
            }
        });
        warned=false;
        started=SystemClock.elapsedRealtime();
        video.setUrl(url); video.start();
    }
    private void delayHide(){handler.removeCallbacks(hide);handler.postDelayed(hide,5500);}
    private void showControls(){
        if(video==null)return;
        if(!controls) {
            for(int i=2;i<stage.getChildCount();i++)stage.getChildAt(i).setVisibility(View.VISIBLE);
            focus(playKey);
        }
        controls=true; delayHide();
    }
    private void hideControls(){
        if(video==null||!running)return;
        controls=false;
        for(int i=2;i<stage.getChildCount();i++)stage.getChildAt(i).setVisibility(View.INVISIBLE);
    }
    private void toggle(){
        if(video==null)return;
        if(running)video.pause();else if(store.blocked()==null)video.resume();
        showControls();
    }
    private void episodes(){stopPlayer();detail(film,episode);}
    private void account() {
        long now=SystemClock.elapsedRealtime();
        if(running&&foreground)store.update(now-started);
        started=now;
    }
    private void savePosition(){
        long position=video.getCurrentPosition();
        if(position>0)store.prefs.edit().putLong("pos"+film.key(),position).apply();
    }
    private void stopPlayer(){
        handler.removeCallbacks(hide);
        if(video==null)return;
        account(); running=false;savePosition();
        VideoView old=video; video=null;old.release();
    }
    private String duration(long millis){
        return String.format(Locale.US,"%02d:%02d",millis/60000,millis/1000%60);
    }
    private final Runnable tick=new Runnable(){
        @Override public void run(){
            if(!foreground)return;
            if(page==Page.REST)updateRest();
            if(video!=null){
                account();
                String reason=store.blocked();
                if(reason!=null){stopPlayer();rest(reason);}
                else {
                    long total=video.getDuration(),current=video.getCurrentPosition();
                    if(total>0){
                        clock.setText(duration(current)+"    /    "+duration(total)+"　　　　聚焦进度条，左右键快进或快退");
                        bar.setScaleX(Math.min(1f,(float)current/total)*px(1386)/Math.max(1,bar.getWidth()));
                        bar.setPivotX(0);
                    }
                    if(SystemClock.elapsedRealtime()-lastSave>5000){savePosition();lastSave=SystemClock.elapsedRealtime();}
                    timeText.setText("今天还剩 "+minutes()+" 分钟");
                    if (!warned && store.remaining()<=30000) {
                        warned=true;
                        toast("今天还剩不到 30 秒，奶糖会帮你保存进度");
                    }
                }
            }
            handler.postDelayed(this,1000);
        }
    };
    private void seek(int key){
        if(video==null||video.getDuration()<=0)return;
        long dest=Math.max(0,Math.min(video.getDuration()-1,video.getCurrentPosition()+
                (key==KeyEvent.KEYCODE_DPAD_RIGHT?10000:-10000)));
        video.seekTo(dest);
        showControls();timeline.requestFocus();
        clock.setText(duration(dest)+"    /    "+duration(video.getDuration()));
    }

    @Override public boolean onKeyDown(int key,KeyEvent event) {
        if(page==Page.PIN) {
            if(key>=KeyEvent.KEYCODE_0&&key<=KeyEvent.KEYCODE_9) {
                if(event.getRepeatCount()==0)digit(String.valueOf(key-KeyEvent.KEYCODE_0));return true;
            }
            if(key==KeyEvent.KEYCODE_DEL){erase();return true;}
        }
        if(page==Page.PARENT&&key==KeyEvent.KEYCODE_MENU){parent(tab);return true;}
        if(page==Page.HOME&&key==KeyEvent.KEYCODE_MENU){parents();return true;}
        if(video!=null){
            delayHide();
            if(key==KeyEvent.KEYCODE_MENU){episodes();return true;}
            if(key==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE){toggle();return true;}
            if(!controls){
                if(key==KeyEvent.KEYCODE_DPAD_RIGHT||key==KeyEvent.KEYCODE_DPAD_LEFT) {
                    seek(key);return true;
                }
                if(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER){toggle();return true;}
                if(key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN){showControls();return true;}
            }
        }
        return super.onKeyDown(key,event);
    }

    @Override public void onBackPressed() {
        if(busy)return;
        switch(page) {
            case PIN: case RECOVERY: pinCancel.run();break;
            case APPROVE: case WELCOME: case REST: finish();break;
            case CHOOSE: parent(tab);break;
            case PARENT: if(active)home(null);else finish();break;
            case HOME: if(likedOnly){likedOnly=false;home("likes");}else finish();break;
            case DETAIL: home(film.key());break;
            case VIDEO: if(controls&&running)hideControls();else episodes();break;
        }
    }
    @Override protected void onResume(){
        super.onResume(); immersive(); foreground=true;
        if(active!=KidsStore.active(this)){finish();return;}
        handler.post(tick);
    }
    @Override protected void onPause(){
        if(video!=null)episodes();
        foreground=false;handler.removeCallbacks(tick);
        if(page==Page.PARENT||page==Page.CHOOSE||page==Page.APPROVE||page==Page.RECOVERY||page==Page.PIN){
            if(active)home(null);else finish();
        }
        super.onPause();
    }
    @Override protected void onDestroy(){
        handler.removeCallbacksAndMessages(null);stopPlayer();super.onDestroy();
    }
}
