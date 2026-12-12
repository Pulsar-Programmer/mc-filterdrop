import sys
from PIL import Image
N=16
O=(14,18,32)
HL=(120,190,255); HB=(48,110,220); HD=(26,60,140)
WL=(255,214,120); WB=(232,150,46); WD=(176,96,24)
def pick():
    px={}
    head0=[(1,0),(2,0),(3,0),(4,0),(5,0)]
    head1=[(3,1),(4,1),(5,1),(6,1)]
    headc=[(7,2),(7,3),(7,4),(7,5),(7,6),(6,2),(6,3),(6,4)]
    for p in head0: px[p]=HL
    for p in head1: px[p]=HB
    for p in [(6,2),(6,3),(6,4)]: px[p]=HB
    for p in [(7,2),(7,3),(7,4),(7,5),(7,6)]: px[p]=HD
    px[(6,1)]=HL
    px[(0,1)]=HB
    px[(6,7)]=HD
    for p in [(5,2),(4,3),(3,4),(2,5),(1,6),(0,7)]: px[p]=WB
    for p in [(4,2),(3,3),(2,4),(1,5),(0,6)]: px[p]=WL
    for p in [(5,3),(4,4),(3,5),(2,6),(1,7)]: px[p]=WD
    return px
def stamp(g,ox,oy,dim=1.0):
    px=pick()
    out=set()
    for (x,y) in px:
        for dx,dy in((1,0),(-1,0),(0,1),(0,-1),(1,1),(-1,-1),(1,-1),(-1,1)):
            q=(x+dx,y+dy)
            if q not in px: out.add(q)
    for (x,y) in out: put(g,ox+x,oy+y,O)
    for (x,y),c in px.items(): put(g,ox+x,oy+y,tuple(int(v*dim) for v in c))
def put(g,x,y,c):
    if 0<=x<N and 0<=y<N: g[y][x]=c
g=[[None]*N for _ in range(N)]
stamp(g,1,1,0.62)
stamp(g,6,6)
# motion ticks for the dropping copy
RL=(255,120,110); RB=(214,52,52); RD=(140,28,36)
arrow={(2,9):RL,(2,10):RL,(2,11):RB,(2,12):RB,(2,13):RB,(2,14):RD,
       (0,11):RL,(1,12):RB,(4,11):RD,(3,13):RD,(1,13):RB,(3,12):RD}
for (x,y) in arrow:
    for dx,dy in((1,0),(-1,0),(0,1),(0,-1)):
        if (x+dx,y+dy) not in arrow: put(g,x+dx,y+dy,O)
for p,c in arrow.items(): put(g,*p,c)
img=Image.new("RGBA",(N,N),(0,0,0,0))
for y in range(N):
    for x in range(N):
        if g[y][x]: img.putpixel((x,y),g[y][x]+(255,))
img.save(sys.argv[1] if len(sys.argv) > 1 else "duplicates.png")
