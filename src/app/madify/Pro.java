package app.madify;
import android.app.*;import android.content.*;import android.net.*;import android.os.*;import android.webkit.*;import android.widget.EditText;
import java.io.*;import java.net.*;import java.util.*;import org.json.*;

public class Pro extends Main {
    static boolean suffixed;
    final HashMap<WebView,String> group=new HashMap<WebView,String>();final HashSet<WebView> pinned=new HashSet<WebView>();
    final ArrayList<String> videos=new ArrayList<String>();
    public void onCreate(Bundle b){
        int id=getSharedPreferences("app",0).getInt("profile",0);
        if(!(this instanceof Priv)&&!suffixed&&id>0&&Build.VERSION.SDK_INT>=28){suffixed=true;
            try{WebView.class.getMethod("setDataDirectorySuffix",String.class).invoke(null,"p"+id);}catch(Exception e){}}
        super.onCreate(b);
        if(priv)return;
        sweep();
        for(String l:prefs.getString("meta","").split("\n")){String[] a=l.split("\t",-1);if(a.length<3)continue;
            for(WebView w:tabs)if(a[0].equals(w.getUrl())){if(a[1].equals("1"))pinned.add(w);if(a[2].length()>0)group.put(w,a[2]);}}
        int d=getSharedPreferences("app",0).getInt("dns",0);if(d>0&&VpnService.prepare(this)==null)startDns(d);
    }
    /* remove private-session leftovers if that process died without wiping */
    void sweep(){List<ActivityManager.RunningAppProcessInfo> all=((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getRunningAppProcesses();
        if(all!=null)for(ActivityManager.RunningAppProcessInfo p:all)if(p.processName.endsWith(":private"))return;
        delete(new File(getFilesDir().getParentFile(),"app_webview_private"));delete(new File(getCacheDir(),"webview_private"));delete(new File(getCacheDir(),"WebView_private"));}
    static void delete(File f){File[] c=f.listFiles();if(c!=null)for(File x:c)delete(x);f.delete();}
    String prefsName(){int id=getSharedPreferences("app",0).getInt("profile",0);return id==0||priv?"m":"m"+id;}
    protected void onPause(){super.onPause();if(priv)return;StringBuilder s=new StringBuilder();
        for(WebView w:tabs){String u=asleep.containsKey(w)?urls.get(w):w.getUrl();if(u!=null&&(pinned.contains(w)||group.containsKey(w)))
            s.append(u).append('\t').append(pinned.contains(w)?1:0).append('\t').append(group.containsKey(w)?group.get(w):"").append('\n');}
        prefs.edit().putString("meta",s.toString()).apply();}

    /* languages */
    static final String[] CODES={"ar","en","fr","es","de","tr","pt","ru","zh-CN","id","vi"};
    static final String[] NAMES={"العربية","English","Français","Español","Deutsch","Türkçe","Português","Русский","中文","Bahasa Indonesia","Tiếng Việt"};
    ArrayList<String[]> words;
    int li(){String c=getSharedPreferences("app",0).getString("lang",Locale.getDefault().getLanguage());
        if(c.equals("in"))c="id";if(c.equals("zh"))c="zh-CN";int i=Arrays.asList(CODES).indexOf(c);return i<0?1:i;}
    String lang(){return CODES[li()];}
    String t(String s){int l=li();if(l==0)return s;
        if(words==null){words=new ArrayList<String[]>();try{for(String x:read(getAssets().open("lang.txt")).split("\n"))words.add(x.split("\\|"));}catch(IOException e){}
            Collections.sort(words,new Comparator<String[]>(){public int compare(String[] a,String[] b){return b[0].length()-a[0].length();}});}
        int a=0;while(a<s.length()&&!Character.isLetter(s.codePointAt(a)))a+=Character.charCount(s.codePointAt(a));
        String core=s.substring(a);
        for(String[] w:words)if(core.equals(w[0])||core.startsWith(w[0]+" ")&&!core.substring(w[0].length()).matches(".*[\u0600-\u06ff].*")||core.startsWith(w[0]+":"))
            return s.substring(0,a)+w[l]+core.substring(w[0].length()).replace("بدون",w[l].equals("")?"":"∞");
        return s;}
    void toast(String s){super.toast(t(s));}
    void sheet(String title,String[] items,DialogInterface.OnClickListener on){String[] a=new String[items.length];for(int i=0;i<a.length;i++)a[i]=t(items[i]);super.sheet(t(title),a,on);}

    /* pinned tabs and groups */
    void moved(WebView a,WebView b){if(pinned.remove(a))pinned.add(b);String g=group.remove(a);if(g!=null)group.put(b,g);}
    void closeTab(){if(pinned.contains(web)){toast("التبويب مثبت، ألغِ التثبيت الأول");return;}group.remove(web);super.closeTab();}
    void showTabs(){
        final ArrayList<WebView> order=new ArrayList<WebView>(tabs);
        Collections.sort(order,new Comparator<WebView>(){public int compare(WebView a,WebView b){return key(a).compareTo(key(b));}
            String key(WebView w){return pinned.contains(w)?"0":group.containsKey(w)?"1"+group.get(w):"2";}});
        final int z=order.size();String[] n=new String[z+5];
        for(int i=0;i<z;i++){WebView w=order.get(i);String h=asleep.containsKey(w)?titles.get(w):w.getTitle();
            n[i]=(w==web?"● ":asleep.containsKey(w)?"💤 ":"○ ")+(pinned.contains(w)?"📌 ":"")+(group.containsKey(w)?"["+group.get(w)+"] ":"")+(h==null||h.length()==0||h.equals(HOME)?"Madify":h);}
        n[z]="＋ تبويب جديد";n[z+1]="✕ إغلاق الحالي";n[z+2]="📌 تثبيت / إلغاء التثبيت";n[z+3]="🗂 نقل لمجموعة";n[z+4]="💤 تنويم باقي التبويبات";
        sheet("علامات التبويب",n,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
            if(i<z)select(order.get(i));else if(i==z)newTab(null);else if(i==z+1)closeTab();else if(i==z+2){if(!pinned.remove(web))pinned.add(web);}else if(i==z+3)groups();else sleepOthers();}});
    }
    void groups(){
        final ArrayList<String> g=new ArrayList<String>(new TreeSet<String>(group.values()));g.add("بدون مجموعة");g.add("＋ مجموعة جديدة");
        sheet("نقل لمجموعة",g.toArray(new String[0]),new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
            if(i<g.size()-2)group.put(web,g.get(i));else if(i==g.size()-2)group.remove(web);else{final EditText e=new EditText(Pro.this);
                new AlertDialog.Builder(Pro.this).setTitle(t("مجموعة جديدة")).setView(e).setPositiveButton("OK",new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int k){
                    String name=e.getText().toString().replaceAll("[\t\n]"," ").trim();if(name.length()>0)group.put(web,name);}}).show();}}});
    }

    void more(){
        if(priv){sheet("تبويب خفي",new String[]{"🔑 كلمات المرور","🔥 امسح واقفل دلوقتي"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
                if(i==0)unlock();else endPrivate();}});return;}
        final SharedPreferences app=getSharedPreferences("app",0);
        sheet("المزيد",new String[]{"🧩 الإضافات (سكربتات)","⬇ تنزيل الفيديو","🔒 DNS المدمج","👤 البروفايلات","☁ نسخ احتياطي (احفظه في Drive)","♻ استرجاع نسخة","🌍 اللغة","🔑 كلمات المرور"},
        new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
            if(i==7)unlock();else if(i==0)scripts();else if(i==1)videoMenu();
            else if(i==2)sheet("DNS المدمج",new String[]{"إيقاف","Cloudflare","Google"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int k){
                app.edit().putInt("dns",k).apply();Intent ask=k>0?VpnService.prepare(Pro.this):null;if(ask!=null)startActivityForResult(ask,8);else startDns(k);}});
            else if(i==3){if(Build.VERSION.SDK_INT<28){toast("محتاج أندرويد 9 أو أحدث");return;}
                sheet("البروفايلات",new String[]{"👤 بروفايل 1","👤 بروفايل 2","👤 بروفايل 3"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int k){
                    if(k==app.getInt("profile",0))return;onPause();app.edit().putInt("profile",k).commit();
                    startActivity(new Intent(Pro.this,Restart.class).putExtra("pid",android.os.Process.myPid()));}});}
            else if(i==4)pick(Intent.ACTION_CREATE_DOCUMENT,"application/json",6);
            else if(i==5)pick(Intent.ACTION_OPEN_DOCUMENT,"*/*",7);
            else sheet("اللغة",NAMES,new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int k){app.edit().putString("lang",CODES[k]).apply();onPause();recreate();}});
        }});
    }
    void startDns(int k){startService(new Intent(this,Dns.class).putExtra("dns",k));}
    protected void onActivityResult(int q,int r,Intent d){if(q==10){if(r==-1){open=SystemClock.elapsedRealtime();vault();}return;}if(q==8){if(r==-1)startDns(getSharedPreferences("app",0).getInt("dns",0));return;}super.onActivityResult(q,r,d);}
    void pick(String a,String type,int code){
        if(code!=6){super.pick(a,type,code);return;}
        startActivityForResult(new Intent(a).addCategory(Intent.CATEGORY_OPENABLE).setType(type).putExtra(Intent.EXTRA_TITLE,"madify-backup.json"),code);}
    static String read(InputStream in)throws IOException{ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))>0)o.write(b,0,n);in.close();return o.toString("utf-8");}
    void file(int q,Uri u){
        try{
            if(q==6){OutputStream o=getContentResolver().openOutputStream(u);o.write(new JSONObject(prefs.getAll()).toString().getBytes("utf-8"));o.close();toast("تم الحفظ");}
            else if(q==7){JSONObject j=new JSONObject(read(getContentResolver().openInputStream(u)));SharedPreferences.Editor e=prefs.edit();
                for(Iterator<String> it=j.keys();it.hasNext();){String k=it.next();Object v=j.get(k);
                    if(v instanceof Boolean)e.putBoolean(k,(Boolean)v);else if(v instanceof Integer)e.putInt(k,(Integer)v);else e.putString(k,v.toString());}
                e.apply();toast("تم الاسترجاع");}
            else if(q==9){String js=read(getContentResolver().openInputStream(u));File dir=new File(getFilesDir(),"js");dir.mkdirs();
                FileOutputStream o=new FileOutputStream(new File(dir,System.currentTimeMillis()+".js"));o.write(js.getBytes("utf-8"));o.close();toast("اتضاف السكربت");}
            else if(q==11){ArrayList<ArrayList<String>> rows=csv(read(getContentResolver().openInputStream(u)));ArrayList<String> head=rows.get(0);
                int a=head.indexOf("url"),b=head.indexOf("username"),c=head.indexOf("password"),n=0;if(a<0||b<0||c<0){toast("ملف CSV غير مدعوم");return;}
                JSONArray all=load();for(ArrayList<String> r:rows)if(r!=head&&r.size()>Math.max(a,Math.max(b,c))){String host=Uri.parse(r.get(a)).getHost();if(host!=null){put(all,host,r.get(b),r.get(c));n++;}}
                store(all);toast("اتضاف "+n+". امسح ملف CSV دلوقتي");}
            else super.file(q,u);
        }catch(Exception e){toast("ملف غير صالح");}
    }

    /* password vault: AES-GCM key held in Android Keystore */
    long open;
    void unlock(){
        if(SystemClock.elapsedRealtime()-open<60000&&open>0){vault();return;}
        KeyguardManager k=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        if(!k.isDeviceSecure()){toast("فعّل قفل الشاشة على الموبايل الأول");return;}
        startActivityForResult(k.createConfirmDeviceCredentialIntent("Madify",t("كلمات المرور")),10);
    }
    javax.crypto.SecretKey key()throws Exception{
        java.security.KeyStore s=java.security.KeyStore.getInstance("AndroidKeyStore");s.load(null);
        if(!s.containsAlias("vault")){javax.crypto.KeyGenerator g=javax.crypto.KeyGenerator.getInstance("AES","AndroidKeyStore");
            g.init(new android.security.keystore.KeyGenParameterSpec.Builder("vault",3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());g.generateKey();}
        return (javax.crypto.SecretKey)s.getKey("vault",null);
    }
    SharedPreferences box(){return getSharedPreferences("vault"+prefsVault(),0);}
    String prefsVault(){int id=getSharedPreferences("app",0).getInt("profile",0);return id==0?"":""+id;}
    JSONArray load()throws Exception{String d=box().getString("d",null);if(d==null)return new JSONArray();
        byte[] b=android.util.Base64.decode(d,2);javax.crypto.Cipher c=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
        c.init(2,key(),new javax.crypto.spec.GCMParameterSpec(128,b,0,12));return new JSONArray(new String(c.doFinal(b,12,b.length-12),"utf-8"));}
    void store(JSONArray a)throws Exception{javax.crypto.Cipher c=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");c.init(1,key());
        byte[] iv=c.getIV(),e=c.doFinal(a.toString().getBytes("utf-8")),b=Arrays.copyOf(iv,iv.length+e.length);System.arraycopy(e,0,b,iv.length,e.length);
        box().edit().putString("d",android.util.Base64.encodeToString(b,2)).apply();}
    void put(JSONArray a,String host,String user,String pass)throws Exception{
        for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);if(o.getString("h").equals(host)&&o.getString("u").equals(user)){o.put("p",pass);return;}}
        a.put(new JSONObject().put("h",host).put("u",user).put("p",pass));}
    String site(){String u=web.getUrl();if(u==null||!u.startsWith("https://"))return "";String h=Uri.parse(u).getHost();return h.startsWith("www.")?h.substring(4):h;}
    void vault(){
        try{final JSONArray a=load();final String here=site();
            final ArrayList<JSONObject> list=new ArrayList<JSONObject>();for(int i=0;i<a.length();i++)list.add(a.getJSONObject(i));
            Collections.sort(list,new Comparator<JSONObject>(){public int compare(JSONObject x,JSONObject y){return (match(x,here)?0:1)-(match(y,here)?0:1);}});
            String[] n=new String[list.size()+3];for(int i=0;i<list.size();i++)n[i]=(match(list.get(i),here)?"✅ ":"🔑 ")+list.get(i).optString("h")+" · "+list.get(i).optString("u");
            final int z=list.size();n[z]="💾 حفظ من الصفحة الحالية";n[z+1]="＋ إضافة يدوي";n[z+2]="📥 استيراد CSV";
            sheet("كلمات المرور",n,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
                if(i<z)entry(a,list.get(i));else if(priv)toast("الحفظ من الوضع العادي بس");else if(i==z)capture();else if(i==z+1)form(site(),"","");else pick(Intent.ACTION_OPEN_DOCUMENT,"*/*",11);}});
        }catch(Exception e){toast("ما قدرتش أفتح كلمات المرور");}
    }
    static boolean match(JSONObject o,String here){String h=o.optString("h");if(h.startsWith("www."))h=h.substring(4);return here.length()>0&&h.equals(here);}
    void entry(final JSONArray a,final JSONObject o){
        sheet(o.optString("h"),new String[]{"✍ املأ في الصفحة","📋 نسخ كلمة المرور","🗑 حذف"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
            if(i==0){if(!match(o,site())){toast("الكلمة دي لموقع تاني");return;}
                web.evaluateJavascript("(function(u,p){var f=document.querySelector('input[type=password]');var all=[].slice.call(document.querySelectorAll('input'));var n=f?all.slice(0,all.indexOf(f)):all;n=n.filter(function(x){return /^(text|email|tel)$/.test(x.type)}).pop();"
                    +"function set(e,v){if(!e)return;Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(e,v);e.dispatchEvent(new Event('input',{bubbles:true}));e.dispatchEvent(new Event('change',{bubbles:true}))}set(n,u);set(f,p)})("+JSONObject.quote(o.optString("u"))+","+JSONObject.quote(o.optString("p"))+")",null);}
            else if(i==1){((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("password",o.optString("p")));toast("اتنسخت");}
            else if(!priv){JSONArray keep=new JSONArray();for(int k=0;k<a.length();k++)if(a.opt(k)!=o)keep.put(a.opt(k));try{store(keep);toast("اتحذف");}catch(Exception e){toast("فشل الحذف");}}
        }});
    }
    void capture(){
        final String h=site();if(h.length()==0){toast("افتح صفحة تسجيل دخول HTTPS");return;}
        web.evaluateJavascript("(function(){var f=document.querySelector('input[type=password]');if(!f)return null;var all=[].slice.call(document.querySelectorAll('input'));var n=all.slice(0,all.indexOf(f)).filter(function(x){return /^(text|email|tel)$/.test(x.type)}).pop();return [n?n.value:'',f.value]})()",new ValueCallback<String>(){public void onReceiveValue(String r){
            try{JSONArray x=new JSONArray(r);form(h,x.getString(0),x.getString(1));}catch(Exception e){toast("مفيش خانة كلمة مرور في الصفحة");}}});
    }
    void form(String h,String u,String p){
        android.widget.LinearLayout l=new android.widget.LinearLayout(this);l.setOrientation(1);
        final EditText[] e=new EditText[3];String[] v={h,u,p},hint={"example.com","user / email","password"};
        for(int i=0;i<3;i++){e[i]=new EditText(this);e[i].setSingleLine();e[i].setText(v[i]);e[i].setHint(hint[i]);e[i].setInputType(i==2?129:1);l.addView(e[i]);}
        new AlertDialog.Builder(this).setTitle(t("كلمات المرور")).setView(l).setPositiveButton("OK",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int k){
            try{String host=e[0].getText().toString().trim().toLowerCase();if(host.length()==0||e[2].length()==0)return;JSONArray a=load();put(a,host,e[1].getText().toString(),e[2].getText().toString());store(a);toast("اتحفظت");}
            catch(Exception x){toast("فشل الحفظ");}}}).show();
    }
    static ArrayList<ArrayList<String>> csv(String s){
        ArrayList<ArrayList<String>> rows=new ArrayList<ArrayList<String>>();ArrayList<String> r=new ArrayList<String>();StringBuilder f=new StringBuilder();boolean q=false;
        if(s.startsWith("\ufeff"))s=s.substring(1);
        for(int i=0;i<=s.length();i++){char c=i<s.length()?s.charAt(i):'\n';
            if(q){if(c!='"')f.append(c);else if(i+1<s.length()&&s.charAt(i+1)=='"'){f.append(c);i++;}else q=false;}
            else if(c=='"')q=true;else if(c==','){r.add(f.toString());f.setLength(0);}
            else if(c=='\n'){r.add(f.toString());f.setLength(0);if(r.size()>1)rows.add(r);r=new ArrayList<String>();}
            else if(c!='\r')f.append(c);}
        return rows;}

    /* userscripts */
    File[] list(){File[] f=new File(getFilesDir(),"js").listFiles();return f==null?new File[0]:f;}
    String code(File f){try{return read(new FileInputStream(f));}catch(IOException e){return "";}}
    void scripts(){
        final File[] f=list();String[] n=new String[f.length+1];
        for(int i=0;i<f.length;i++){java.util.regex.Matcher m=java.util.regex.Pattern.compile("@name\\s+(.+)").matcher(code(f[i]));n[i]="🗑 "+(m.find()?m.group(1).trim():f[i].getName());}
        n[f.length]="＋ إضافة سكربت من ملف";
        sheet("الإضافات (سكربتات)",n,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
            if(i==f.length)pick(Intent.ACTION_OPEN_DOCUMENT,"*/*",9);else{f[i].delete();toast("اتحذف");}}});
    }
    void inject(WebView v,String u){
        super.inject(v,u);if(priv)return;
        for(File f:list()){String js=code(f);boolean any=false,ok=false;
            java.util.regex.Matcher m=java.util.regex.Pattern.compile("//\\s*@(?:match|include)\\s+(\\S+)").matcher(js);
            while(m.find()){any=true;StringBuilder r=new StringBuilder();for(String p:m.group(1).replace("*://","http*://").split("\\*",-1))r.append(r.length()>0?".*":"").append(p.length()>0?java.util.regex.Pattern.quote(p):"");
                if(m.group(1).startsWith("*"))r.insert(0,".*");if(u.matches(r.toString()))ok=true;}
            if(ok||!any)v.evaluateJavascript("(function(){"+js+"\n})()",null);}
    }

    /* HLS download */
    void seen(String u){if(u.contains(".m3u8"))synchronized(videos){videos.remove(u);videos.add(0,u);if(videos.size()>6)videos.remove(6);}}
    void videoMenu(){
        final String[] v;synchronized(videos){v=videos.toArray(new String[0]);}
        if(v.length==0){toast("شغّل الفيديو الأول. بيدعم HLS فقط");return;}
        String[] n=new String[v.length];for(int i=0;i<n.length;i++)n[i]="🎬 "+Uri.parse(v[i]).getLastPathSegment()+" · "+Uri.parse(v[i]).getHost();
        sheet("تنزيل الفيديو",n,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){hls(v[i],web.getSettings().getUserAgentString(),web.getUrl());}});
    }
    InputStream open(String u,String ua,String ref)throws IOException{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();
        c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setRequestProperty("User-Agent",ua);if(ref!=null)c.setRequestProperty("Referer",ref);
        String k=android.webkit.CookieManager.getInstance().getCookie(u);if(k!=null)c.setRequestProperty("Cookie",k);return c.getInputStream();}
    void say(final String s){runOnUiThread(new Runnable(){public void run(){toast(s);}});}
    void hls(final String start,final String ua,final String ref){
        if(Build.VERSION.SDK_INT<29){toast("محتاج أندرويد 10 أو أحدث");return;}
        toast("بدأ التنزيل، سيب التطبيق مفتوح");
        new Thread(){public void run(){Uri out=null;try{
            String url=start,list=read(open(url,ua,ref));
            if(list.contains("#EXT-X-STREAM-INF")){String best=null;long top=-1,bw=0;
                for(String l:list.split("\n")){l=l.trim();if(l.startsWith("#EXT-X-STREAM-INF")){java.util.regex.Matcher m=java.util.regex.Pattern.compile("[:,]BANDWIDTH=(\\d+)").matcher(l);bw=m.find()?Long.parseLong(m.group(1)):0;}
                    else if(l.length()>0&&!l.startsWith("#")&&bw>top){top=bw;best=l;}}
                url=new URL(new URL(url),best).toString();list=read(open(url,ua,ref));}
            if(list.contains("#EXT-X-KEY")&&!list.contains("METHOD=NONE")||list.contains("#EXT-X-BYTERANGE")||!list.contains("#EXT-X-ENDLIST")){say("الفيديو مشفر أو بث مباشر أو صيغة غير مدعومة");return;}
            ArrayList<String> parts=new ArrayList<String>();boolean mp4=false;
            for(String l:list.split("\n")){l=l.trim();if(l.startsWith("#EXT-X-MAP")){mp4=true;int a=l.indexOf("URI=\"")+5;parts.add(l.substring(a,l.indexOf('"',a)));}else if(l.length()>0&&!l.startsWith("#"))parts.add(l);}
            ContentValues c=new ContentValues();c.put("_display_name","Madify-"+System.currentTimeMillis()+(mp4?".mp4":".ts"));c.put("mime_type",mp4?"video/mp4":"video/mp2t");
            out=getContentResolver().insert(Uri.parse("content://media/external/downloads"),c);
            OutputStream o=getContentResolver().openOutputStream(out);byte[] b=new byte[32768];
            for(String p:parts){InputStream in=open(new URL(new URL(url),p).toString(),ua,ref);int n;while((n=in.read(b))>0)o.write(b,0,n);in.close();}
            o.close();say("الفيديو اتحفظ في التنزيلات");
        }catch(Exception e){if(out!=null)getContentResolver().delete(out,null,null);say("فشل تنزيل الفيديو");}}}.start();
    }
}
