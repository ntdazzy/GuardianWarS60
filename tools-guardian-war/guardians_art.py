"""Bốn trùm sa mạc + Bạch tuộc bóng đêm. Tạo hình gốc cho sáu tư thế 72x72 và huy hiệu 24x24."""
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent / "res"
INK = "#1b122b"
PALETTES = [
    ("#7f472e","#c77a35","#f8be52","#fff1a4","#2d5170","#30ffdc"),
    ("#723524","#d45822","#fd9c29","#ffeab0","#733067","#66ffff"),
    ("#411a36","#942a35","#e54127","#ffad38","#381f51","#ffee74"),
    ("#4e293b","#874336","#cb7840","#ffbf5b","#44405a","#f5f5a3"),
    ("#221238","#4c2578","#8646c4","#d99cff","#1a2748","#4ef7ff"),
]


def pose(who, step):
    s,b,c,d,trim,gem=PALETTES[who]
    im=Image.new('RGBA',(72,72))
    g=ImageDraw.Draw(im)
    y=[0,-2,0,-3,-4,2][step]
    x=[0,0,-1,1,3,-4][step]
    def path(points,col):
        g.polygon([(u+x,v+y) for u,v in points],col,INK)
    def disk(a,h,w,r,col,border=INK):
        g.ellipse((a-w+x,h-r+y,a+w+x,h+r+y),col,border)
    def beam(a,h,t,u,col,width=2):
        g.line((a+x,h+y,t+x,u+y),col,width)
    def jewel(a,h,k):
        path([(a,h-k),(a+k,h),(a,h+k),(a-k,h)],trim)
        disk(a,h,k//2,k//2,gem,gem)
        beam(a,h-1,a+1,h-1,'white',1)
    if who==4:
        # Bạch tuộc bóng đêm (World Boss 2): vòm đầu hư không + 6 xúc tu quật sóng.
        sway = [-3, 0, 3, 1, -5, 5][step]
        raise_t = -7 if step==4 else (4 if step==5 else 0)
        # 6 xúc tu uốn lượn phía dưới & hai bên
        for idx, (bx, tx, ty) in enumerate([
            (18, 5, 56+raise_t), (24, 14, 65), (31, 26, 67),
            (41, 46, 67), (48, 58, 65), (54, 67, 56+raise_t)
        ]):
            midx = (bx + tx)//2 + (sway if idx%2==0 else -sway)
            midy = (44 + ty)//2 - (4 if idx in (0,5) and step>=4 else 0)
            path([(bx-4,40),(bx+4,40),(midx+4,midy),(tx+3,ty),(tx-3,ty+2),(midx-4,midy+2)], b if idx%2==0 else s)
            disk(midx, midy+1, 2, 2, d, INK)
            disk(tx, ty, 3, 2, c, INK)
        # Thân và vòm đầu bạch tuộc
        disk(36, 30, 22, 20, s)
        disk(35, 28, 19, 17, b)
        disk(33, 23, 13, 10, c, c)
        disk(28, 19, 6, 4, d, d)
        # Vương miện gai hư không
        path([(22,13),(27,3),(32,12),(36,2),(40,12),(45,3),(50,13)], trim)
        jewel(36, 13, 5)
        # Mắt phát sáng lục lam + viền tối dữ tợn
        for ex in (27, 43):
            disk(ex, 32, 6, 5, INK)
            disk(ex, 32, 4, 3, gem, gem)
            disk(ex-1, 31, 1, 2, "#ff3b6b", "#ff3b6b")
        # Miệng xoáy hút năng lượng
        disk(35, 42, 7, 4, INK)
        disk(35, 42, 4, 2, "#ff4888", "#ff4888")
        if step>=4:
            for a, b2 in [(9,26),(63,26),(13,44),(59,44)]:
                jewel(a, b2, 4)
            beam(35, 42, 10 if step==5 else 18, 48, gem, 2)
            beam(35, 42, 62 if step==5 else 54, 48, gem, 2)
        return im
    if who==2:
        # Rồng lửa. Cánh đổi độ mở khi chuẩn bị và khi phun lửa.
        v=[11,8,16,6,4,19][step]
        for i in range(2):
            a=49-i*31
            u=69 if not i else 4
            path([(34,46),(a,v+10),(u,v),(u-3+6*i,v+20),(u-6+12*i,43),(a,38),(a,54)],b)
            beam(34,43,a,v+9,c,3);beam(a,v+9,u,v,d,2)
            for h in range(3):beam(a,v+9,u+(2*i-1)*(h*6+2),v+16+h*6,s)
        path([(32,44),(60,50),(65,33),(68,53),(57,61),(29,61)],b)
        disk(35,44,16,18,b)
        for i in range(5):beam(32,33+i*5,40,35+i*5,d,3)
        path([(13,23),(20,12),(22,23),(40,9),(38,25),(43,31),(23,44),(6,39),(8,29)],b)
        path([(16,22),(10,7),(25,22),(30,13),(31,25)],d)
        beam(10,36,25,36,INK,3);beam(10,36,21,36,d,1)
        disk(19,28,4,3,gem);disk(18,28,1,2,INK)
        for a in (22,47):disk(a,60,8,5,c)
        if step==5:
            path([(18,38),(4,27),(9,38),(1,44),(12,45)],d)
        return im
    if who==1:
        for i in range(4):
            w=10+i*4
            a=34+(-1 if i%2 else 1)*(step%3+1)
            disk(a,63-i*5,w,4,s)
            beam(a-w+3,62-i*5,a+w-3,62-i*5,c,2)
        for i in range(8):
            a=8+i*8
            disk(a,51+(step+i)%4*4,2+(i%2),2,d,s)
    else:
        for a in (24,46):
            k=4 if (a==24 and step==2 or a==46 and step==3) else 0
            disk(a,56-k,8,10,trim)
            disk(a-3,63-k,10,4,b)
            beam(a-11,61-k,a+3,61-k,d,2)
    # Giáp vàng, vai nổi, mảng sáng theo hướng trái.
    path([(13,31),(31,21),(60,30),(49,56),(20,56)],s)
    path([(17,30),(48,28),(50,48),(23,51)],b)
    for i in range(4):
        path([(19,30+5*i),(49,30+5*i),(43,34+5*i),(32,37+5*i)],c if i%2==0 else trim)
    jewel(32,40,6)
    for a in (12,57):
        side=-1 if a==12 else 1
        dy=-9 if step==4 else 5 if step==5 else 0
        disk(a,35+dy,10,10,trim)
        disk(a-1,34+dy,8,8,b)
        beam(a-6,31+dy,a+3,28+dy,d,3)
        disk(a,48+dy,10,9 if who==3 else 7,s)
        disk(a-2,46+dy,8,6,c)
        for i in range(3):beam(a-5+i*4,48+dy,a-5+i*4,51+dy,s,2)
        if who==3:
            path([(a-6,36+dy),(a,16+dy),(a+6,33+dy)],c)
            jewel(a,45+dy,4)
    if who==0:
        path([(12,14),(31,3),(53,14),(51,25),(58,39),(43,34),(31,29),(19,36),(9,37),(14,22)],c)
        for i in range(4):
            beam(14,14+i*5,24,12+i*5,trim,3)
            beam(40,12+i*5,51,14+i*5,trim,3)
        beam(9,11,9,61,INK,5);beam(9,11,9,61,c,2);jewel(9,13,6)
    elif who==1:
        disk(32,18,20,13,c)
        for i in range(3):beam(17,11+4*i,47,15+4*i,b)
        path([(12,13),(8,3),(26,12),(38,11),(54,5),(50,20)],d)
    else:
        path([(15,25),(18,9),(31,6),(46,10),(51,31),(39,37),(20,34)],b)
        beam(21,12,35,10,d,2)
    disk(31,23,13,11,trim)
    beam(19,19,43,19,INK,4)
    for a in (24,36):
        beam(a-3,22,a+2,23,gem,3)
        beam(a-3,21,a+1,22,'white',1)
    for i in range(3):beam(25,28+3*i,36,28+3*i,c if i%2 else b,2)
    jewel(31,13,6)
    if step>=4:
        for a in (5,18,51,64):beam(a,20,a+2,14,gem,2)
    return im


if __name__ == '__main__':
    icons=Image.new('RGBA',(120,24))
    for n in range(5):
        sheet=Image.new('RGBA',(432,72))
        for f in range(6):
            frame=pose(n,f)
            sheet.paste(frame,(f*72,0))
            if not f:icons.paste(frame.resize((24,24),Image.Resampling.NEAREST),(n*24,0))
        sheet.quantize(32).save(OUT/'b'/f'{16+n}.png',optimize=True)
    icons.quantize(64).save(OUT/'land'/'desert.png',optimize=True)

