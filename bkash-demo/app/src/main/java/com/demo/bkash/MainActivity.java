package com.demo.bkash;

import android.app.*;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import java.text.DecimalFormat;

public class MainActivity extends Activity {
    final int pink=Color.rgb(215,0,90), ink=Color.rgb(45,35,42), pale=Color.rgb(255,241,247);
    double balance=12500.00; boolean hidden=false;
    LinearLayout root, body;
    String[] actions={"Send Money","Mobile Recharge","Cash Out","Payment","Add Money","Pay Bill","Savings","More"};
    String[] symbols={"➤","▣","৳","▤","+","▥","◇","•••"};
    @Override public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(pink); getWindow().setNavigationBarColor(Color.WHITE); getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR); render();}
    GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void pad(View v,int a){v.setPadding(a,a,a,a);}
    void render(){
        root=column();root.setBackgroundColor(Color.rgb(248,247,249));
        ScrollView sc=new ScrollView(this);sc.setFillViewport(true);body=column();sc.addView(body);root.addView(sc);setContentView(root);
        LinearLayout top=column();top.setPadding(20,18,20,22);top.setBackground(bg(pink,0));
        LinearLayout tr=row();TextView brand=text("Bkash",27,Color.WHITE,true);tr.addView(brand);Space sp=new Space(this);tr.addView(sp,new LinearLayout.LayoutParams(0,1,1));TextView demo=text("DEMO APP",11,Color.WHITE,true);demo.setPadding(10,7,10,7);demo.setBackground(bg(0x55FFFFFF,30));tr.addView(demo);top.addView(tr);
        TextView greeting=text("স্বাগতম",15,Color.WHITE,false);greeting.setPadding(0,17,0,4);top.addView(greeting);
        TextView phone=text("01XXXXXXXXX",13,0xFFFFDCE9,false);top.addView(phone);
        LinearLayout bal=column();bal.setPadding(16,14,16,14);bal.setBackground(bg(Color.WHITE,18));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=18;top.addView(bal,bp);
        LinearLayout br=row();br.addView(text("আমার ব্যালেন্স",14,ink,false));Space s2=new Space(this);br.addView(s2,new LinearLayout.LayoutParams(0,1,1));TextView eye=text(hidden?"দেখুন":"লুকান",12,pink,true);br.addView(eye);eye.setOnClickListener(v->{hidden=!hidden;render();});bal.addView(br);
        TextView amount=text(hidden?"৳ ••••••":"৳ "+new DecimalFormat("#,##0.00").format(balance),28,ink,true);amount.setPadding(0,8,0,0);bal.addView(amount);
        body.addView(top);
        TextView notice=text("শুধুমাত্র অনুশীলন ও বিনোদনের জন্য • কোনো আসল টাকা নয়",11,pink,true);notice.setGravity(Gravity.CENTER);notice.setPadding(12,11,12,11);notice.setBackgroundColor(pale);body.addView(notice);
        TextView title=text("সেবাসমূহ",19,ink,true);title.setPadding(18,20,18,12);body.addView(title);
        android.widget.GridLayout grid=new android.widget.GridLayout(this);grid.setColumnCount(4);grid.setPadding(8,0,8,4);
        for(int i=0;i<actions.length;i++){final String a=actions[i];LinearLayout tile=column();tile.setGravity(Gravity.CENTER);tile.setPadding(4,12,4,12);TextView icon=text(symbols[i],24,pink,true);icon.setGravity(Gravity.CENTER);icon.setBackground(bg(pale,18));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(54,54);tile.addView(icon,ip);TextView label=text(a,11,ink,true);label.setGravity(Gravity.CENTER);label.setPadding(0,8,0,0);tile.addView(label);tile.setOnClickListener(v->action(a));android.widget.GridLayout.LayoutParams gp=new android.widget.GridLayout.LayoutParams();gp.width=0;gp.columnSpec=android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED,1f);grid.addView(tile,gp);}
        body.addView(grid);
        LinearLayout section=column();section.setPadding(18,14,18,18);section.setBackgroundColor(Color.WHITE);
        LinearLayout heading=row();heading.addView(text("সাম্প্রতিক লেনদেন",18,ink,true));Space sx=new Space(this);heading.addView(sx,new LinearLayout.LayoutParams(0,1,1));TextView all=text("সব দেখুন",12,pink,true);heading.addView(all);section.addView(heading);
        addTxn(section,"মোবাইল রিচার্জ","আজ • ০৯:৪২","− ৳ ৫০.০০");
        addTxn(section,"ডেমো পেমেন্ট","গতকাল • ১৮:২০","− ৳ ১২০.০০");
        addTxn(section,"অ্যাড মানি","২৮ ডিসেম্বর • ১২:১৫","+ ৳ ১,০০০.০০");
        body.addView(section);
        TextView foot=text("এটি bKash-এর অফিসিয়াল অ্যাপ নয়। সব তথ্য কাল্পনিক।",10,Color.GRAY,false);foot.setGravity(Gravity.CENTER);foot.setPadding(10,18,10,26);body.addView(foot);
    }
    void addTxn(LinearLayout box,String name,String date,String amt){LinearLayout r=row();r.setPadding(0,16,0,12);LinearLayout c=column();c.addView(text(name,14,ink,true));c.addView(text(date,11,Color.GRAY,false));r.addView(c,new LinearLayout.LayoutParams(0,-2,1));r.addView(text(amt,14,amt.startsWith("+")?0xFF16834A:ink,true));box.addView(r);View line=new View(this);line.setBackgroundColor(0xFFEFECEF);box.addView(line,new LinearLayout.LayoutParams(-1,1));}
    void action(String a){
        if(a.equals("Add Money")){new AlertDialog.Builder(this).setTitle("ডেমো Add Money").setMessage("এখানে শুধু কাল্পনিক ব্যালেন্স যোগ হবে।").setPositiveButton("৳ ৫০০ যোগ", (d,w)->{balance+=500;render();Toast.makeText(this,"ডেমো ব্যালেন্স যোগ হয়েছে",Toast.LENGTH_SHORT).show();}).setNegativeButton("বাতিল",null).show();return;}
        LinearLayout form=column();form.setPadding(20,8,20,4);EditText number=new EditText(this);number.setHint(a.equals("Mobile Recharge")?"মোবাইল নম্বর":"প্রাপক / মার্চেন্ট নম্বর");number.setInputType(InputType.TYPE_CLASS_PHONE);form.addView(number);EditText amount=new EditText(this);amount.setHint("টাকার পরিমাণ");amount.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);form.addView(amount);
        new AlertDialog.Builder(this).setTitle(a+" • Demo").setView(form).setPositiveButton("নিশ্চিত করুন",(d,w)->{String n=number.getText().toString(),m=amount.getText().toString();if(n.trim().isEmpty()||m.trim().isEmpty()){Toast.makeText(this,"ডেমো তথ্য পূরণ করুন",Toast.LENGTH_SHORT).show();return;}Toast.makeText(this,"ডেমো সফল! কোনো টাকা পাঠানো হয়নি।",Toast.LENGTH_LONG).show();}).setNegativeButton("বাতিল",null).show();
    }
}
