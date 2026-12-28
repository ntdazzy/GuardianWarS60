"""Hai dải động tác riêng cho mỗi tướng, 52x52, 8 nhịp.
Màu lõi, dáng chính và chùm tia dùng chung một bảng 16 màu trong mỗi tệp.
"""
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent / 'res' / 'land'
# Dòng theo đúng thứ tự 56 tướng trong data.bin. Màu và hình độc lập với sát thương.
PAIRS = """slash rally ffea74
axe cleave ffc568
heal blossom 56ffa0
ore shield f5bd54
arrow sight 82f4bd
heal rune 60d5ff
slash knives fc715a
quake moon e39afe
bats fangs f33f68
wind cyclone 70fadc
fire sun ff612c
blossom wings ff9bd9
hammer shield f9bc5a
fire inferno ff8037
arrow rain 5fe9ff
bullet sight ffad4d
heal wings c99cff
knives smoke 8f91ff
bolt storm 6aafff
venom plague 8ef237
cleave cyclone 5dddda
rune wings ffdc7a
beam halo fff08d
beam flare ff436b
spear rally 9ae7ff
claws cyclone f9474f
cleave shield ff8234
claws halo f9e29c
hammer rally f19e47
crystal icefall 58c5ff
fan cyclone ff82cf
wave storm 5ceffa
wind quake ffd279
cleave bamboo 93f58d
spear rain abef3c
claws spirit 80ce7b
return fire efdf62
spear halo edc16e
hammer spirit fcd345
arrow dragon ff7029
bullet icefall 68e0fe
frostfire sun 9fe5fc
knives cyclone 8fedfc
sight bombs ffc074
slash wings f8df64
missile storm 49aff8
cyclone spirit ac82ff
cards box f351ac
roots vines 94ea51
hammer rally f0ae56
ink ghost b34cfc
rose thorns ff4c87
pierce void b488ff
ghost spirit 53f6e6
shield halo 6be7ff
bolt flare b2e3ff""".splitlines()


