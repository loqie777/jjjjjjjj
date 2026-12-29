import os, random, math
from PIL import Image, ImageDraw
random.seed(7)
J='src/client/java/dev/krampus/client'; T='src/main/resources/assets/krampus/textures/entity'
os.makedirs(J,exist_ok=True); os.makedirs(T,exist_ok=True)
C=dict(fur=(52,40,46),frost=(205,232,245),skin=(112,142,170),dark=(38,34,44),horn=(196,184,160),hoof=(30,26,28),
 coat=(128,22,38),sack=(120,92,60),chain=(132,138,148),eye=(130,240,255),tongue=(196,40,70),green=(46,128,64),
 red=(188,34,40),blue=(50,110,200),gold=(240,198,70),snow=(236,246,252),ice=(150,212,245),elf=(120,170,110))
def P(name,pivot,boxes,rot=(0,0,0),kids=()): return dict(n=name,p=pivot,b=boxes,r=rot,k=list(kids))
def B(x,y,z,w,h,d,m): return (x,y,z,w,h,d,m)
def mirror(f): return [f('right',-1),f('left',1)]
def arm(side,s): return P(side+'_arm',(s*10,-13,0),[B(-3,-2,-3,6,11,6,'coat'),B(-3,9,-3,6,2,6,'frost')],(0,0,-s*8),
   [P(side+'_forearm',(0,11,0),[B(-2.5,0,-2.5,5,10,5,'fur'),B(-3,7,-3,6,2,6,'chain'),B(-3,10,-3,6,5,6,'skin'),
     B(-2,15,-3,1,3,1,'hoof'),B(0,15,-3,1,3,1,'hoof'),B(2,15,-3,1,3,1,'hoof')],(-15,0,0))])
def leg(side,s): return P(side+'_leg',(s*4,5,0),[B(-3,-1,-3,6,10,6,'fur')],(-18,0,0),
   [P(side+'_shin',(0,8,0),[B(-2,0,-2,4,9,4,'fur')],(35,0,0),[P(side+'_hoof',(0,8,0),[B(-3,0,-4,6,4,6,'hoof')],(-17,0,0))])])
def horn(side,s): return P(side+'_horn',(s*4,-8,0),[B(-2,-5,-2,4,6,4,'horn')],(-10,0,s*30),
   [P(side+'_horn_mid',(0,-5,0),[B(-1.5,-6,-1.5,3,7,3,'horn')],(-35,0,s*12),
     [P(side+'_horn_tip',(0,-6,0),[B(-1,-5,-1,2,6,2,'ice')],(-45,0,0))])])
head=P('head',(0,-16,-3),[B(-5,-9,-6,10,10,9,'skin'),B(-3,-3,-9,6,4,3,'skin'),B(-4,-6,-6.5,3,1,1,'eye'),B(1,-6,-6.5,3,1,1,'eye'),
   B(-5,-8,-7,10,2,1,'dark'),B(-4,1,-7,8,6,3,'frost'),B(-2,7,-7,4,3,2,'frost'),B(-5,-10,-5,10,1,8,'fur'),
   B(-8,-6,-2,3,2,1,'skin'),B(5,-6,-2,3,2,1,'skin')],
   kids=[P('tongue',(0,0,-9),[B(-1,0,-1,2,7,1,'tongue')],(-20,0,0))]+mirror(horn))
torso=P('torso',(0,5,0),[B(-7,-9,-4,14,10,9,'fur'),B(-9,-18,-6,18,10,12,'coat'),B(-9.5,-9,-6.5,19,2,13,'frost'),
   B(-10,-20,-5,20,3,11,'frost'),B(-2,-7,-4.5,4,4,1,'gold')],(10,0,0),
   [head]+mirror(arm)+[P('sack',(0,-13,6),[B(-7,-4,0,14,14,9,'sack'),B(-4,-7,2,8,3,5,'sack'),B(-5,-9,3,4,4,3,'red'),B(1,-8,3,4,3,3,'green')],(-8,0,0)),
    P('chain',(-9,-16,-7),[B(i*2,i*1.6,0,2,2,1,'chain') for i in range(9)]),
    P('tail',(0,0,5),[B(-1,0,0,2,12,2,'fur'),B(-2,11,-1,4,4,4,'frost')],(55,0,0))])
