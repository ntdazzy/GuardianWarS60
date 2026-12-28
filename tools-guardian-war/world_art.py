"""Bản đồ điểm ảnh E72. Dựng sẵn nền, chỉ nạp một cảnh khi chơi.
Chạy python -B world_art.py để tạo lại các tệp trong res/land.
"""
import math
import random
import struct
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent / "res" / "land"
# Màu bóng, nền, cỏ, đỉnh cỏ, đường, đá lát, nước, sóng, lá, hoa, mái.
PALETTES = [
    "1d3040 45713b 6a9944 adc652 a47c57 e2bf84 227592 68d9d1 236445 ffc26e 9c3932",
    "182e35 395f38 608f44 a3c84c 97733e e6c16c 146183 4fd2c0 265936 f2ec92 43768a",
    "20273a 4f4a38 807348 b6a75b 8c553f d59356 324667 7498be 364a31 e99147 804033",
    "432638 a96745 d79757 f5ce75 b4754a ffda8a 157383 4ad1c1 737736 fdf0ac 933439",
    "142635 25444a 396457 77944b 64524b a89063 19404c 4eb597 164951 eee954 5b4781",
    "211c30 3c363c 5b5247 9e7d55 604643 ae7953 38233f 815d99 442c43 eb743d 6a3646",
    "273657 6c91af b3d2dc eef6e1 6c8596 d1dadd 285987 69cadd 265270 dcfbff 43658c",
    "24355a 4d6993 829ec0 bbd7f1 65749c bbc5e0 244773 589abd 234767 8df6fe 334171",
    "241a2e 4b3036 714038 ad6844 58363b a8674b 981f25 ff932d 502534 ffb33b 773040",
    "230f27 432238 623047 904943 563344 c66443 b52331 ffc131 331c35 ffa532 a8382f",
    "17192f 293354 43517c 757fa1 574868 987895 2c235d 894bc7 233959 e687ff 553871",
    "181a31 343953 505a72 83879a 625570 b0a1a2 202749 586c9a 28324c 70dfed 434974",
    "201b36 423754 695470 927292 674862 ba8588 371d4e 9b4cac 2b294f f592c3 862e55",
    "151c35 253754 3f536f 687fa1 424866 8b88af 162a53 3894c8 16324b 6efbff 286378",
    "230f2a 50213d 772b4d ac4c63 5b3449 b56170 570e3b f03b70 341a3e ffd09b 9a2940",
    "302038 6e4738 997243 dcb250 835244 eeb769 275e73 66c9bb 5f6133 ffeb90 7f342b",
    "190f23 372137 553149 8a4860 50384d a47068 80232b f26324 3f2033 f8c046 753543",
    "482636 b55e39 dd8048 f2b961 a46240 fcc778 693739 e78941 73663a f7dc76 a33824",
    "39283a 88553e b98154 deb270 90644c e8b975 70413d d7a65a 565137 f8d586 76402a",
    "261739 50334b 754764 b47370 86535c e8ac6a 41194d c1516b 392044 ffd065 912841",
]
# Cầu, lối ra, trùm, nơi cứu tướng, rương, kiểu công trình.
PLAN = [
    (0,44,0,0,0,0,0,0,0),
    (270,270,825,270,365,395,775,425,0),
    (172,328,774,176,674,342,892,423,1),
    (360,175,820,304,704,142,657,433,2),
    (222,405,793,338,872,143,416,412,3),
    (392,235,754,218,333,140,852,430,4),
    (150,325,814,278,687,415,871,147,5),
    (312,155,769,176,680,332,842,419,6),
    (408,307,805,378,854,150,356,113,7),
    (260,375,836,224,676,428,691,125,8),
    (190,290,737,286,871,415,867,110,9),
    (350,400,779,189,310,404,700,421,10),
    (243,156,819,338,698,122,890,435,11),
    (398,212,732,277,834,422,867,116,12),
    (154,399,806,300,679,400,903,182,13),
    (335,208,813,158,698,278,825,430,14),
    (204,343,808,349,682,426,846,132,15),
    (390,183,785,226,862,418,327,388,16),
    (170,338,783,175,390,408,821,428,17),
    (282,270,790,267,679,415,873,121,18),
]


def tint(c, v):
    return tuple(max(0, min(255, x+v)) for x in c)


