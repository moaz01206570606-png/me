package app.madify;
import android.net.VpnService;import android.content.Intent;import android.os.ParcelFileDescriptor;
import java.io.*;import java.net.*;import javax.net.ssl.HttpsURLConnection;import java.util.concurrent.*;
public class Dns extends VpnService{
    ParcelFileDescriptor fd;
    public int onStartCommand(Intent i,int f,int id){
        close();final int k=i==null?0:i.getIntExtra("dns",0);if(k==0){stopSelf();return START_NOT_STICKY;}
        final String url=k==1?"https://1.1.1.1/dns-query":"https://8.8.8.8/dns-query";
        try{fd=new Builder().setSession("Madify DNS").addAddress("10.111.0.1",32).addDnsServer("10.111.0.2").addRoute("10.111.0.2",32)
            .allowFamily(android.system.OsConstants.AF_INET6).addAllowedApplication(getPackageName()).setBlocking(true).establish();}catch(Exception e){return START_NOT_STICKY;}
        if(fd==null)return START_NOT_STICKY;
        final FileInputStream in=new FileInputStream(fd.getFileDescriptor());final FileOutputStream out=new FileOutputStream(fd.getFileDescriptor());
        final ExecutorService pool=Executors.newFixedThreadPool(4);
        new Thread(){public void run(){byte[] b=new byte[4096];try{int n;while((n=in.read(b))>=0){
            int h=(b[0]&15)*4;if(n<h+8||(b[0]>>4)!=4||b[9]!=17||b[h+2]!=0||b[h+3]!=53)continue;
            final byte[] p=java.util.Arrays.copyOf(b,n);final int hl=h;
            pool.execute(new Runnable(){public void run(){try{
                HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();c.setConnectTimeout(5000);c.setReadTimeout(5000);
                c.setRequestProperty("Content-Type","application/dns-message");c.setRequestProperty("Accept","application/dns-message");c.setDoOutput(true);
                OutputStream o=c.getOutputStream();o.write(p,hl+8,p.length-hl-8);o.close();
                InputStream r=c.getInputStream();ByteArrayOutputStream a=new ByteArrayOutputStream();byte[] t=new byte[2048];int m;while((m=r.read(t))>0)a.write(t,0,m);r.close();
                byte[] d=a.toByteArray();byte[] q=new byte[28+d.length];q[0]=0x45;q[2]=(byte)(q.length>>8);q[3]=(byte)q.length;q[8]=64;q[9]=17;
                System.arraycopy(p,16,q,12,4);System.arraycopy(p,12,q,16,4);System.arraycopy(p,hl+2,q,20,2);System.arraycopy(p,hl,q,22,2);
                int len=8+d.length;q[24]=(byte)(len>>8);q[25]=(byte)len;System.arraycopy(d,0,q,28,d.length);
                int sum=0;for(int x=0;x<20;x+=2)sum+=((q[x]&255)<<8)|(q[x+1]&255);while(sum>>16!=0)sum=(sum&0xffff)+(sum>>16);sum=~sum;q[10]=(byte)(sum>>8);q[11]=(byte)sum;
                synchronized(out){out.write(q);}
            }catch(IOException e){}}});
        }}catch(IOException e){}pool.shutdown();}}.start();
        return START_STICKY;
    }
    void close(){try{if(fd!=null)fd.close();}catch(IOException e){}fd=null;}
    public void onRevoke(){close();stopSelf();}
    public void onDestroy(){close();}
}