krampus=[P('all',(0,0,0),[],kids=[torso]+mirror(leg))]
def elimb(n,x,y,m): return P(n,(x,y,0),[B(-1.5,0,-1.5,3,7,3,m)])
elf=[P('head',(0,10,0),[B(-4,-8,-4,8,8,8,'elf'),B(-3,-5,-4.5,2,2,1,'eye'),B(1,-5,-4.5,2,2,1,'eye'),B(-8,-6,-1,4,2,1,'elf'),B(4,-6,-1,4,2,1,'elf'),
   B(-4.5,-9,-4.5,9,2,9,'frost'),B(-3,-12,-3,6,3,6,'red'),B(-2,-15,-1,4,3,4,'red'),B(-1,-16,2,2,2,2,'snow')]),
   P('body',(0,10,0),[B(-4,0,-2,8,7,4,'green'),B(-4.5,5,-2.5,9,1,5,'gold')]),
   elimb('right_arm',-5.5,10,'green'),elimb('left_arm',5.5,10,'green'),elimb('right_leg',-2,17,'red'),elimb('left_leg',2,17,'red')]
gift=[P('main',(0,24,0),[B(-6,-10,-6,12,10,12,'WRAP'),B(-6.5,-12,-6.5,13,3,13,'WRAP'),B(-1.5,-12.5,-7,3,13,14,'gold'),
   B(-7,-12.4,-1.5,14,3,3,'gold'),B(-5,-16,-1,4,4,2,'gold'),B(1,-16,-1,4,4,2,'gold')])]
ball=[P('main',(0,16,0),[B(-8,-6,-6,16,12,12,'snow'),B(-6,-8,-6,12,16,12,'snow'),B(-6,-6,-8,12,12,16,'snow')])]
icicle=[P('main',(0,24,0),[B(-4,-32,-4,8,8,8,'ice'),B(-3,-24,-3,6,9,6,'ice'),B(-2,-15,-2,4,8,4,'ice'),B(-1,-7,-1,2,7,2,'snow')])]

def walk(parts):
    for p in parts:
        yield p; yield from walk(p['k'])
def layout(parts,W):
    boxes=[b for p in walk(parts) for b in p['b']]
    pos={}; x=y=rh=0
    for i in sorted(range(len(boxes)),key=lambda i:-(math.ceil(boxes[i][5])+math.ceil(boxes[i][4]))):
        _,_,_,w,h,d,_=boxes[i]; bw,bh=2*(w+d),d+h
        if x+bw>W: x=0; y+=rh; rh=0
        pos[i]=(x,y); x+=bw; rh=max(rh,bh)
    H=16
    while H<y+rh: H*=2
    return pos,H
def faces(u,v,w,h,d): return dict(top=(u+d,v,w,d),bottom=(u+d+w,v,w,d),west=(u,v+d,d,h),north=(u+d,v+d,w,h),east=(u+d+w,v+d,d,h),south=(u+2*d+w,v+d,w,h))
def paint(parts,W,wrap=None):
    pos,H=layout(parts,W); img=Image.new('RGBA',(W,H)); i=0
    for p in walk(parts):
        for (_,_,_,w,h,d,m) in p['b']:
            m=wrap if m=='WRAP' else m
            for fn,(fx,fy,fw,fh) in faces(*pos[i],w,h,d).items():
                for a in range(fw):
                    for b in range(fh):
                        c=C[m]; k=random.randint(-9,9)
                        if m=='fur' and (a+random.randint(0,1))%3==0: k-=12
                        if m=='chain' and (a+b)%2: k-=28
                        if m=='horn' and b%3==0: k-=30
                        if a in(0,fw-1) or b in(0,fh-1): k-=8
                        if m=='eye': k=0
                        if m=='coat' and b>fh-3 and random.random()<.4: c=C['frost']
                        img.putpixel((fx+a,fy+b),tuple(max(0,min(255,t+k)) for t in c)+(255,))
            i+=1
    return img,pos,H
def f(v): return f'{float(v)}F'
def java(cls,parts,pos,W,H):
    out=[];n=[0];idx=[0]
    def rec(p,parent):
        v=f'p{n[0]}';n[0]+=1
        cb='CubeListBuilder.create()'
        for (x,y,z,w,h,d,m) in p['b']:
            u,vv=pos[idx[0]];idx[0]+=1
            cb+=f'\n\t\t\t.texOffs({u}, {vv}).addBox({f(x)}, {f(y)}, {f(z)}, {f(w)}, {f(h)}, {f(d)})'
        rx,ry,rz=[math.radians(a) for a in p['r']]
        out.append(f'\t\tPartDefinition {v} = {parent}.addOrReplaceChild("{p["n"]}", {cb},\n\t\t\tPartPose.offsetAndRotation({", ".join(f(a) for a in p["p"])}, {rx:.4f}F, {ry:.4f}F, {rz:.4f}F));')
        for k in p['k']: rec(k,v)
    for p in parts: rec(p,'root')
    open(f'{J}/{cls}.java','w').write(f'''package dev.krampus.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generated by gen.py: edit the model there, so the texture UVs stay in step. */
public final class {cls} {{
	public static LayerDefinition create() {{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
{chr(10).join(out)}
		return LayerDefinition.create(mesh, {W}, {H});
	}}
}}
''')
tex={}
for name,parts,W,cls in [('krampus',krampus,256,'KrampusMesh'),('elf',elf,128,'ElfMesh'),('giant_snowball',ball,128,'SnowballMesh'),('icicle',icicle,64,'IcicleMesh')]:
    img,pos,H=paint(parts,W); img.save(f'{T}/{name}.png'); java(cls,parts,pos,W,H); tex[name]=(img,pos)
