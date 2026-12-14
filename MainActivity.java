package com.eclipsion.rpg;

import android.app.Activity;
import android.os.Bundle;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import java.util.*;

public class MainActivity extends Activity {
    private Game game;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); immersive(); game = new Game(this); setContentView(game);
    }
    private void immersive() { getWindow().getDecorView().setSystemUiVisibility(5894 | View.SYSTEM_UI_FLAG_LAYOUT_STABLE); }
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if(f) immersive(); }
    @Override protected void onPause() { super.onPause(); if(game!=null) game.save(); }
    @Override public void onBackPressed() { if(game!=null) game.back(); }

    static class Hero {
        final String name, job, skill; final int color, baseHp, baseMp, baseAtk;
        int hp, mp;
        Hero(String n,String j,String s,int c,int h,int m,int a){name=n;job=j;skill=s;color=c;baseHp=h;baseMp=m;baseAtk=a;hp=h;mp=m;}
    }
    static class Enemy {
        String name; int hp,max,atk,xp,gold,color; boolean boss;
        Enemy(String n,int h,int a,int x,int g,int c,boolean b){name=n;hp=max=h;atk=a;xp=x;gold=g;color=c;boss=b;}
    }
    static class Hit {
        RectF r; Runnable action;
        Hit(float x,float y,float w,float h,Runnable a){r=new RectF(x,y,x+w,y+h);action=a;}
    }
    static class Game extends View {
        static final int W=960,H=540, COLS=22,ROWS=14;
        static final int GOLD=0xffe2c68c, WHITE=0xfff0f3fb, MUTED=0xffa7b5cd, INK=0xff101827;
        final Paint p=new Paint(3); final Random rng=new Random(); final ArrayList<Hit> hits=new ArrayList<>();
        final SharedPreferences prefs;
        final Hero[] party={new Hero("Kael","Vanguard","Radiant Slash",0xffd6a25b,120,24,25),new Hero("Lyra","Arcanist","Starfire",0xff9a9cf4,80,48,18),new Hero("Seren","Oracle","Mend All",0xff72d5b3,95,42,15)};
        int level=1,xp=0,gold=60,potions=4,ethers=2,weapon=0,armor=0,stage=0,region=0,px=4,py=7,steps=0,turn=0;
        String screen="title",notice="",battleLog="",returnScreen="world";
        Enemy enemy; boolean active=false; long lastMove=0; int heldX=0,heldY=0; int frame=0;
        final String[] regions={"Aster Vale","Whisperwood","Obsidian Citadel"};
        final int[][] tiles=new int[ROWS][COLS];
        Game(Context c){super(c);prefs=c.getSharedPreferences("eclipsion_save_v1",0);setFocusable(true);generate();}
        int maxHp(Hero h){return h.baseHp+(level-1)*19;}
        int maxMp(Hero h){return h.baseMp+(level-1)*6;}
        int atk(Hero h){return h.baseAtk+(level-1)*5+weapon*6;}
        int need(){return 50+level*35;}
        void restore(){for(Hero h:party){h.hp=maxHp(h);h.mp=maxMp(h);}}
        void fresh(){level=1;xp=0;gold=60;potions=4;ethers=2;weapon=armor=stage=region=steps=0;px=4;py=7;enemy=null;restore();generate();active=true;screen="dialog";notice="The Moonheart has shattered. Elder Iona asks your party to travel east into Whisperwood and recover its missing shard.";save();}
        void save(){if(!active||screen.equals("battle")||screen.equals("defeat"))return; SharedPreferences.Editor e=prefs.edit().putBoolean("exists",true).putInt("level",level).putInt("xp",xp).putInt("gold",gold).putInt("potions",potions).putInt("ethers",ethers).putInt("weapon",weapon).putInt("armor",armor).putInt("stage",stage).putInt("region",region).putInt("px",px).putInt("py",py); for(int i=0;i<party.length;i++)e.putInt("hp"+i,party[i].hp).putInt("mp"+i,party[i].mp);e.apply();}
        void load(){if(!prefs.getBoolean("exists",false))return;level=prefs.getInt("level",1);xp=prefs.getInt("xp",0);gold=prefs.getInt("gold",60);potions=prefs.getInt("potions",4);ethers=prefs.getInt("ethers",2);weapon=prefs.getInt("weapon",0);armor=prefs.getInt("armor",0);stage=prefs.getInt("stage",0);region=prefs.getInt("region",0);px=prefs.getInt("px",4);py=prefs.getInt("py",7);for(int i=0;i<3;i++){party[i].hp=prefs.getInt("hp"+i,maxHp(party[i]));party[i].mp=prefs.getInt("mp"+i,maxMp(party[i]));}enemy=null;steps=0;active=true;screen="world";notice="Adventure restored.";generate();}
        void back(){heldX=heldY=0;if(screen.equals("battle")||screen.equals("defeat"))return;if(screen.equals("world")){save();screen="title";}else if(!screen.equals("title")){screen="world";save();}invalidate();}
        void generate(){Random r=new Random(441+region*17);for(int y=0;y<ROWS;y++)for(int x=0;x<COLS;x++){tiles[y][x]=(x==0||y==0||x==COLS-1||y==ROWS-1)?1:(r.nextInt(100)<22?1:0);if(y>=6&&y<=8||x==4||x==17)tiles[y][x]=0;}tiles[7][4]=0;tiles[7][20]=0;tiles[7][1]=0;tiles[5][17]=0;tiles[6][17]=0;tiles[7][17]=0;}
        String quest(){switch(stage){case 0:return "Recover the Moonheart shard in Whisperwood.";case 1:return "Enter the Citadel and defeat the Eclipse Warden.";default:return "The Moonheart is restored. Explore and train freely.";}}
        String objective(){return stage==0?"East to Whisperwood / shrine":stage==1?"East to Citadel / shrine":"Campaign complete";}
        void move(int dx,int dy){if(!screen.equals("world"))return;int nx=px+dx,ny=py+dy;if(ny<1||ny>=ROWS-1)return;
            if(nx>=21&&py==7){if(region==2){notice="The citadel is the eastern limit.";return;}if(region==1&&stage==0){notice="Recover the shard at the forest shrine first.";return;}region++;px=1;py=7;steps=0;generate();notice="Entered "+regions[region];save();return;}
            if(nx<=0&&py==7){if(region==0)return;region--;px=20;py=7;steps=0;generate();notice="Entered "+regions[region];save();return;}
            if(nx<1||nx>=COLS-1||tiles[ny][nx]==1)return;px=nx;py=ny;steps++;
            if(region>0 && steps>=5 && rng.nextInt(100)<20 && !(px>=16&&py>=5&&py<=8)){steps=0;startBattle(false);}else save();
        }
        void interact(){if(region==0&&Math.abs(px-4)+Math.abs(py-7)<=2){screen="shop";notice="Welcome, traveler.";return;}
            if(region>0&&Math.abs(px-17)+Math.abs(py-5)<=2){if((region==1&&stage==0)||(region==2&&stage==1))startBattle(true);else{notice="The shrine glows with quiet light.";}return;}notice="Approach the village or a glowing shrine, then tap Interact.";}
        void startBattle(boolean boss){save();if(boss){enemy=region==1?new Enemy("Thorn Revenant",240,17,125,100,0xff9acb76,true):new Enemy("Eclipse Warden",430,24,250,200,0xffb28afb,true);}else{String[] names=region==1?new String[]{"Mire Wolf","Briar Fiend","Moon Wisp"}:new String[]{"Ash Knight","Void Hound","Night Specter"};enemy=new Enemy(names[rng.nextInt(3)],(region==1?92:165)+rng.nextInt(25),region==1?11:18,region==1?40:70,region==1?23:42,region==1?0xff86a97b:0xffba8d99,false);}turn=firstAlive();screen="battle";battleLog=enemy.name+" approaches!";if(turn<0)screen="defeat";}
        int firstAlive(){for(int i=0;i<3;i++)if(party[i].hp>0)return i;return -1;}
        int hurt(int base){int d=Math.max(1,base+rng.nextInt(7)-3);enemy.hp=Math.max(0,enemy.hp-d);return d;}
        void act(int action){if(!screen.equals("battle")||enemy==null||turn<0)return;Hero h=party[turn];String msg;
            switch(action){case 0:msg=h.name+" strikes for "+hurt(atk(h))+" damage.";break;
            case 1:int cost=turn==0?6:turn==1?8:10;if(h.mp<cost){battleLog="Not enough MP.";return;}h.mp-=cost;if(turn==2){for(Hero a:party)if(a.hp>0)a.hp=Math.min(maxHp(a),a.hp+34+level*6);msg="Seren restores the party's HP.";}else msg=h.skill+" deals "+hurt(atk(h)*(turn==0?2:2)+level*3)+" damage!";break;
            case 2:if(potions==0){battleLog="No potions remaining.";return;}potions--;Hero target=h;for(Hero a:party)if(a.hp>0&&a.hp/(float)maxHp(a)<target.hp/(float)maxHp(target))target=a;target.hp=Math.min(maxHp(target),target.hp+65);msg="Potion heals "+target.name+".";break;
            case 3:if(ethers==0){battleLog="No ethers remaining.";return;}ethers--;Hero mt=h;for(Hero a:party)if(a.hp>0&&a.mp/(float)maxMp(a)<mt.mp/(float)maxMp(mt))mt=a;mt.mp=Math.min(maxMp(mt),mt.mp+25);msg="Ether restores "+mt.name+"'s MP.";break;
            default:if(enemy.boss){battleLog="Cannot flee a guardian.";return;}if(rng.nextInt(100)<70){enemy=null;screen="world";notice="Escaped the encounter.";save();return;}msg="Escape failed!";}
            if(enemy.hp<=0){win();return;}
            int next=-1;for(int i=turn+1;i<3;i++)if(party[i].hp>0){next=i;break;}if(next>=0){turn=next;battleLog=msg;return;}
            ArrayList<Hero> living=new ArrayList<>();for(Hero a:party)if(a.hp>0)living.add(a);if(living.isEmpty()){screen="defeat";return;}Hero victim=living.get(rng.nextInt(living.size()));int dmg=Math.max(1,enemy.atk+rng.nextInt(7)-armor*3);victim.hp=Math.max(0,victim.hp-dmg);battleLog=msg+" "+enemy.name+" hits "+victim.name+" for "+dmg+".";turn=firstAlive();if(turn<0)screen="defeat";
        }
        void win(){String n=enemy.name;int earned=enemy.gold,experience=enemy.xp;gold+=earned;xp+=experience;int old=level;while(xp>=need()){xp-=need();level++;restore();}if(enemy.boss){stage=Math.max(stage,region);restore();potions+=2;ethers++;}enemy=null;screen="victory";notice=n+" defeated!  +"+earned+" gold / +"+experience+" XP"+(level>old?" / Level "+level+"!":"");if(stage==1&&n.equals("Thorn Revenant"))notice+="\nMoonheart shard recovered. The Citadel is now open.";if(stage==2&&n.equals("Eclipse Warden"))notice+="\nThe Moonheart shines again. The campaign is complete!";save();}
        void buy(int type){int price=type==0?15:type==1?20:type==2?25:type==3?85+weapon*40:75+armor*35;if(gold<price){notice="Not enough gold.";return;}gold-=price;if(type==0)potions++;if(type==1)ethers++;if(type==2)restore();if(type==3)weapon++;if(type==4)armor++;notice="Purchase complete.";save();}
        void color(int c){p.setColor(c);p.setStyle(Paint.Style.FILL);p.setShader(null);}
        void rect(Canvas c,float x,float y,float w,float h,int col){color(col);c.drawRect(x,y,x+w,y+h,p);}
        void round(Canvas c,float x,float y,float w,float h,float r,int col){color(col);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
        void circle(Canvas c,float x,float y,float r,int col){color(col);c.drawCircle(x,y,r,p);}
        void poly(Canvas c,int col,float... v){color(col);Path path=new Path();path.moveTo(v[0],v[1]);for(int i=2;i<v.length;i+=2)path.lineTo(v[i],v[i+1]);path.close();c.drawPath(path,p);}
        void text(Canvas c,String s,float x,float y,float size,int col){color(col);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextSize(size);p.setTextAlign(Paint.Align.LEFT);c.drawText(s,x,y,p);}
        void center(Canvas c,String s,float x,float y,float size,int col){color(col);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);p.setTextAlign(Paint.Align.LEFT);}
        void wrap(Canvas c,String s,float x,float y,float width,float size,int col){float yy=y;for(String paragraph:s.split("\n")){String line="";for(String word:paragraph.split(" ")){String candidate=line.isEmpty()?word:line+" "+word;p.setTextSize(size);if(!line.isEmpty()&&p.measureText(candidate)>width){text(c,line,x,yy,size,col);yy+=size+8;line=word;}else line=candidate;}text(c,line,x,yy,size,col);yy+=size+8;}}
        void bar(Canvas c,float x,float y,float w,float h,int val,int max,int col){round(c,x,y,w,h,4,0xff29364a);if(val>0)round(c,x,y,w*Math.min(1f,val/(float)max),h,4,col);}
        void button(Canvas c,String s,float x,float y,float w,float h,Runnable a){round(c,x,y,w,h,8,0xff25354d);round(c,x+2,y+2,w-4,2,2,0xff67809e);center(c,s,x+w/2,y+h/2+6,18,WHITE);hits.add(new Hit(x,y,w,h,a));}
        void panel(Canvas c,float x,float y,float w,float h){round(c,x,y,w,h,12,0xff53647a);round(c,x+2,y+2,w-4,h-4,10,0xff142034);}
        void backdrop(Canvas c){color(INK);p.setShader(new LinearGradient(0,0,0,H,0xff111a36,0xff090f19,Shader.TileMode.CLAMP));c.drawRect(0,0,W,H,p);p.setShader(null);for(int i=0;i<65;i++){float x=(i*137+31)%W,y=(i*79+9)%320;circle(c,x,y,i%5==0?1.8f:0.8f,0xff869ab8);}circle(c,730,113,67,0xffb8cce5);circle(c,753,94,63,0xff17233b);poly(c,0xff1b2c46,0,390,110,250,215,355,360,205,510,375,660,245,820,370,960,250,960,540,0,540);poly(c,0xff101c30,0,440,200,328,330,425,530,318,680,430,840,337,960,400,960,540,0,540);}
        void crystal(Canvas c,float x,float y,float s,int col){circle(c,x,y,s*.8f,0x2238dfff);poly(c,col,x,y-s,x+s*.48f,y,x,y+s,x-s*.48f,y);poly(c,0x66ffffff,x,y-s,x,y+s,x-s*.48f,y);}
        void heroSprite(Canvas c,Hero h,float x,float y,float s){color(0x66000000);c.drawOval(x-s*.5f,y-s*.12f,x+s*.5f,y+s*.12f,p);poly(c,h.color,x-s*.23f,y-s*.80f,x+s*.23f,y-s*.80f,x+s*.42f,y-s*.13f,x-s*.42f,y-s*.13f);rect(c,x-s*.20f,y-s*.30f,s*.14f,s*.27f,0xff263143);rect(c,x+s*.06f,y-s*.30f,s*.14f,s*.27f,0xff263143);circle(c,x,y-s*.83f,s*.21f,0xffedc6a0);poly(c,0xff303044,x-s*.24f,y-s*.86f,x-s*.14f,y-s*1.08f,x+s*.16f,y-s*1.08f,x+s*.24f,y-s*.86f);rect(c,x-s*.18f,y-s*.55f,s*.36f,s*.07f,0xffe4c386);if(h==party[0]){poly(c,0xffd8e3f6,x+s*.36f,y-s*.34f,x+s*.70f,y-s*1.12f,x+s*.76f,y-s*1.19f,x+s*.69f,y-s*.91f,x+s*.46f,y-s*.31f);}else{rect(c,x+s*.36f,y-s*.82f,s*.06f,s*.82f,0xffa57f58);crystal(c,x+s*.39f,y-s*.88f,s*.18f,h.color);}}
        void titleScreen(Canvas c){backdrop(c);crystal(c,480,124,58,0xff86caff);center(c,"E C L I P S I O N",480,230,56,GOLD);center(c,"CHRONICLES OF THE FALLEN",480,266,21,WHITE);center(c,"Three heroes. One shattered moon. A world in shadow.",480,310,18,MUTED);button(c,"New Adventure",330,345,300,52,()->{if(prefs.getBoolean("exists",false)){screen="confirm";}else fresh();});if(prefs.getBoolean("exists",false))button(c,"Continue",330,410,300,52,this::load);center(c,"OFFLINE RPG   •   VERSION 1.0",480,512,14,MUTED);}
        void drawWorld(Canvas c){rect(c,0,0,W,H,0xff0d1727);panel(c,12,10,936,51);text(c,regions[region],27,42,23,GOLD);text(c,"Lv "+level+"    Gold "+gold+"    Potions "+potions,300,40,17,WHITE);button(c,"Party",716,17,102,37,()->{screen="party";});button(c,"Menu",829,17,103,37,()->{save();screen="title";});float ox=14,oy=72,sz=30;
            for(int y=0;y<ROWS;y++)for(int x=0;x<COLS;x++){float a=ox+x*sz,b=oy+y*sz;int base=region==0?0xff345c48:region==1?0xff244b45:0xff464457;rect(c,a,b,sz,sz,((x+y)%2==0)?base:base+0x00040403);if(y==7)rect(c,a,b+2,sz,26,region==2?0xff6a626d:0xff89765a);if(tiles[y][x]==1){if(region==2){poly(c,0xff747181,a+2,b+27,a+7,b+7,a+20,b+2,a+28,b+26);poly(c,0xff514d61,a+20,b+2,a+28,b+26,a+15,b+27);}else{rect(c,a+13,b+15,5,13,0xff665039);poly(c,region==0?0xff244a37:0xff143c36,a+15,b+1,a+2,b+23,a+28,b+23);poly(c,0xff4b7853,a+15,b+1,a+15,b+23,a+2,b+23);}}else if((x*13+y*7)%11==0&&y!=7){circle(c,a+8,b+20,2,0xff93ae83);circle(c,a+20,b+9,1.4f,0xffb7c79d);}}
            if(region==0){for(int i=0;i<3;i++){float a=ox+(3+i*2)*sz,b=oy+4*sz;rect(c,a,b+14,43,35,0xffa78d72);poly(c,0xffa15651,a-5,b+17,a+22,b-4,a+48,b+17);rect(c,a+17,b+30,10,19,0xff523e3c);}center(c,"VILLAGE",ox+4*sz,oy+6*sz+5,12,WHITE);}else{float a=ox+17*sz+15,b=oy+5*sz+15;round(c,a-20,b-16,40,35,5,0xff77788a);crystal(c,a,b-7,20,region==1?0xff91e6c4:0xffcba2ff);}
            center(c,"‹",ox+15,oy+7*sz+23,23,WHITE);center(c,"›",ox+21*sz+15,oy+7*sz+23,23,WHITE);heroSprite(c,party[0],ox+px*sz+15,oy+py*sz+27,29);panel(c,685,72,263,420);text(c,"CURRENT QUEST",700,103,15,GOLD);wrap(c,quest(),700,129,231,17,WHITE);text(c,objective(),700,210,13,MUTED);button(c,"Interact",700,225,232,46,this::interact);button(c,"▲",790,287,54,48,()->{});button(c,"◀",730,340,54,48,()->{});button(c,"▼",790,340,54,48,()->{});button(c,"▶",850,340,54,48,()->{});text(c,"Hold arrows to move",700,418,15,MUTED);text(c,"XP "+xp+" / "+need(),700,446,15,WHITE);bar(c,700,457,232,10,xp,need(),GOLD);rect(c,0,500,W,40,0xff142034);wrap(c,notice,18,521,925,15,WHITE);}
        void drawEnemy(Canvas c,float x,float y){float s=enemy.boss?115:78;int co=enemy.color;color(0x66000000);c.drawOval(x-s*.95f,y-12,x+s*.95f,y+12,p);poly(c,0xff272638,x-s*.75f,y-8,x-s*.70f,y-s*.85f,x-s*.35f,y-s*.58f,x,y-s*1.32f,x+s*.35f,y-s*.58f,x+s*.70f,y-s*.85f,x+s*.75f,y-8);poly(c,co,x,y-s*1.14f,x+s*.44f,y-s*.72f,x+s*.28f,y-8,x-s*.28f,y-8,x-s*.44f,y-s*.72f);poly(c,0xffe4e0cf,x-s*.34f,y-s*.96f,x-s*.60f,y-s*1.40f,x-s*.10f,y-s*1.04f);poly(c,0xffe4e0cf,x+s*.34f,y-s*.96f,x+s*.60f,y-s*1.40f,x+s*.10f,y-s*1.04f);circle(c,x-s*.14f,y-s*.80f,5,0xffffe9a1);circle(c,x+s*.14f,y-s*.80f,5,0xffffe9a1);crystal(c,x,y-s*.40f,s*.16f,0xffe1c9ff);}
        void drawBattle(Canvas c){backdrop(c);panel(c,12,10,936,48);text(c,"ENCOUNTER  /  "+regions[region],27,40,20,GOLD);text(c,enemy.boss?"GUARDIAN":"WILD ENEMY",750,40,17,WHITE);drawEnemy(c,690,285);center(c,enemy.name,690,310,23,WHITE);bar(c,550,323,280,12,enemy.hp,enemy.max,0xffd96975);center(c,enemy.hp+" / "+enemy.max+" HP",690,355,16,MUTED);for(int i=0;i<3;i++){Hero h=party[i];float x=125+i*120;float y=269+(i%2)*20;if(i==turn)circle(c,x,y-18,49,0x336ed7ff);heroSprite(c,h,x,y,70);if(h.hp==0)center(c,"KO",x,y-40,24,0xffff6b79);center(c,h.name,x,y+23,17,WHITE);}panel(c,12,365,936,163);text(c,"TURN: "+party[turn].name+"  /  "+party[turn].job,25,389,17,GOLD);wrap(c,battleLog,25,412,910,15,WHITE);String skill=party[turn].skill+" ("+(turn==0?6:turn==1?8:10)+" MP)";button(c,"Attack",25,460,165,52,()->act(0));button(c,skill,199,460,215,52,()->act(1));button(c,"Potion "+potions,423,460,151,52,()->act(2));button(c,"Ether "+ethers,583,460,151,52,()->act(3));button(c,"Flee",743,460,190,52,()->act(4));for(int i=0;i<3;i++){Hero h=party[i];float x=18+i*158;bar(c,x,318,143,7,h.hp,maxHp(h),0xff73d69d);bar(c,x,330,143,6,h.mp,maxMp(h),0xff77a6f4);text(c,"HP "+h.hp+"  MP "+h.mp,x,350,14,WHITE);}}
        void drawParty(Canvas c){backdrop(c);text(c,"YOUR PARTY",28,48,32,GOLD);text(c,"Level "+level+"   XP "+xp+"/"+need()+"   Gold "+gold,28,76,19,WHITE);for(int i=0;i<3;i++){Hero h=party[i];float x=24+i*310;panel(c,x,95,292,332);heroSprite(c,h,x+145,220,91);center(c,h.name,x+146,251,25,GOLD);center(c,h.job,x+146,278,18,MUTED);text(c,"HP "+h.hp+" / "+maxHp(h),x+18,307,17,WHITE);bar(c,x+18,314,256,9,h.hp,maxHp(h),0xff73d69d);text(c,"MP "+h.mp+" / "+maxMp(h),x+18,348,17,WHITE);bar(c,x+18,355,256,9,h.mp,maxMp(h),0xff77a6f4);text(c,"ATK "+atk(h)+"   •   "+h.skill,x+18,395,15,WHITE);}text(c,"Equipment: Weapon +"+weapon+"  /  Armor +"+armor+"     Potions: "+potions+"   Ethers: "+ethers,28,461,19,WHITE);button(c,"Back",744,474,188,50,()->{screen="world";});}
        void drawShop(Canvas c){backdrop(c);text(c,"ASTER VALE  /  MERCHANT & INN",30,46,27,GOLD);text(c,"Gold: "+gold,30,78,22,WHITE);String[] labels={"Healing potion","Mana ether","Rest at inn","Upgrade weapons","Upgrade armor"};String[] detail={"Restores 65 HP in combat","Restores 25 MP in combat","Fully restores all party members","+6 attack to each hero","Reduces enemy damage by 3"};int[] prices={15,20,25,85+weapon*40,75+armor*35};for(int i=0;i<5;i++){float y=100+i*69;panel(c,25,y,908,60);text(c,labels[i],44,y+24,20,WHITE);text(c,detail[i],44,y+47,15,MUTED);final int j=i;button(c,"Buy  "+prices[i]+" G",738,y+7,177,46,()->buy(j));}text(c,notice,28,480,18,GOLD);button(c,"Leave",750,467,183,52,()->{screen="world";save();});}
        void modal(Canvas c,String title,String body,String label,Runnable action){backdrop(c);panel(c,120,112,720,320);center(c,title,480,164,32,GOLD);wrap(c,body,160,218,640,22,WHITE);button(c,label,330,347,300,54,action);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(0xff080c14);float scale=Math.min(getWidth()/(float)W,getHeight()/(float)H);c.save();c.translate((getWidth()-W*scale)/2,(getHeight()-H*scale)/2);c.scale(scale,scale);hits.clear();long now=android.os.SystemClock.uptimeMillis();if((heldX!=0||heldY!=0)&&now-lastMove>=155){lastMove=now;move(heldX,heldY);}switch(screen){case "title":titleScreen(c);break;case "confirm":modal(c,"Start over?","Starting a new adventure replaces your saved campaign.","Start new game",this::fresh);button(c,"Cancel",380,443,200,45,()->{screen="title";});break;case "dialog":modal(c,"The Shattered Moon",notice,"Begin journey",()->{screen="world";notice="Visit the village merchant or head east.";save();});break;case "world":drawWorld(c);break;case "battle":drawBattle(c);break;case "party":drawParty(c);break;case "shop":drawShop(c);break;case "victory":modal(c,stage==2?"VICTORY / MOONHEART":"VICTORY",notice,"Continue",()->{screen="world";notice=stage==2?"Campaign complete!":"Your party is ready to travel.";save();});break;case "defeat":modal(c,"The party has fallen","Return to Aster Vale with full health. You lose half of your current gold.","Return to village",()->{gold/=2;region=0;px=4;py=7;enemy=null;restore();generate();screen="world";notice="Restored at the village.";save();});break;default:screen="title";}c.restore();if(heldX!=0||heldY!=0)postInvalidateDelayed(35);}
        @Override public boolean onTouchEvent(android.view.MotionEvent e){float scale=Math.min(getWidth()/(float)W,getHeight()/(float)H);if(scale<=0)return true;float x=(e.getX()-(getWidth()-W*scale)/2)/scale,y=(e.getY()-(getHeight()-H*scale)/2)/scale;int a=e.getActionMasked();if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){heldX=heldY=0;invalidate();return true;}if(a==MotionEvent.ACTION_DOWN){if(screen.equals("world")){if(x>=790&&x<=844&&y>=287&&y<=335)heldY=-1;else if(x>=730&&x<=784&&y>=340&&y<=388)heldX=-1;else if(x>=790&&x<=844&&y>=340&&y<=388)heldY=1;else if(x>=850&&x<=904&&y>=340&&y<=388)heldX=1;if(heldX!=0||heldY!=0){lastMove=android.os.SystemClock.uptimeMillis();move(heldX,heldY);invalidate();return true;}}for(int i=hits.size()-1;i>=0;i--){Hit h=hits.get(i);if(h.r.contains(x,y)){h.action.run();performClick();invalidate();return true;}}}return true;}
        @Override public boolean performClick(){super.performClick();return true;}
    }
}
