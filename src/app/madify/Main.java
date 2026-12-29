package app.madify;
import android.app.*;import android.content.*;import android.graphics.Bitmap;import android.net.Uri;import android.os.*;
import android.view.*;import android.view.inputmethod.*;import android.webkit.*;import android.widget.*;
import android.graphics.drawable.GradientDrawable;import java.io.*;import java.util.*;import org.json.*;

public class Main extends Activity {
    static final String HOME="about:blank";
    static final String[] EN={"Google","Bing","DuckDuckGo","Brave"};
    static final String[] EU={"https://www.google.com/search","https://www.bing.com/search","https://duckduckgo.com/","https://search.brave.com/search"};
    final ArrayList<WebView> tabs=new ArrayList<WebView>();
    final HashSet<String> blocked=new HashSet<String>();
    WebView web; EditText bar; FrameLayout holder; Button count; ProgressBar prog; LinearLayout root;
    SharedPreferences prefs; ValueCallback<Uri[]> picker; View full; WebChromeClient.CustomViewCallback fullCb;
    volatile boolean adblock=true; boolean priv=false; int theme,accent,bg;
final HashMap<String,String> toHttp=new HashMap<String,String>();final HashSet<String> tried=new HashSet<String>();TextToSpeech tts;
    final HashMap<WebView,Bundle> asleep=new HashMap<WebView,Bundle>(); final HashMap<WebView,String> titles=new HashMap<WebView,String>(), urls=new HashMap<WebView,String>();
    static final String[] TN={"حمم","محيط","غابة","بنفسج","ورد","ذهب","سماء","نعناع","ياقوت","رمادي","AMOLED","فاتح"};
    static final int[] AC={0xffff8a3d,0xff3db8ff,0xff57d977,0xffb07cff,0xffff6fa5,0xffffc83d,0xff7aa2ff,0xff3fe0c0,0xffff5560,0xffb8c0cc,0xffff8a3d,0xffd9530f};
    static final int[] BG={0xff1b1210,0xff0d1620,0xff0f1a12,0xff171024,0xff1f1017,0xff1c170c,0xff10152a,0xff0c1b19,0xff1e0d10,0xff15171a,0xff000000,0xfffaf6f2};