def scene(zone, arena=False):
    z = [0,1,4,3,6,8,10,14,11,17][zone] if arena else zone
    w,h = ((720,360) if zone==7 else (540,380)) if arena and zone>=7 else ((720,520) if z==0 else (980,540))
    r = random.Random(8019 + z + 100*arena)
    one,ri = r.choice,r.randint
    dark,shade,grass,light,dirt,pave,water,foam,leaf,bloom,roof = [tuple(bytes.fromhex(v)) for v in PALETTES[z].split()]
    img = Image.new("RGB",(w,h),grass)
    d = ImageDraw.Draw(img)
    rect,poly,line,oval = d.rectangle,d.polygon,d.line,d.ellipse
    def disk(x,y,a,b,c):
        oval((x-a,y-b,x+a,y+b),c)
    def rock(x,y,s):
        c=one([shade,dirt,dark])
        disk(x+2,y+1,s+3,s//2+1,shade)
        poly([(x-s,y-3),(x-s//2,y-s),(x+s//3,y-s-2),(x+s,y-4),(x+s-2,y),(x-3,y+2)],dark)
        poly([(x-s+1,y-4),(x-s//2,y-s+1),(x+s//3,y-s-1),(x+s-2,y-4),(x+2,y)],tint(c,23))
        poly([(x-s+1,y-4),(x-s//2,y-s+1),(x+s//3,y-s-1),(x+1,y-5)],tint(pave,-12))
    def bush(x,y,s,c):
        disk(x+2,y,s+2,s//2,shade)
        for dx,dy,ex in [(-s//2,0,0),(s//2,-1,-11),(0,-s//2,16)]:
            a=x+dx;b=y-s//2+dy
            disk(a,b,s*2//3,s//2,dark)
            disk(a,b-2,s*2//3-1,s//2-1,tint(c,ex))
            for k in range(9):
                u=a+ri(-s//2,s//3);v=b-ri(2,s//2)
                rect((u,v,u+ri(1,3),v+1),tint(c,ex+one([28,45,60])))
    def pine(x,y,s):
        disk(x+4,y,s,s//3,shade)
        rect((x-3,y-18,x+3,y),dark)
        for k in range(3):
            u=s-k*3;v=y-6-k*(s//2)
            for dy,c in [(1,dark),(-2,leaf),(-6,tint(leaf,26)),(-10,light)]:
                if dy==-10 and z not in (6,7):continue
                poly([(x-u,v+dy),(x,v-u-6+dy),(x+u,v+dy),(x+u//3,v-1+dy),(x,v+3+dy)],c)
    def torch(x,y):
        disk(x,y,7,3,dark)
        rect((x-2,y-22,x+2,y),dark)
        for k in (4,15,19):rect((x-3,y-k,x+3,y-k+1),pave)
        for a,b,c in [(6,10,roof),(4,8,bloom),(2,5,(255,251,164))]:
            poly([(x-a,y-23),(x+2,y-22-b*2),(x+a,y-24),(x,y-19)],c)
    def house(x,y,s,kind):
        # Khối tường có chiều sâu, gờ mái, ngói, cửa sổ sáng và bậc thềm.
        top=y-s-6
        disk(x+4,y-1,s+10,s//3,shade)
        rect((x-s,top+2,x+s,y),dark)
        rect((x-s+3,top+6,x+s-4,y-4),tint(pave,-22))
        for k in range(0,s-4,6):
            for a in range(x-s+5+(k%12),x+s-11,16):
                line((a,y-6-k,a+ri(4,10),y-6-k),tint(pave,-39),1)
        for dx in [-s+3,-10,10,s-4]:
            rect((x+dx-2,top,x+dx+2,y),dark)
            line((x+dx-1,top,x+dx-1,y-3),dirt,2)
        for a in (x-s//2-4,x+s//2+4):
            rect((a-6,y-24,a+6,y-12),dark)
            for dx in [-4,1]:
                rect((a+dx,y-22,a+dx+3,y-14),bloom)
            line((a-6,y-17,a+6,y-17),dark)
        rect((x-9,y-25,x+9,y-1),dark)
        for dx in (-7,1):
            rect((x+dx,y-22,x+dx+6,y-2),roof)
        for k in range(3):
            rect((x-11-2*k,y-2+k*3,x+11+2*k,y+k*3),tint(dirt,18-9*k))
        for tier in range(1+(kind%3==1)):
            span=s+9-tier*10
            b=top+8-tier*21
            for k in range(0,25,4):
                edge=span-k
                rect((x-edge,b-k-4,x+edge,b-k+2),dark)
                rect((x-edge+1,b-k-4,x+edge-1,b-k-1),tint(roof,k+3))
                for a in range(x-edge+3,x+edge-2,6):
                    line((a,b-k-4,a-1,b-k-2),tint(roof,42))
            rect((x-span+21,b-29,x+span-21,b-25),dark)
            line((x-span+21,b-29,x+span-21,b-29),bloom,2)
        for a in [x-s,x+s]:
            line((a,top+8,a,top+15),dark);disk(a,top+16,3,4,bloom)
    def pillar(x,y,s):
        disk(x+3,y,s+4,5,shade)
        for dy,dx,hh in [(0,s+3,6),(-6,s,25+s),(-26-s,s+3,6),(-32-s,s,4)]:
            rect((x-dx,y+dy-hh,x+dx,y+dy),dark)
            rect((x-dx+2,y+dy-hh+1,x+dx-3,y+dy-2),tint(dirt,10))
            rect((x-dx+2,y+dy-hh+1,x-dx+4,y+dy-2),pave)
        poly([(x-3,y-22),(x,y-28),(x+3,y-22),(x,y-16)],bloom)
    # Mảng địa hình và các vệt cỏ nhỏ có bóng, cố định theo từng vùng.
    for _ in range(w*h//390):
        x,y=ri(0,w),ri(0,h)
        c=tint(grass,one([-9,-6,-4,5,7,9]))
        for a in range(3):
            disk(x+ri(-15,15),y+ri(-7,7),ri(7,29),ri(3,13),c)
    for _ in range(w*h//80):
        x,y=ri(0,w),ri(0,h)
        c=one([shade,tint(grass,16),tint(grass,-16)])
        line((x,y,x+ri(1,5),y),c)
        if ri(0,5)==0:
            line((x,y,x-1,y-3),c);line((x+1,y,x+3,y-3),light)
            if ri(0,4)==0:rect((x,y-4,x+1,y-3),bloom)
    def road(points,width):
        for extra,c in [(8,shade),(5,dirt),(0,tint(dirt,16))]:
            line(points,c,width+extra,joint="curve")
            for x,y in points:disk(x,y,(width+extra)//2,(width+extra)//2,c)
        for (x,y),(tx,ty) in zip(points,points[1:]):
            steps=max(abs(tx-x),abs(ty-y))//3+1
            for k in range(steps):
                a=x+(tx-x)*k//steps+ri(-width//2,width//2)
                b=y+(ty-y)*k//steps+ri(-width//2,width//2)
                c=one([dirt,pave,tint(dirt,26)])
                disk(a,b,ri(1,5),ri(1,2),c)
    def plaza(x,y,rad):
        for a,c in [(rad+3,shade),(rad,dark),(rad-2,pave),(rad-4,dirt),(rad-8,pave),(rad-10,tint(dirt,6)),(rad//2,pave),(rad//2-2,dirt)]:
            disk(x,y,a,a*2//3,c)
        for i in range(16):
            u=math.pi*i/8
            a=x+int((rad-6)*math.cos(u));b=y+int((rad-6)*math.sin(u)*.66)
            disk(a,b,3,2,bloom if i%4==0 else dark)
        poly([(x-14,y),(x,y-13),(x+14,y),(x,y+13)],pave)
        poly([(x-9,y),(x,y-8),(x+9,y),(x,y+8)],roof)
    def river(x,by):
        for y in range(h):
            wiggle=int(3*math.sin(y*.047)+2*math.cos(y*.09))
            for k,c in [(40,shade),(36,dirt),(33,pave),(31,dark),(28,water),(20,tint(water,9))]:
                line((x-k+wiggle,y,x+k+wiggle,y),c)
            if ri(0,2)==0:
                a=x+ri(-26,17);line((a,y,a+ri(2,10),y),one([foam,tint(water,29)]))
        rect((x-44,by-40,x+44,by+40),dark)
        for a in range(x-42,x+43,7):
            c=tint(dirt,ri(8,35));rect((a,by-37,a+5,by+37),c)
            line((a,by-37,a,by+37),pave)
            for b in [by-31,by+31]:disk(a+3,b,1,1,dark)
        for b in [by-37,by+37]:
            rect((x-47,b-3,x+47,b+2),dark)
            line((x-47,b-3,x+47,b-3),pave,2)
            for a in [x-43,x+43]:torch(a,b)
    if arena:
        x,y=w//2,h//2
        road([(22,y),(x,y),(w-30,y)],54)
        plaza(x,y,min(156,h//2-20))
        for a in range(62,w,112):
            pillar(a,65,9);torch(a,h-22)
    elif z==0:
        for ys in [177,272,386]:road([(135,ys),(360,ys-4),(584,ys)],28)
        for xs in [220,360,504]:road([(xs,48 if xs==360 else 152),(xs,420)],31)
        plaza(360,272,87)
        for a in [68,167,265,455,552,652]:
            house(a,95,35,(a//7)%3)
            torch(a+40,108)
        for a in (70,648):
            for b in (214,358):house(a,b,33,b//3)
        for a in range(155,588,116):house(a,519,36,1)
        for a in [286,436]:
            for b in (229,348):bush(a,b,14,leaf);torch(a+16,b+6)
        for a in (287,433):pillar(a,155,11)
        for a in (316,406):torch(a,319)
    else:
        by,ey,bx,sy,rx,ry,cx,cy,style=PLAN[z]
        turn=ri(180,372)
        road([(33,270),(154,270),(242,turn),(350,turn+ri(-62,62)),(465,by),(636,by),(bx,sy),(926,ey)],34)
        road([(228,turn),(rx,ry)] if rx<530 else [(646,by),(rx,ry),(bx,sy)],18)
        road([(254,turn),(cx,cy)] if cx<530 else [(bx,sy),(cx,cy)],16)
        road([(132,203),(166,270),(132,342)],18)
        plaza(bx,sy,68+style%3*6)
        for a in [bx-55,bx+55]:torch(a,sy-36)
        river(558,by)
        for a,b in [(170,88),(340,86),(721,90),(886,92),(180,489),(407,504),(722,501),(900,502)]:
            if min(abs(a-x)+abs(b-y) for x,y in [(cx,cy),(rx,ry),(bx,sy)])<108:continue
            if (a+style)%4==0:house(a,b,31,style)
            elif style%3!=0:pillar(a,b,9);pillar(a+24,b-7,7)
            else:pine(a,b,23)
        for a,b in [(187,244),(189,317),(310,turn-44),(465,by-37),(704,by+61)]:
            if z in (3,8,9,11,12,14,16,17,18,19):pillar(a,b,7)
            else:bush(a,b,11,leaf)
    for x in range(0,w,12):
        if (not arena and z and abs(x-558)<42) or (not z and abs(x-360)<48):continue
        for y in (ri(14,45),ri(h-4,h+13)):
            if z in (3,8,9,11,16,17,18,19):rock(x,y,ri(10,21))
            elif z in (6,7) or ri(0,4)==0:pine(x,y,ri(12,25))
            else:bush(x,y,ri(13,28),leaf)
    for x in [6,w-4]:
        for y in range(30,h,17):
            if x==6 and 209<y<313:continue
            if z in (3,8,9,17,18):rock(x,y,ri(10,22))
            else:bush(x,y,ri(12,22),leaf)
    # Không dùng bộ lọc làm mờ. Giữ biên cứng của các mảng màu khi giảm bảng màu.
    return img.quantize(192,dither=Image.Dither.NONE)


def canopy_sheet():
    """5 khối tiền cảnh Y-sort 76x52 (cổng làng, mái nhà, tán cây, cổng W2, cổng W3)."""
    sheet = Image.new("RGBA", (380, 52), (0, 0, 0, 0))
    ink = (27, 18, 43, 255)

    def draw_arch(ox, roof_dark, roof_mid, roof_hi, beam_col, gem_col, lantern_col, crest=True):
        im = Image.new("RGBA", (76, 52), (0, 0, 0, 0))
        g = ImageDraw.Draw(im)
        # Hai cột trụ bên hông (để hở lối đi chính giữa 18..57 để nhân vật chui qua dưới vòm!)
        for px in (4, 62):
            g.rectangle((px, 24, px+10, 51), fill=ink)
            g.rectangle((px+2, 25, px+8, 50), fill=beam_col)
            g.rectangle((px+2, 25, px+4, 50), fill=roof_hi)
            g.rectangle((px-1, 46, px+11, 51), fill=ink)
            g.rectangle((px, 47, px+10, 50), fill=roof_mid)
        # Xà ngang trên đỉnh cổng
        g.rectangle((2, 18, 73, 28), fill=ink)
        g.rectangle((4, 20, 71, 26), fill=beam_col)
        g.line((4, 20, 71, 20), fill=roof_hi, width=1)
        # Mái ngói cong 2 tầng
        g.polygon([(0, 21), (8, 8), (68, 8), (75, 21)], fill=roof_dark, outline=ink)
        g.polygon([(4, 19), (11, 10), (65, 10), (71, 19)], fill=roof_mid)
        for tx in range(10, 66, 6):
            g.line((tx, 10, tx-2, 19), fill=roof_hi, width=1)
        # Nóc mái
        g.rectangle((14, 4, 61, 10), fill=ink)
        g.rectangle((16, 5, 59, 8), fill=roof_hi)
        if crest:
            g.polygon([(38, 1), (44, 8), (38, 15), (32, 8)], fill=gem_col, outline=ink)
            g.rectangle((37, 6, 39, 9), fill=(255, 255, 230, 255))
        # Đèn lồng treo hai bên xà (vẫn để trống phần giữa!)
        for lx in (15, 60):
            g.line((lx, 27, lx, 31), fill=ink, width=1)
            g.ellipse((lx-3, 30, lx+3, 37), fill=lantern_col, outline=ink)
            g.rectangle((lx-1, 32, lx+1, 34), fill=(255, 255, 220, 255))
        sheet.paste(im, (ox, 0))

    # 0: Cổng Làng Caerleon (gỗ nâu + mái ngói đỏ vàng)
    draw_arch(0, (124, 38, 32, 255), (176, 64, 44, 255), (235, 128, 72, 255),
              (132, 86, 50, 255), (255, 216, 86, 255), (255, 196, 84, 255), True)

    # 1: Mái nhà ngói dốc tiền cảnh (để che phần đầu nhân vật đi phía sau mái hiên)
    im1 = Image.new("RGBA", (76, 52), (0, 0, 0, 0))
    g1 = ImageDraw.Draw(im1)
    g1.polygon([(2, 34), (14, 8), (62, 8), (73, 34)], fill=(122, 42, 36, 255), outline=ink)
    g1.polygon([(6, 31), (16, 11), (60, 11), (69, 31)], fill=(172, 66, 48, 255))
    for y0 in (15, 21, 27):
        g1.line((12 - (y0-15)//3, y0, 64 + (y0-15)//3, y0), fill=(110, 34, 28, 255), width=1)
    for tx in range(14, 63, 7):
        g1.line((tx, 11, tx-3, 31), fill=(224, 116, 74, 255), width=1)
    g1.rectangle((14, 5, 61, 10), fill=ink)
    g1.rectangle((16, 6, 59, 9), fill=(244, 198, 112, 255))
    g1.rectangle((2, 32, 73, 37), fill=ink)
    g1.rectangle((4, 33, 71, 35), fill=(160, 112, 68, 255))
    sheet.paste(im1, (76, 0))

    # 2: Tán cây cổ thụ nhiều tầng (che nhân vật đi dưới bóng râm)
    im2 = Image.new("RGBA", (76, 52), (0, 0, 0, 0))
    g2 = ImageDraw.Draw(im2)
    blobs = [(22, 28, 17, 13), (54, 28, 17, 13), (38, 20, 22, 16), (38, 31, 20, 12)]
    for cx, cy, rx, ry in blobs:
        g2.ellipse((cx-rx-1, cy-ry-1, cx+rx+1, cy+ry+1), fill=ink)
    for cx, cy, rx, ry in blobs:
        g2.ellipse((cx-rx, cy-ry, cx+rx, cy+ry), fill=(35, 100, 69, 255))
    for cx, cy, rx, ry in [(24, 25, 13, 9), (52, 25, 13, 9), (38, 18, 17, 12)]:
        g2.ellipse((cx-rx, cy-ry, cx+rx, cy+ry), fill=(72, 148, 78, 255))
    for cx, cy, rx, ry in [(28, 18, 9, 5), (45, 16, 10, 5), (36, 12, 10, 5)]:
        g2.ellipse((cx-rx, cy-ry, cx+rx, cy+ry), fill=(142, 202, 86, 255))
    for fx, fy in [(20, 24), (48, 21), (34, 14), (56, 29), (29, 29)]:
        g2.rectangle((fx, fy, fx+2, fy+2), fill=(255, 224, 120, 255))
    sheet.paste(im2, (152, 0))

    # 3: Cổng vòm Mây Tối W2 (đá xám tím + tinh thể ma thuật)
    draw_arch(228, (54, 42, 84, 255), (86, 68, 124, 255), (144, 120, 188, 255),
              (74, 64, 98, 255), (218, 124, 255, 255), (120, 232, 255, 255), True)

    # 4: Cổng vòm Sa Mạc W3 (đá cát vàng + ngọc lam)
    draw_arch(304, (132, 74, 42, 255), (192, 122, 62, 255), (246, 198, 114, 255),
              (162, 102, 54, 255), (66, 238, 220, 255), (255, 232, 126, 255), True)

    return sheet.quantize(64)


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    for i, plan in enumerate(PLAN):
        scene(i).save(OUT/f"z{i}.png", optimize=True)
    for i in range(1,10):
        scene(i,True).save(OUT/f"a{i}.png", optimize=True)
    canopy_sheet().save(OUT/"canopy.png", optimize=True)
    (OUT/"routes.bin").write_bytes(b"".join(struct.pack(">8H", *p[:8]) for p in PLAN))

