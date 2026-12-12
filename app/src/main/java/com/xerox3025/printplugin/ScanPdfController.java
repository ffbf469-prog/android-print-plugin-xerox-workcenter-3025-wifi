package com.xerox3025.printplugin;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.widget.*;
import java.io.*;
import java.util.*;
final class ScanPdfController {
 static final int SAVE_PDF=672;private final ScanActivity activity;private final ArrayList<byte[]> pages=new ArrayList<>();private byte[] latest;private boolean added,busy;private final Button add,undo,export;private final TextView label;
 ScanPdfController(ScanActivity a,LinearLayout root){activity=a;LinearLayout panel=new LinearLayout(a);panel.setOrientation(1);label=new TextView(a);panel.addView(label);LinearLayout row=new LinearLayout(a);add=button(row,"Add page");undo=button(row,"Undo");export=button(row,"Save PDF");panel.addView(row);root.addView(panel);add.setOnClickListener(v->add());undo.setOnClickListener(v->{if(!pages.isEmpty()){byte[] last=pages.remove(pages.size()-1);if(last==latest)added=false;update();}});export.setOnClickListener(v->pick());update();}
 private Button button(LinearLayout row,String title){Button b=new Button(activity);b.setText(title);b.setAllCaps(false);b.setMinWidth(0);b.setPadding(0,0,0,0);row.addView(b,new LinearLayout.LayoutParams(0,-2,1));return b;}
 void resetCurrent(){latest=null;added=false;update();}
 void setCurrent(byte[] bytes){latest=bytes;added=false;update();}
 private void add(){if(latest==null||added||busy)return;long total=latest.length;for(byte[] x:pages)total+=x.length;if(pages.size()>=25||total>50L*1024*1024){Toast.makeText(activity,"Limit: 25 pages or 50 MB",Toast.LENGTH_LONG).show();return;}pages.add(latest);added=true;update();}
 private void update(){label.setText("PDF collection · "+pages.size()+" pages. Scan → Add page → Save PDF.");add.setEnabled(!busy&&latest!=null&&!added);undo.setEnabled(!busy&&!pages.isEmpty());export.setEnabled(!busy&&(!pages.isEmpty()||latest!=null));}
 private void pick(){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/pdf");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"Printora_"+System.currentTimeMillis()+".pdf");activity.startActivityForResult(i,SAVE_PDF);}
 void save(Uri uri){if(uri==null||busy)return;ArrayList<byte[]> snapshot=new ArrayList<>(pages);if(snapshot.isEmpty()&&latest!=null)snapshot.add(latest);if(snapshot.isEmpty())return;busy=true;update();new Thread(()->{String error=null;PdfDocument pdf=new PdfDocument();try(OutputStream out=activity.getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("Cannot open destination");int n=1;for(byte[] bytes:snapshot){Bitmap b=BitmapFactory.decodeByteArray(bytes,0,bytes.length);if(b==null)throw new IOException("Invalid scan");boolean landscape=b.getWidth()>b.getHeight();int w=landscape?842:595,h=landscape?595:842;PdfDocument.Page p=pdf.startPage(new PdfDocument.PageInfo.Builder(w,h,n++).create());try{DocumentActivity.fit(p.getCanvas(),b,new Rect(12,12,w-12,h-12));}finally{pdf.finishPage(p);b.recycle();}}pdf.writeTo(out);}catch(Exception e){error=e.getMessage();}finally{pdf.close();}final String message=error;activity.runOnUiThread(()->{if(activity.isDestroyed())return;busy=false;update();if(message==null)new AlertDialog.Builder(activity).setTitle("PDF saved").setMessage(snapshot.size()+" pages saved. Clear collection?").setNegativeButton("Keep",null).setPositiveButton("Clear",(d,w)->{pages.clear();latest=null;added=false;update();}).show();else Toast.makeText(activity,"PDF export failed: "+message,Toast.LENGTH_LONG).show();});}).start();}
}