    public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences(prefsName(),0); adblock=prefs.getBoolean("adblock",true);
        new Thread(){public void run(){try{BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open("hosts.txt")));
            HashSet<String> s=new HashSet<String>();String l;while((l=r.readLine())!=null)s.add(l);r.close();
            synchronized(blocked){blocked.addAll(s);}}catch(IOException e){}}}.start();
        theme=priv?3:prefs.getInt("theme",0);accent=AC[theme];bg=BG[theme];int fg=theme==11?0xff222222:0xfff4f4f4;
        getWindow().setStatusBarColor(theme==11?0xff555555:bg);getWindow().setNavigationBarColor(bg);
        root=new LinearLayout(this);root.setOrientation(1);root.setFitsSystemWindows(true);root.setBackgroundColor(bg);
        LinearLayout top=new LinearLayout(this);top.setPadding(dp(10),dp(8),dp(10),dp(6));
        bar=new EditText(this);bar.setSingleLine();bar.setHint(priv?"🕶 "+t("تبويب خفي"):"🔍 "+t("ابحث أو اكتب عنوان"));bar.setTextSize(15);bar.setSelectAllOnFocus(true);
        bar.setTextColor(fg);bar.setHintTextColor(0x88888888|0);bar.setGravity(17);bar.setInputType(0x11);bar.setImeOptions(EditorInfo.IME_ACTION_GO|(priv?0x1000000:0));
        bar.setBackground(round((accent&0xffffff)|0x26000000,24));bar.setPadding(dp(16),dp(10),dp(16),dp(10));
        bar.setOnEditorActionListener(new TextView.OnEditorActionListener(){public boolean onEditorAction(TextView v,int a,KeyEvent e){
            if(e!=null&&e.getAction()!=KeyEvent.ACTION_DOWN)return true;go(bar.getText().toString());return true;}});
        top.addView(bar,new LinearLayout.LayoutParams(0,-2,1));
        prog=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        prog.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        holder=new FrameLayout(this);
        LinearLayout nav=new LinearLayout(this);nav.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        String[] ic=priv?new String[]{"‹","›","⌂","1","☰","🔥"}:new String[]{"‹","›","⌂","1","☰"};
        for(int i=0;i<ic.length;i++){final int k=i;Button x=btn(ic[i]);x.setTextColor(i==2?accent:fg);x.setTextSize(i==3?15:26);
            if(i==3){count=x;}
            x.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
                if(k==0){if(web.canGoBack())web.goBack();else home(web);}else if(k==1)web.goForward();else if(k==2)home(web);else if(k==3)showTabs();else if(k==5)endPrivate();else showMenu();}});
            nav.addView(x,new LinearLayout.LayoutParams(0,dp(52),1));}
        root.addView(top);root.addView(prog,-1,dp(3));root.addView(holder,new LinearLayout.LayoutParams(-1,0,1));root.addView(nav);
        setContentView(root);
        Uri u=getIntent().getData();
        if(!priv&&u==null)for(String x:prefs.getString("session","").split("\n"))if(x.startsWith("http"))newTab(x);
        if(u!=null||tabs.isEmpty())newTab(u==null?null:u.toString());
    }
    protected void onNewIntent(Intent i){if(i.getData()!=null)newTab(i.getData().toString());}
    String prefsName(){return "m";}
    void seen(String u){}
    void more(){}
    String t(String s){return s;}
    String lang(){return "ar";}
    void moved(WebView a,WebView b){}
    int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    GradientDrawable round(int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;}
    void sheet(String title,String[] items,final DialogInterface.OnClickListener on){
        final Dialog d=new Dialog(this);d.requestWindowFeature(1);
        LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(12),dp(14),dp(12),dp(14));l.setBackground(round(theme==11?0xffffffff:blend(bg),24));
        TextView h=new TextView(this);h.setText(title);h.setTextColor(accent);h.setTextSize(19);h.setPadding(dp(12),0,dp(12),dp(8));l.addView(h);
        for(int i=0;i<items.length;i++){final int k=i;TextView t=new TextView(this);t.setText(items[i]);t.setSingleLine();t.setTextSize(16);
            t.setTextColor(theme==11?0xff222222:0xfff4f4f4);t.setPadding(dp(14),dp(13),dp(14),dp(13));
            android.util.TypedValue tv=new android.util.TypedValue();getTheme().resolveAttribute(android.R.attr.selectableItemBackground,tv,true);t.setBackgroundResource(tv.resourceId);
            t.setOnClickListener(new View.OnClickListener(){public void onClick(View v){d.dismiss();on.onClick(d,k);}});l.addView(t);}
        ScrollView sc=new ScrollView(this);sc.addView(l);d.setContentView(sc);
        Window w=d.getWindow();w.setBackgroundDrawableResource(android.R.color.transparent);w.setGravity(80);d.show();w.setLayout(-1,-2);
    }
    int blend(int c){return c+0x0e0e0e;}
    Button btn(String t){Button b=new Button(this,null,android.R.attr.borderlessButtonStyle);b.setText(t);b.setTextSize(20);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(30,0,30,0);return b;}

    class Pull extends WebView{
        float down;boolean drag;
        public Pull(){super(Main.this);}
        public boolean onTouchEvent(MotionEvent e){
            int a=e.getActionMasked();
            if(getScrollY()<=0&&a==MotionEvent.ACTION_DOWN){down=e.getY();drag=true;}
            else if(a==MotionEvent.ACTION_MOVE&&drag){if(e.getY()-down>dp(45)){prog.setVisibility(0);prog.setProgress(60);}}
            else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){
                if(drag&&e.getY()-down>dp(90)){drag=false;reload();return true;}
                drag=false;if(prog.getProgress()<100&&getProgress()==100)prog.setVisibility(4);}
            return super.onTouchEvent(e);}
    }
    static boolean isLocal(String u){String h=Uri.parse(u).getHost();return h==null||h.equals("localhost")||h.startsWith("127.")||h.startsWith("192.168.")||h.startsWith("10.")||h.startsWith("172.16.")||h.endsWith(".local");}
    void newTab(String url){
        final WebView w=!priv?new Pull():new Pull(){
            public InputConnection onCreateInputConnection(EditorInfo e){InputConnection c=super.onCreateInputConnection(e);e.imeOptions|=0x1000000;return c;}};
        WebSettings s=w.getSettings();
        s.setSupportMultipleWindows(false);s.setJavaScriptCanOpenWindowsAutomatically(false);
        if(priv){s.setUserAgentString(s.getUserAgentString().replaceAll("\\(Linux;[^)]*\\)","(Linux; Android 10; K)").replace("Version/4.0 ",""));}
        s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setBuiltInZoomControls(true);s.setDisplayZoomControls(false);
        s.setUseWideViewPort(true);s.setLoadWithOverviewMode(true);if(priv){s.setGeolocationEnabled(false);s.setMixedContentMode(1);s.setSaveFormData(false);adblock=true;
            if(Build.VERSION.SDK_INT<28){s.setDomStorageEnabled(false);s.setCacheMode(2);}}
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        w.setWebViewClient(new WebViewClient(){
            public void onPageStarted(WebView v,String u,Bitmap f){if(v==web){show(u);CookieManager.getInstance().setAcceptThirdPartyCookies(v,!prefs.getBoolean("c3p",true));}v.getSettings().setTextZoom(prefs.getInt("z_"+Uri.parse(u).getHost(),100));}
            public void onPageFinished(WebView v,String u){if(v==web)show(u);if(u.startsWith("http"))add("history",v.getTitle(),u);if(u.startsWith("http"))inject(v,u);}
            public boolean shouldOverrideUrlLoading(WebView v,String u){
                if(u.startsWith("http")){
                    String c=(priv||prefs.getBoolean("clean",true))?clean(u):u;
                    if(c.startsWith("http://")&&(priv||prefs.getBoolean("httpsf",true))&&!isLocal(c)&&!tried.contains(c)){toHttp.put("https://"+c.substring(7),c);c="https://"+c.substring(7);}
                    if(!c.equals(u)){v.loadUrl(c);return true;}
                    return false;}
                if(u.startsWith("tel:")||u.startsWith("mailto:")||u.startsWith("whatsapp:")||u.startsWith("market:"))
                    try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}catch(Exception e){}
                return true;}
            public void onReceivedError(WebView v,int code,String desc,String u){
                if(v==web&&toHttp.containsKey(u)){String h=toHttp.remove(u);if(!tried.contains(h)){tried.add(h);v.loadUrl(h);return;}}}
            public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
                seen(r.getUrl().toString());
                if(!adblock||r.isForMainFrame())return null;
                String h=r.getUrl().getHost();
                synchronized(blocked){while(h!=null&&h.indexOf('.')>0){
                    if(blocked.contains(h))return new WebResourceResponse("text/plain","utf-8",new ByteArrayInputStream(new byte[0]));
                    h=h.substring(h.indexOf('.')+1);}}
                if(prefs.getBoolean("imgs",false)&&!r.isForMainFrame()){String p=r.getUrl().getPath();
                    if(p!=null&&p.toLowerCase(Locale.ENGLISH).matches(".*\\.(png|jpe?g|gif|webp|bmp|avif|svg)$"))return new WebResourceResponse("text/plain","utf-8",new ByteArrayInputStream(new byte[0]));}
                return null;}
        });
        w.setWebChromeClient(new WebChromeClient(){
            public void onProgressChanged(WebView v,int p){if(v==web){prog.setProgress(p);prog.setVisibility(p<100?0:4);}}
            public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){
                if(picker!=null)picker.onReceiveValue(null);picker=cb;
                try{startActivityForResult(p.createIntent(),1);}catch(Exception e){picker=null;return false;}return true;}
            public void onShowCustomView(View v,CustomViewCallback cb){full=v;fullCb=cb;((ViewGroup)getWindow().getDecorView()).addView(v,-1,-1);
                v.setBackgroundColor(0xff000000);getWindow().getDecorView().setSystemUiVisibility(0x1006);}
            public void onHideCustomView(){exitFull();}
        });
        w.setDownloadListener(new DownloadListener(){public void onDownloadStart(String u,String ua,String cd,String mime,long len){download(u,ua,cd,mime);}});
        tabs.add(w);select(w);
        if(url==null)home(w);else w.loadUrl(url);
        int max=prefs.getInt("max",0);if(max>0&&!HOME.equals(url)&&tabs.size()-asleep.size()>max)sleepOthers();
    }
    void select(WebView w){web=w;Bundle st=asleep.remove(w);if(st!=null)w.restoreState(st);holder.removeAllViews();holder.addView(w);count.setText(""+tabs.size());prog.setVisibility(4);show(w.getUrl());}
    void show(String u){bar.setText(u==null||!u.startsWith("http")?"":u);}
    void home(WebView w){
        StringBuilder q=new StringBuilder();String marks=prefs.getString("bookmarks","");
        String all=(marks.length()>0?marks+"\n":"")+"YouTube\thttps://m.youtube.com\nFacebook\thttps://m.facebook.com\nWikipedia\thttps://ar.wikipedia.org\nGitHub\thttps://github.com";
        int n=0;for(String l:all.split("\n")){String[] a=l.split("\t");if(a.length<2||n++>=8)continue;String t=android.text.TextUtils.htmlEncode(a[0]);
            q.append("<a href=\"").append(android.text.TextUtils.htmlEncode(a[1])).append("\"><b>").append(t.length()>0?t.substring(0,1):"•").append("</b><span>").append(t).append("</span></a>");}
        String c=String.format("#%06x",accent&0xffffff),b=String.format("#%06x",bg&0xffffff),f=theme==11?"#222":"#fff";
        w.loadDataWithBaseURL(null,"<html dir="+(lang().equals("ar")?"rtl":"ltr")+"><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'><style>body{margin:0;padding:8vh 18px;background:radial-gradient(circle at 50% 110%,"+c+"55,"+b+" 65%) fixed "+b+";"+wall()+"color:"+f+";font-family:sans-serif;text-align:center}h1{font-size:46px;margin:6px;color:"+c+"}input{box-sizing:border-box;width:100%;padding:15px 20px;border-radius:30px;border:1px solid "+c+"66;background:#8882;color:inherit;font-size:16px}div{display:grid;grid-template-columns:repeat(4,1fr);gap:16px;margin-top:30px}a{color:inherit;text-decoration:none;font-size:12px;overflow:hidden;white-space:nowrap}a b{display:block;margin:0 auto 6px;width:54px;line-height:54px;border-radius:18px;background:"+c+"2e;font-size:22px;color:"+c+"}a span{display:block;overflow:hidden;text-overflow:ellipsis}</style><svg width=150 height=90 viewBox='0 0 150 90'><path d='M5 90L55 25H95L145 90Z' fill='#4a2a24'/><path d='M55 25H95L86 52L78 38L70 62L63 36Z' fill='"+c+"'/><circle cx=68 cy=12 r=6 fill='"+c+"' opacity=.6 /><circle cx=86 cy=7 r=4 fill='"+c+"' opacity=.4 /></svg><h1>Madify</h1><form action='"+EU[priv?2:prefs.getInt("engine",0)]+"'><input name=q placeholder='"+t("ابحث في الويب")+"'></form><div>"+q+"</div>","text/html","utf-8",null);
    }
    static String clean(String u){
        Uri x=Uri.parse(u);String q=x.getEncodedQuery();if(q==null)return u;StringBuilder k=new StringBuilder();
        for(String p:q.split("&"))if(!p.matches("(?i)(utm_[^=]*|fbclid|gclid|dclid|msclkid|igshid|mc_eid|yclid)(=.*)?"))k.append(k.length()>0?"&":"").append(p);
        return k.toString().equals(q)?u:x.buildUpon().encodedQuery(k.length()==0?null:k.toString()).build().toString();}
    void go(String t){
        t=t.trim();if(t.length()==0)return;
        if(!t.startsWith("http://")&&!t.startsWith("https://"))
            t=t.contains(".")&&!t.contains(" ")?"https://"+t:EU[priv?2:prefs.getInt("engine",0)]+"?q="+Uri.encode(t);
        if(t.startsWith("http://")&&(priv||prefs.getBoolean("httpsf",true))&&!isLocal(t)&&!tried.contains(t)){toHttp.put("https://"+t.substring(7),t);t="https://"+t.substring(7);}
        if(priv||prefs.getBoolean("clean",true))t=clean(t);
        web.loadUrl(t);web.requestFocus();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(bar.getWindowToken(),0);
    }
    void showTabs(){
        String[] n=new String[tabs.size()+3];
        for(int i=0;i<tabs.size();i++){WebView w=tabs.get(i);String t=asleep.containsKey(w)?titles.get(w):w.getTitle();
            n[i]=(w==web?"● ":asleep.containsKey(w)?"💤 ":"○ ")+(t==null||t.length()==0||t.equals(HOME)?"تبويب جديد":t);}
        int z=tabs.size();n[z]="＋ تبويب جديد";n[z+1]="✕ إغلاق الحالي";n[z+2]="💤 تنويم باقي التبويبات";
        sheet("علامات التبويب",n,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
            if(i<tabs.size())select(tabs.get(i));else if(i==tabs.size())newTab(null);else if(i==tabs.size()+1)closeTab();else{sleepOthers();toast("تم التنويم");}}});
    }
    void sleepOthers(){
        for(WebView w:new ArrayList<WebView>(tabs)){String u=w.getUrl();if(w==web||asleep.containsKey(w)||u==null||!u.startsWith("http")||prefs.getBoolean("keep_"+Uri.parse(u).getHost(),false))continue;
            Bundle st=new Bundle();w.saveState(st);String t=w.getTitle();WebViewClient c=null;w.stopLoading();
            WebView keep=web;newTab(HOME);WebView nw=web;tabs.remove(nw);tabs.set(tabs.indexOf(w),nw);moved(w,nw);w.destroy();asleep.put(nw,st);titles.put(nw,t);urls.put(nw,u);select(keep);}
    }
    public void onTrimMemory(int l){super.onTrimMemory(l);if(l==10||l==15)sleepOthers();}
    protected void onPause(){super.onPause();if(priv)return;StringBuilder b=new StringBuilder();
        for(WebView w:tabs){Bundle st=asleep.get(w);String u=w.getUrl();if(st!=null)u=urls.get(w);
            if(u!=null&&u.startsWith("http"))b.append(u).append('\n');}
        prefs.edit().putString("session",b.toString()).apply();}
    void closeTab(){WebView w=web;int i=tabs.indexOf(w);tabs.remove(i);asleep.remove(w);holder.removeAllViews();w.destroy();
        if(tabs.isEmpty())newTab(null);else select(tabs.get(Math.max(0,i-1)));}
    void showMenu(){
        String[] n={"＋ تبويب جديد",priv?"🔥 إنهاء التصفح الخاص":"🕶 تبويب خفي","⟳ تحديث","★ إضافة للمفضلة","📚 المفضلة","🕘 السجل","⬇ التنزيلات",
            "🌐 ترجمة الصفحة","🔎 بحث في الصفحة","🔊 استماع للصفحة","💾 حفظ الصفحة","↗ مشاركة",adblock?"🛡 إيقاف حجب الإعلانات":"🛡 تشغيل حجب الإعلانات","🖥 وضع سطح المكتب","🎨 الثيمات","🔒 DNS مشفر (إعدادات الهاتف)","🧹 مسح بيانات التصفح","⚙ إعدادات متقدمة","🚀 المزيد"};
        sheet("Madify",n,new DialogInterface.OnClickListener(){public void onClick(DialogInterface dlg,int item){
            String u=web.getUrl();boolean page=u!=null&&u.startsWith("http");
            switch(item){
                case 0:newTab(null);break; case 1:if(priv)endPrivate();else startPrivate();break; case 2:web.reload();break;
                case 3:if(page&&!priv){add("bookmarks",web.getTitle(),u);toast("اتضافت للمفضلة");}break;
                case 4:list("bookmarks","المفضلة");break; case 5:list("history","السجل");break;
                case 6:try{startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));}catch(Exception e){}break;
                case 7:if(page)web.loadUrl("https://translate.google.com/translate?sl=auto&tl="+lang()+"&u="+Uri.encode(u));break;
                case 8:find();break;
                case 9:speak();break;
                case 10:savePage();break;
                case 11:if(page)startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,u),"مشاركة"));break;
                case 12:adblock=!adblock;if(!priv)prefs.edit().putBoolean("adblock",adblock).apply();web.reload();break;
                case 13:WebSettings s=web.getSettings();String d=WebSettings.getDefaultUserAgent(Main.this);boolean on=s.getUserAgentString().contains("X11");
                    s.setUserAgentString(on?d:d.replaceAll("\\(Linux;[^)]*\\)","(X11; Linux x86_64)").replace("Mobile ",""));web.reload();break;
                case 14:if(priv)break;sheet("الثيمات",TN,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d2,int i){prefs.edit().putInt("theme",i).apply();onPause();recreate();}});break;
                case 15:try{startActivity(new Intent("android.settings.WIRELESS_SETTINGS"));toast("اختار DNS الخاص واكتب dns.adguard.com مثلاً");}catch(Exception e){}break;
                case 16:if(priv){toast("متاح في الوضع العادي");break;}if(!priv)prefs.edit().remove("history").remove("session").apply();CookieManager.getInstance().removeAllCookies(null);WebStorage.getInstance().deleteAllData();
                    for(WebView w:tabs){w.clearCache(true);w.clearHistory();}toast("تم المسح");break;
                case 17:settings();break; case 18:more();break;
            }}});
    }
    void inject(WebView v,String u){
        if(prefs.getBoolean("dark",false))v.evaluateJavascript("(function(){if(window.__d)return;__d=1;var s=document.createElement('style');s.textContent='html{filter:invert(1) hue-rotate(180deg);background:#fff}img,video,picture,iframe{filter:invert(1) hue-rotate(180deg)}';document.documentElement.appendChild(s)})()",null);
        String h=Uri.parse(u).getHost();
        if(adblock&&h!=null&&(h.equals("youtube.com")||h.endsWith(".youtube.com")))v.evaluateJavascript("(function(){if(window.__y)return;__y=1;setInterval(function(){var a=document.querySelector('.ad-showing video');if(a&&isFinite(a.duration))a.currentTime=a.duration;var k=document.querySelector('.ytp-ad-skip-button,.ytp-skip-ad-button,.ytp-ad-skip-button-modern');if(k)k.click();document.querySelectorAll('ytm-promoted-sparkles-web-renderer,ytm-companion-ad-renderer,ytd-ad-slot-renderer,ad-slot-renderer').forEach(function(e){e.remove()})},500)})()",null);
    }
    void settings(){
        if(priv){toast("الإعدادات من الوضع العادي");return;}
        String u=web.getUrl();final String h=u!=null&&u.startsWith("http")?Uri.parse(u).getHost():null;
        String[] n={"🔎 محرك البحث: "+EN[prefs.getInt("engine",0)],"🔠 تكبير الخط لهذا الموقع",prefs.getBoolean("dark",false)?"🌙 إيقاف تعتيم المواقع":"🌙 تعتيم المواقع",
            h!=null&&prefs.getBoolean("keep_"+h,false)?"💤 السماح بتنويم هذا الموقع":"⏰ عدم تنويم هذا الموقع","🧠 حد التبويبات الصاحية: "+(prefs.getInt("max",0)==0?"بدون":""+prefs.getInt("max",0)),
            "🖼 خلفية من صورك","🗑 إزالة الخلفية","📤 تصدير المفضلة","📥 استيراد المفضلة",
            "🍪 "+(prefs.getBoolean("c3p",true)?"✅":"⛔")+" منع كوكيز الطرف الثالث",
            "🌐 "+(prefs.getBoolean("httpsf",true)?"✅":"⛔")+" فرض HTTPS",
            "✂ "+(prefs.getBoolean("clean",true)?"✅":"⛔")+" إزالة تتبع الروابط",
            "🖼 "+(prefs.getBoolean("imgs",false)?"✅":"⛔")+" توفير البيانات (بدون صور)"};
        sheet("إعدادات متقدمة",n,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
            switch(i){
                case 0:sheet("محرك البحث",EN,new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int k){prefs.edit().putInt("engine",k).apply();}});break;
                case 1:if(h==null)break;final int[] z={80,100,120,140,160};sheet("حجم الخط",new String[]{"80%","100%","120%","140%","160%"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int k){prefs.edit().putInt("z_"+h,z[k]).apply();web.getSettings().setTextZoom(z[k]);}});break;
                case 2:prefs.edit().putBoolean("dark",!prefs.getBoolean("dark",false)).apply();web.reload();break;
                case 3:if(h!=null)prefs.edit().putBoolean("keep_"+h,!prefs.getBoolean("keep_"+h,false)).apply();break;
                case 4:final int[] m={0,2,4,8};sheet("أقصى عدد تبويبات صاحية",new String[]{"بدون حد","2","4","8"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int k){prefs.edit().putInt("max",m[k]).apply();}});break;
                case 5:pick(Intent.ACTION_OPEN_DOCUMENT,"image/*",5);break;
                case 6:new File(getFilesDir(),"wall.jpg").delete();toast("اتشالت");break;
                case 7:pick(Intent.ACTION_CREATE_DOCUMENT,"text/html",3);break;
                case 8:pick(Intent.ACTION_OPEN_DOCUMENT,"text/html",4);break;
                case 9:prefs.edit().putBoolean("c3p",!prefs.getBoolean("c3p",true)).apply();CookieManager.getInstance().setAcceptThirdPartyCookies(web,!prefs.getBoolean("c3p",true));web.reload();break;
                case 10:prefs.edit().putBoolean("httpsf",!prefs.getBoolean("httpsf",true)).apply();break;
                case 11:prefs.edit().putBoolean("clean",!prefs.getBoolean("clean",true)).apply();break;
                case 12:prefs.edit().putBoolean("imgs",!prefs.getBoolean("imgs",false)).apply();web.reload();break;
            }}});
    }
    void pick(String action,String type,int code){
        Intent i=new Intent(action).addCategory(Intent.CATEGORY_OPENABLE).setType(type);if(code==3)i.putExtra(Intent.EXTRA_TITLE,"bookmarks.html");
        try{startActivityForResult(i,code);}catch(Exception e){toast("مش متاح على الجهاز ده");}}
    void file(int q,Uri u){
        try{
            if(q==3){Writer w=new OutputStreamWriter(getContentResolver().openOutputStream(u),"utf-8");w.write("<!DOCTYPE NETSCAPE-Bookmark-file-1>\n<meta charset=utf-8>\n<DL>\n");
                for(String l:prefs.getString("bookmarks","").split("\n")){String[] a=l.split("\t");if(a.length>1)w.write("<DT><A HREF=\""+android.text.TextUtils.htmlEncode(a[1])+"\">"+android.text.TextUtils.htmlEncode(a[0])+"</A>\n");}
                w.write("</DL>");w.close();toast("تم التصدير");}
            if(q==4){BufferedReader r=new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(u),"utf-8"));String l;int n=0;
                java.util.regex.Pattern x=java.util.regex.Pattern.compile("(?i)<a[^>]+href=\"(https?://[^\"]+)\"[^>]*>([^<]*)</a>");
                while((l=r.readLine())!=null){java.util.regex.Matcher m=x.matcher(l);while(m.find()){add("bookmarks",android.text.Html.fromHtml(m.group(2)).toString(),m.group(1).replace("&amp;","&"));n++;}}
                r.close();toast("اتضاف "+n);}
            if(q==5){android.graphics.BitmapFactory.Options o=new android.graphics.BitmapFactory.Options();o.inSampleSize=4;
                Bitmap b=android.graphics.BitmapFactory.decodeStream(getContentResolver().openInputStream(u),null,o);
                FileOutputStream f=new FileOutputStream(new File(getFilesDir(),"wall.jpg"));b.compress(Bitmap.CompressFormat.JPEG,80,f);f.close();home(web);}
        }catch(Exception e){toast("ما قدرتش أقرأ أو أكتب الملف");}
    }
    String wall(){
        File f=new File(getFilesDir(),"wall.jpg");if(!f.exists())return "";
        try{DataInputStream in=new DataInputStream(new FileInputStream(f));byte[] b=new byte[(int)f.length()];in.readFully(b);in.close();
            return "background:linear-gradient(#0007,#0007),url(data:image/jpeg;base64,"+android.util.Base64.encodeToString(b,2)+") center/cover fixed;color:#fff;";}
        catch(IOException e){return "";}
    }
    void find(){final EditText e=new EditText(this);
        new AlertDialog.Builder(this).setTitle("بحث في الصفحة").setView(e).setPositiveButton("بحث",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
            web.findAllAsync(e.getText().toString());web.findNext(true);}}).setNegativeButton("إلغاء التظليل",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){web.clearMatches();}}).show();}
    void speak(){
        if(tts!=null&&tts.isSpeaking()){tts.stop();toast("اوقف الصوت");return;}
        String u=web.getUrl();if(u==null||!u.startsWith("http")){toast("افتح صفحة أول");return;}
        if(tts==null){tts=new TextToSpeech(this,new TextToSpeech.OnInitListener(){public void onInit(int s){if(s==0)speak();}});return;}
        web.evaluateJavascript("(function(){return document.body.innerText})()",new ValueCallback<String>(){public void onReceiveValue(String r){
            try{String x=new JSONArray("["+r+"]").getString(0);if(x==null||x.trim().length()==0){toast("مفيش نص للقراءة");return;}
                if(x.length()>6000)x=x.substring(0,6000);
                tts.setLanguage(java.util.Locale.getDefault());tts.speak(x,0,null);toast("بدأ الاستماع");}
            catch(Exception e){toast("مفيش نص للقراءة");}}});
    }
    void savePage(){
        final String u=web.getUrl();if(u==null||!u.startsWith("http")){toast("افتح صفحة أول");return;}
        if(Build.VERSION.SDK_INT<29&&checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE")!=0){requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"},2);toast("اسمح بالتخزين ثم حاول تاني");return;}
        final String t=web.getTitle();final String name=(t==null||t.length()==0?"page":t).replaceAll("[\\\\/:*?\"<>|\\t\\n]","_")+".mht";
        try{final File tmp=new File(getExternalFilesDir(null),System.currentTimeMillis()+".mht");
            web.saveWebArchive(tmp.getAbsolutePath(),new ValueCallback<String>(){public void onReceiveValue(String p){try{
                if(Build.VERSION.SDK_INT>=29){android.content.ContentValues c=new android.content.ContentValues();c.put("_display_name",name);c.put("mime_type","multipart/related");
                    android.net.Uri o=getContentResolver().insert(android.net.Uri.parse("content://media/external/downloads"),c);
                    java.io.OutputStream os=getContentResolver().openOutputStream(o);copy(tmp,os);os.close();tmp.delete();}
                else{File d=Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);d.mkdirs();copy(tmp,new FileOutputStream(new File(d,name)));tmp.delete();}
                toast("اتحفظت في التنزيلات");
            }catch(Exception e){try{tmp.delete();}catch(Exception x){}toast("فشل الحفظ");}}});
        }catch(Exception e){toast("فشل الحفظ");}
    }
    static void copy(File f,OutputStream o)throws IOException{InputStream i=new FileInputStream(f);byte[] b=new byte[8192];int n;while((n=i.read(b))>0)o.write(b,0,n);i.close();}
    void startPrivate(){startActivity(new Intent(this,Priv.class));}
    void endPrivate(){}
    void add(String key,String title,String url){
        if(priv)return;
        StringBuilder s=new StringBuilder((title==null?url:title.replace('\n',' ').replace('\t',' '))+"\t"+url);int n=1;
        for(String l:prefs.getString(key,"").split("\n"))if(l.length()>0&&!l.endsWith("\t"+url)&&n++<300)s.append('\n').append(l);
        prefs.edit().putString(key,s.toString()).apply();
    }
    void list(final String key,String title){
        final String all=prefs.getString(key,"");
        if(all.length()==0){toast("القائمة فاضية");return;}
        final String[] l=all.split("\n");String[] n=new String[l.length];
        for(int i=0;i<l.length;i++)n[i]=l[i].split("\t")[0];
        new AlertDialog.Builder(this).setTitle(title).setItems(n,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){web.loadUrl(l[i].substring(l[i].indexOf('\t')+1));}})
        .setNegativeButton("مسح الكل",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){if(!priv)prefs.edit().remove(key).apply();}}).show();
    }
    void download(String u,String ua,String cd,String mime){
        if(!u.startsWith("http")){toast("نوع التنزيل ده مش مدعوم");return;}
        if(Build.VERSION.SDK_INT<29&&checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE")!=0){
            requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"},2);toast("اسمح بالتخزين ثم نزّل تاني");return;}
        try{String name=URLUtil.guessFileName(u,cd,mime);DownloadManager.Request r=new DownloadManager.Request(Uri.parse(u));
            r.addRequestHeader("User-Agent",ua);String c=CookieManager.getInstance().getCookie(u);if(c!=null)r.addRequestHeader("Cookie",c);
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,name);
            ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(r);toast("بدأ تنزيل "+name);
        }catch(Exception e){toast("فشل التنزيل");}
    }
    void toast(String s){Toast.makeText(this,s,0).show();}
    protected void onActivityResult(int q,int res,Intent d){
        if(res==-1&&d!=null&&q>2)file(q,d.getData());
        if(q==1&&picker!=null){picker.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res,d));picker=null;}}
    void exitFull(){if(full==null)return;((ViewGroup)full.getParent()).removeView(full);full=null;getWindow().getDecorView().setSystemUiVisibility(0);fullCb.onCustomViewHidden();}
    public void onBackPressed(){
        if(full!=null)exitFull();else if(web.canGoBack())web.goBack();else if(tabs.size()>1)closeTab();else super.onBackPressed();}
}
