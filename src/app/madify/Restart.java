package app.madify;
import android.app.*;import android.content.*;import android.os.*;
public class Restart extends Activity{
    public void onCreate(Bundle b){super.onCreate(b);android.os.Process.killProcess(getIntent().getIntExtra("pid",0));
        startActivity(new Intent(this,Pro.class).addFlags(0x10008000));finish();Runtime.getRuntime().exit(0);}
}