for c in ['red','green','blue']:
    img,pos,H=paint(gift,128,c); img.save(f'{T}/gift_{c}.png'); tex['gift_'+c]=(img,pos)
java('GiftMesh',gift,pos,128,H)

# preview renderer (orthographic, painter's algorithm)
def mm(a,b): return [[sum(a[i][k]*b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
def mv(a,v): return [sum(a[i][k]*v[k] for k in range(3)) for i in range(3)]
def rot(ax,t):
    c,s=math.cos(t),math.sin(t); m=[[1,0,0],[0,1,0],[0,0,1]]; i,j=[(1,2),(2,0),(0,1)][ax]
    m[i][i]=c;m[j][j]=c;m[i][j]=-s;m[j][i]=s; return m
def quads(parts,img,pos):
    res=[];idx=[0]
    def rec(p,R,t):
        t=[a+b for a,b in zip(t,mv(R,p['p']))]
        rx,ry,rz=[math.radians(a) for a in p['r']]; R=mm(R,mm(rot(2,rz),mm(rot(1,ry),rot(0,rx))))
        for (x,y,z,w,h,d,m) in p['b']:
            F=faces(*pos[idx[0]],w,h,d);idx[0]+=1
            geo=dict(north=((x,y,z),(1,0,0),(0,1,0)),south=((x+w,y,z+d),(-1,0,0),(0,1,0)),west=((x,y,z+d),(0,0,-1),(0,1,0)),
                     east=((x+w,y,z),(0,0,1),(0,1,0)),top=((x,y,z+d),(1,0,0),(0,0,-1)),bottom=((x,y+h,z),(1,0,0),(0,0,1)))
            for fn,(o,du,dv) in geo.items():
                fx,fy,fw,fh=F[fn]
                for a in range(fw):
                    for b in range(fh):
                        pts=[[o[k]+du[k]*(a+i)+dv[k]*(b+j) for k in range(3)] for i,j in((0,0),(1,0),(1,1),(0,1))]
                        res.append(([[q+s for q,s in zip(mv(R,pt),t)] for pt in pts],img.getpixel((fx+a,fy+b)),dict(top=1.12,north=1,south=.8,west=.78,east=.78,bottom=.6)[fn]))
        for k in p['k']: rec(k,R,t)
    for p in parts: rec(p,[[1,0,0],[0,1,0],[0,0,1]],[0,0,0])
    return res
canvas=Image.new('RGB',(1500,800),(24,32,52)); dr=ImageDraw.Draw(canvas)
for _ in range(260): x,y=random.randrange(1500),random.randrange(800); dr.ellipse((x,y,x+3,y+3),fill=(150,170,200))
def draw(name,parts,yaw,cx,gy,s,eye=False):
    V=mm(rot(0,math.radians(12)),rot(1,math.radians(yaw))); img,pos=tex[name]; q=[]
    for pts,col,sh in quads(parts,img,pos):
        p=[mv(V,[a,b-24,c]) for a,b,c in pts]; q.append((sum(v[2] for v in p),p,col,sh))
    for _,p,col,sh in sorted(q,key=lambda e:-e[0]):
        dr.polygon([(cx+v[0]*s,gy+v[1]*s) for v in p],fill=tuple(min(255,int(c*sh)) for c in col[:3]))
draw('krampus',krampus,30,300,720,10.5); draw('krampus',krampus,-75,700,720,10.5)
draw('elf',elf,25,1030,720,9); draw('gift_red',gift,35,990,230,6); draw('gift_green',gift,35,1110,230,6); draw('gift_blue',gift,35,1230,230,6)
draw('giant_snowball',ball,35,1340,600,7); draw('icicle',icicle,20,1400,300,6)
canvas.save('preview.png')