def icon(kind, h, sk, t, color):
    frame = Image.new('P',(52,52))
    g = ImageDraw.Draw(frame)
    rand = random.Random(h*269 + sk*17)
    def point(a,r,x=26,y=26):
        return round(x+math.cos(a)*r), round(y+math.sin(a)*r)
    def stroke(pts,thick=2):
        g.line(pts,1,thick+3)
        g.line(pts,3,thick+1)
        g.line(pts,5,max(1,thick-1))
    def star(x,y,r):
        g.line((x-r,y,x+r,y),4)
        g.line((x,y-r,x,y+r),4)
        g.rectangle((x-1,y-1,x+1,y+1),5)
    def arc(x,y,a,r,length):
        pts=[point(a-i*.06,r,x,y) for i in range(length)]
        g.line(pts,1,5)
        g.line(pts[:-3],3,4)
        g.line(pts[:-5],5,1)
        star(*pts[0],2)
    def bolt(x,y):
        pts=[(x,y-32),(x-4,y-15),(x+3,y-16),(x-1,y+1)]
        stroke(pts,3)
        g.line([(x-2,y-11),(x+8,y-13),(x+11,y-8)],4)
    def ring(x,y,w,b,c):
        g.ellipse((x-w,y-b,x+w,y+b),outline=c)
    a=t*.52+h*.27
    rad=[6,12,17,20,22,23,24,25][t]
    if t<2:
        ring(26,26,rad,rad//2,3)
        star(26,26,4+t)
    if 1<=t<=6:
        if kind in ('slash','claws','cleave','wind','knives','cyclone','fan','return'):
            n={'claws':3,'knives':4,'cyclone':3,'fan':5,'return':2}.get(kind,1)
            for k in range(n):
                if kind=='claws':arc(21+k*5,24+k*3,1-t*.45,15,29)
                else:arc(26,26,a+k*math.tau/n,rad-k%2*5,36 if n==1 else 18)
            if kind in ('cleave','slash'):stroke([(8,41),(24,24),(45,8)],3)
        elif kind in ('heal','blossom','wings','rally','halo','moon','rune','shield'):
            ring(26,39,rad,7,3);ring(26,39,rad-3,5,5)
            if kind=='shield':
                pts=[(26,8),(40,15),(37,32),(26,41),(15,32),(12,15),(26,8)]
                stroke(pts);g.line((26,13,26,36),4,2)
            elif kind=='moon':
                g.ellipse((11,8,40,37),4);g.ellipse((18,4,44,29),0)
            elif kind=='wings':
                for s in (-1,1):
                    for k in range(4):stroke([(26,28+k),(26+s*(21-k*4),7+k*6+t)],2)
            elif kind in ('rune','halo','blossom'):
                for n in range(6):
                    u,v=point(n*1.047+a,12,26,23)
                    stroke([(26,23),(u,v),(u+3,v+2)],1)
                star(26,23,7)
            else:
                for j in (-1,0,1):
                    x,y=26+j*13,37-t*4+abs(j)*7
                    if kind=='heal':
                        g.rectangle((x-5,y-1,x+5,y+1),4);g.rectangle((x-1,y-5,x+1,y+5),5)
                    else:stroke([(x-4,y+2),(x,y-4),(x+4,y+2)])
        elif kind in ('bats','fangs','dragon','spirit','ghost'):
            for k in range(3 if kind=='bats' else 1):
                x,y=point(k*2.094+a,14 if kind=='bats' else 0)
                w=7 if kind=='bats' else 20
                for s in [-1,1]:
                    dy=3 if (t+k)%2==0 else -5
                    pts=[(x,y),(x+s*w//2,y-w//2),(x+s*w,y-w//2+dy),(x+s*w*2//3,y+5),(x+s*w//3,y+2),(x,y+7)]
                    g.polygon(pts,1,4)
                    if kind in ('fangs','dragon'):g.polygon([(x+s*5,y+4),(x+s*10,y+4),(x+s*7,y+16)],5)
                g.ellipse((x-3,y-5,x+3,y+3),2,4)
                g.point((x-1,y-1),5);g.point((x+1,y-1),5)
        elif kind in ('rain','icefall','missile','bombs','bolt','storm','beam'):
            cnt={'beam':1,'bolt':1,'storm':3}.get(kind,5)
            for j in range(cnt):
                x=26 if cnt==1 else 8+j*36//(cnt-1)
                y=10+(t*6+j*19)%36
                if kind in ('bolt','storm'):bolt(x,35+(t+j)%4)
                elif kind=='beam':
                    stroke([(26,1),(26,42)],8-t)
                    ring(26,41,rad,5,4);ring(26,39,rad-4,3,5)
                elif kind=='icefall':g.polygon([(x-4,y-12),(x,y-17),(x+4,y-12),(x,y+3)],3,5)
                else:
                    stroke([(x+5,y-17),(x,y)],1)
                    g.polygon([(x-3,y-8),(x+5,y-6),(x-1,y+1)],5)
        elif kind in ('arrow','spear','bullet','pierce','sight','cards'):
            if kind=='sight':
                ring(26,26,23-t*2,23-t*2,4)
                for i in range(4):stroke([point(i*1.571,7),point(i*1.571,20)],1)
            elif kind=='cards':
                for i in range(5):
                    x,y=point(a+i*1.257,rad-3)
                    g.rectangle((x-4,y-6,x+4,y+6),5,1)
                    g.polygon([(x-3,y),(x,y-4),(x+3,y),(x,y+4)],3)
            else:
                for j in range(2 if kind in ('bullet','arrow') else 1):
                    x=14+t*5-j*4;y=20+j*12
                    stroke([(max(0,x-32),y+8),(x,y)])
                    g.polygon([(x-10,y-3),(x+6,y-2),(x-7,y+6)],4,5)
        elif kind in ('bamboo','vines','thorns','roots','rose','crystal','ore'):
            for i in range(5):
                x=8+i*9;y=40-min(32,t*6)+abs(i-2)*4
                if kind in ('crystal','ore','thorns'):
                    g.polygon([(x-5,41),(x+2*i-4,y),(x+5,41)],3,1)
                    g.line((x+2*i-4,y+2,x,40),5,2)
                else:
                    stroke([(x,42),(x-2,28),(x,y)])
                    for v in range(y,35,8):g.polygon([(x,v+3),(x+6,v-4),(x+1,v)],4)
                    if kind=='rose':
                        for j in range(5):
                            u,v=point(a+j*1.256,4,x,y);g.ellipse((u-3,v-3,u+3,v+3),3,4)
                        star(x,y,2)
        elif kind in ('hammer','quake','axe','box'):
            ring(26,38,rad,8,3);ring(26,38,rad-2,6,5)
            y=10+min(t,4)*5
            if kind=='box':
                g.rectangle((12,y-9,40,y+7),2,4);g.line((13,y-2,39,y-2),5,2)
                g.rectangle((24,y-4,28,y+2),4)
            elif kind!='quake':
                stroke([(40,y-26),(22,y+6)])
                g.polygon([(7,y-5),(16,y-13),(33,y+3),(22,y+11)],2,5)
                if kind=='axe':arc(25,y-3,3,14,27)
            for j in [-1,1]:stroke([(26,36),(26+j*7,39),(26+j*11,35),(26+j*19,39)],1)
        else:
            # Lửa, sóng nước, khói độc, vùng hút và quầng phép.
            for j in range(6):
                angle=a+j*1.047
                x,y=point(angle,rad-7)
                if kind in ('venom','plague','smoke','ink'):
                    x=9+j*7;y=37-((t*4+j*7)%23)
                    g.ellipse((x-6,y-6,x+6,y+6),2 if j%2 else 1,3);star(x-2,y-2,2)
                elif kind=='wave':arc(8+7*j,33-j%2*7,-.7+t*.12,11,27)
                else:
                    u,v=point(angle+.26,rad)
                    g.polygon([(26,26),(x-5,y-3),(u,v),(x+5,y+3)],2 if j%2 else 3,4)
            if kind=='void':g.ellipse((17,17,35,35),1,4)
            else:star(26,26,9)
    for k in range(5+(h*7+sk)%6):
        x,y=point(rand.random()*math.tau,rad*rand.uniform(.68,1.15))
        if k%3==0:star(x,y,1+t%3)
        else:g.rectangle((x,y,x+1,y+1),4 if k%2 else 3)
    return frame


if __name__ == '__main__':
    OUT.mkdir(exist_ok=True)
    for h,row in enumerate(PAIRS):
        a,b,rgb=row.split()
        col=tuple(bytes.fromhex(rgb))
        sheet=Image.new("P",(416,104))
        colors=[(0,0,0),(37,17,59),tuple(v//2 for v in col),col,tuple((v+255)//2 for v in col),(255,254,236)]
        for s,kind in enumerate([a,b]):
            for k in range(8):
                sheet.paste(icon(kind,h,s,k,col),(k*52,s*52))
        sheet.putpalette([v for c in colors for v in c])
        sheet.save(OUT/f"s{h}.png",bits=4,transparency=0,optimize=True)

