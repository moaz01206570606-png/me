package app.madify;
import android.os.*;import android.webkit.*;
public class Priv extends Pro {
    static boolean set;
        public void onCreate(Bundle b){
        if(!set&&Build.VERSION.SDK_INT>=28){try{WebView.class.getMethod("setDataDirectorySuffix",String.class).invoke(null,"private");}catch(Exception e){throw new RuntimeException(e);}set=true;}
        priv=true;wipe();getWindow().addFlags(8192);
        super.onCreate(null);
        
    }
    void wipe(){
        if(Build.VERSION.SDK_INT<28){CookieManager.getInstance().setAcceptCookie(false);return;}
        CookieManager.getInstance().removeAllCookies(null);CookieManager.getInstance().flush();WebStorage.getInstance().deleteAllData();}
    void endPrivate(){for(WebView w:tabs){w.clearCache(true);w.clearHistory();w.clearFormData();}wipe();finishAndRemoveTask();}
    protected void onDestroy(){super.onDestroy();if(isFinishing()){wipe();android.os.Process.killProcess(android.os.Process.myPid());}}
    public void onBackPressed(){if(web.canGoBack())web.goBack();else if(tabs.size()>1)closeTab();else endPrivate();}
}
