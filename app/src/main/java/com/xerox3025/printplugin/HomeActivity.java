package com.xerox3025.printplugin;
import android.app.AlertDialog;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.PreferenceManager;
import java.net.*;
import java.util.concurrent.*;
public class HomeActivity extends AppCompatActivity {
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private TextView status,ipLabel; private int bg,panel,ink,muted,accent,accentInk,generation; private LinearLayout root; private SharedPreferences prefs;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);prefs=PreferenceManager.getDefaultSharedPreferences(this);
  if(getSupportActionBar()!=null)getSupportActionBar().hide();
  boolean dark=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
  bg=Color.parseColor(dark?"#101318":"#F2F5FA");panel=Color.parseColor(dark?"#1C2430":"#FFFFFF");ink=Color.parseColor(dark?"#F3F6FB":"#162238");muted=Color.parseColor(dark?"#B2BED0":"#52647A");accent=Color.parseColor(dark?"#B7CCFF":"#315CCA");accentInk=Color.parseColor(dark?"#17294C":"#FFFFFF");
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(bg);root=column();root.setPadding(dp(20),dp(22),dp(20),dp(24));scroll.addView(root);setContentView(scroll);
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);LinearLayout brand=column();brand.addView(text("PRINTORA.",30,ink,true));brand.addView(text("LOCAL PRINT & SCAN",11,muted,true));header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));header.addView(button("Theme",panel,ink,this::chooseTheme));root.addView(header);gap(root,24);
  LinearLayout device=column();device.setPadding(dp(20),dp(20),dp(20),dp(18));device.setBackground(shape(panel,24));status=text("Checking connection…",13,muted,true);device.addView(status);ImageView art=new ImageView(this);art.setImageResource(R.drawable.printora_printer);art.setContentDescription("Printer illustration");device.addView(art,new LinearLayout.LayoutParams(-1,dp(125)));device.addView(text("Xerox WorkCentre 3025",22,ink,true));ipLabel=text("",14,muted,false);device.addView(ipLabel);gap(device,12);LinearLayout opts=new LinearLayout(this);half(opts,button("Change IP",bg,ink,this::editIp));half(opts,button("Refresh",bg,ink,this::refresh));device.addView(opts);root.addView(device);
  gap(root,22);root.addView(text("WORKSPACE",12,muted,true));gap(root,8);
  LinearLayout r1=new LinearLayout(this);half(r1,tile("01  PRINT","PDF & images",accent,accentInk,()->open(DocumentActivity.class)));half(r1,tile("02  SCAN","JPEG & PDF",panel,ink,()->open(ScanActivity.class)));root.addView(r1);gap(root,10);
  LinearLayout r2=new LinearLayout(this);half(r2,tile("03  HISTORY","Print job records",panel,ink,()->open(JobHistoryActivity.class)));half(r2,tile("04  SETTINGS","IP, tests & logs",panel,ink,()->open(SettingsActivity.class)));root.addView(r2);
  gap(root,22);root.addView(text("TOOLS",12,muted,true));gap(root,8);root.addView(button("Enable Android print service",panel,ink,()->startActivity(new Intent(Settings.ACTION_PRINT_SETTINGS))));gap(root,8);root.addView(button("Printer web console",panel,ink,this::webConsole));gap(root,8);root.addView(button("Find printer on Wi-Fi",panel,ink,()->new PrinterDiscovery(this).start()));gap(root,18);root.addView(text("Local network only • No account • No cloud",12,muted,false));
  if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED&&!prefs.getBoolean("printora_notification_asked",false)){prefs.edit().putBoolean("printora_notification_asked",true).apply();requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},201);}
 }
 @Override protected void onResume(){super.onResume();if(status!=null)refresh();}
 @Override protected void onDestroy(){generation++;worker.shutdownNow();super.onDestroy();}
 private String ip(){return prefs.getString("printer_ip","192.168.0.109").trim();}
 private void open(Class<?> c){startActivity(new Intent(this,c));}
 private void refresh(){final int token=++generation;String address=ip();ipLabel.setText("IP  "+address);status.setText("Checking IPP connection…");status.setTextColor(muted);worker.execute(()->{boolean ok=false;long start=System.nanoTime();if(validIp(address))try(Socket s=new Socket()){s.connect(new InetSocketAddress(address,631),2200);ok=true;}catch(Exception ignored){}final boolean reachable=ok;final long ms=(System.nanoTime()-start)/1000000;runOnUiThread(()->{if(isDestroyed()||token!=generation)return;status.setText(reachable?"● IPP reachable · "+ms+" ms":"○ Printer not reachable · check IP / Wi-Fi");status.setTextColor(reachable?Color.parseColor("#27866B"):muted);});});}
 static boolean validIp(String s){String[] p=s.split("\\.",-1);if(p.length!=4)return false;try{for(String a:p){if(!a.matches("[0-9]{1,3}")||Integer.parseInt(a)>255)return false;}return true;}catch(Exception e){return false;}}
 void setPrinterIp(String address){prefs.edit().putString("printer_ip",address).apply();refresh();}
 private void editIp(){EditText e=new EditText(this);e.setSingleLine();e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);e.setText(ip());AlertDialog d=new AlertDialog.Builder(this).setTitle("Printer IPv4 address").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();d.setOnShowListener(x->d.getButton(-1).setOnClickListener(v->{String a=e.getText().toString().trim();if(!validIp(a)){e.setError("Enter a valid IPv4 address");return;}setPrinterIp(a);d.dismiss();}));d.show();}
 private void webConsole(){if(!validIp(ip())){editIp();return;}try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("http://"+ip()+"/sws/index.html")));}catch(Exception e){Toast.makeText(this,"No browser available",Toast.LENGTH_SHORT).show();}}
 private void chooseTheme(){String[] names={"System","Light","Dark"};int[] modes={AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,AppCompatDelegate.MODE_NIGHT_NO,AppCompatDelegate.MODE_NIGHT_YES};new AlertDialog.Builder(this).setTitle("Appearance").setItems(names,(d,w)->{prefs.edit().putInt("printora_theme",modes[w]).apply();AppCompatDelegate.setDefaultNightMode(modes[w]);}).show();}
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 private GradientDrawable shape(int c,int radius){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(radius));return d;}
 private TextView button(String s,int c,int fg,Runnable r){TextView t=text(s,14,fg,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setBackground(shape(c,14));t.setOnClickListener(v->r.run());t.setFocusable(true);return t;}
 private LinearLayout tile(String s,String desc,int c,int fg,Runnable r){LinearLayout l=column();l.setPadding(dp(15),dp(20),dp(12),dp(18));l.setMinimumHeight(dp(108));l.setBackground(shape(c,20));l.addView(text(s,17,fg,true));gap(l,8);l.addView(text(desc,12,fg,false));l.setOnClickListener(v->r.run());l.setFocusable(true);l.setContentDescription(s+", "+desc);return l;}
 private void half(LinearLayout row,View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);if(row.getChildCount()>0)p.setMarginStart(dp(10));row.addView(v,p);}
 private void gap(LinearLayout l,int h){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(h)));}
}