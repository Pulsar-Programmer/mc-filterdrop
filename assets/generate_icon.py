import sys
from PIL import Image
N=32
g=[[None]*N for _ in range(N)]
def put(x,y,c):
    if 0<=x<N and 0<=y<N: g[y][x]=c
# --- background tile: stepped rounded corners, vertical gradient
top=(46,58,89); bot=(22,27,46)
cut={0:3,1:2,2:1}  # corner cut by row
for y in range(N):
    t=y/(N-1); c=tuple(round(top[i]+(bot[i]-top[i])*t) for i in range(3))
    k=cut.get(y, cut.get(N-1-y,0))
    for x in range(k,N-k): put(x,y,c)
# border
border=(12,15,28)
for y in range(N):
    k=cut.get(y, cut.get(N-1-y,0))
    row=[x for x in range(N) if g[y][x]]
    for x in row:
        edge=any(not(0<=x+dx<N and 0<=y+dy<N) or g[y+dy][x+dx] is None for dx,dy in((1,0),(-1,0),(0,1),(0,-1)))
        if edge: put(x,y,border)
# top inner highlight
for x in range(4,28): put(x,1,(70,86,128))
# glow behind funnel
import math
for y in range(N):
    for x in range(N):
        c=g[y][x]
        if c and c!=border:
            d=math.hypot(x-15.5,y-13)/14
            a=max(0,1-d)**1.5*0.55
            g[y][x]=tuple(round(c[i]+(110-c[i])*a*(0.6 if i==0 else 0.9 if i==1 else 1.2)) for i in range(3))

# --- items sitting in the bowl (peeking above rim)
def item(x0,y0,base,hi,dk,out):
    # 4x4 gem with outline
    for y in range(4):
        for x in range(4): put(x0+x,y0+y,base)
    put(x0,y0,hi);put(x0+1,y0,hi);put(x0,y0+1,hi)
    put(x0+3,y0+3,dk);put(x0+2,y0+3,dk);put(x0+3,y0+2,dk)
    for x in range(-1,5): put(x0+x,y0-1,out); put(x0+x,y0+4,out)
    for y in range(4): put(x0-1,y0+y,out); put(x0+4,y0+y,out)
    put(x0-1,y0-1,None) if False else None
item(7,5,(64,201,110),(160,250,180),(30,130,70),(14,40,28))      # emerald-ish
item(21,5,(90,160,240),(180,220,255),(45,95,180),(16,30,60))     # diamond-ish
item(14,3,(240,190,60),(255,240,150),(190,120,20),(60,40,10))    # gold

# --- funnel
rimL,rimR=4,27
O=(40,22,10)        # outline
R1=(255,214,120); R2=(232,168,62); R3=(170,100,30)
F1=(244,180,80); F2=(214,138,48); F3=(160,88,28); F4=(112,58,18)
# rim rows y=9,10
for x in range(rimL,rimR+1):
    put(x,8,O); put(x,11,O)
    put(x,9,R1 if x<rimR-2 else R2)
    put(x,10,R2 if x<rimR-1 else R3)
put(rimL,9,O);put(rimL,10,O);put(rimR,9,O);put(rimR,10,O)
put(rimL+1,9,R2)
# cone rows y=12..17
for i,y in enumerate(range(12,18)):
    l=6+i*1+ (i//2); r=25-i*1-(i//2)
    l=6+round(i*1.4); r=25-round(i*1.4)
    for x in range(l,r+1):
        f=(x-l)/max(1,r-l)
        c=F1 if f<0.25 else F2 if f<0.6 else F3 if f<0.85 else F4
        put(x,y,c)
    put(l-1,y,O); put(r+1,y,O)
# spout y=18..21
for y in range(18,22):
    put(13,y,O); put(18,y,O)
    put(14,y,F1); put(15,y,F2); put(16,y,F3); put(17,y,F4)
for x in range(13,19): put(x,22,O)
put(14,21,F2);put(15,21,F3);put(16,21,F4);put(17,21,F4)
# shine streak on cone
put(8,12,(255,236,170)); put(9,13,(255,236,170)); put(10,14,(255,236,170))

# --- dropped item falling out, tilted, with motion trail
red=(232,70,70); rh=(255,150,140); rd=(160,30,40); ro=(60,10,16)
cx,cy=15,27
pts={(0,-2),(-1,-1),(0,-1),(1,-1),(-2,0),(-1,0),(0,0),(1,0),(2,0),(-1,1),(0,1),(1,1),(0,2)}
for (dx,dy) in pts:
    put(cx+dx,cy+dy, rh if dx+dy<=-1 else rd if dx+dy>=2 else red)
for (dx,dy) in list(pts):
    for ox,oy in((1,0),(-1,0),(0,1),(0,-1)):
        p=(dx+ox,dy+oy)
        if p not in pts: put(cx+p[0],cy+p[1],ro)
put(cx-1,cy-1,(255,210,200))
# trail
tr=(120,140,190)
for y in (24,25,26): put(11,y,tr); put(20,y,tr)
put(11,27,(80,95,140)); put(20,27,(80,95,140))
put(15,23,(255,150,140))

S=int(sys.argv[1]) if len(sys.argv)>1 else 4
img=Image.new("RGBA",(N,N),(0,0,0,0))
for y in range(N):
    for x in range(N):
        if g[y][x]: img.putpixel((x,y),g[y][x]+(255,))
img.resize((N*S,N*S),Image.NEAREST).save("icon.png")
img.resize((512,512),Image.NEAREST).save("preview.png")
# svg
rects=[]
for y in range(N):
    for x in range(N):
        c=g[y][x]
        if c: rects.append(f'<rect x="{x}" y="{y}" width="1.02" height="1.02" fill="#{c[0]:02x}{c[1]:02x}{c[2]:02x}"/>')
open("icon.svg","w").write('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32" shape-rendering="crispEdges">\n'+"\n".join(rects)+"\n</svg>\n")
