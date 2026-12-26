"""Reference codec and local asset declaration inventory. Not a runtime registry."""
import struct, pathlib, json, re, zipfile, argparse, collections
MAGIC=b"RBR1"
LIMIT=64*1024*1024
def encode(rows):
    rows=list(rows)
    if len(rows)>1_000_000:raise ValueError("entry limit")
    result=bytearray(MAGIC+struct.pack(">I",len(rows)))
    ids=set();keys=set()
    for id,key in rows:
        b=key.encode("utf-8")
        if not 0<=id<=0xffffffff or not 0<len(b)<=4096 or ':' not in key or any(x<32 or x==127 for x in b) or id in ids or key in keys:raise ValueError("invalid or duplicate")
        ids.add(id);keys.add(key);result.extend(struct.pack(">IH",id,len(b))+b)
        if len(result)>LIMIT:raise ValueError("snapshot too large")
    return bytes(result)
def decode(data):
    if len(data)>LIMIT or len(data)<8 or data[:4]!=MAGIC:raise ValueError("invalid header")
    n=struct.unpack_from(">I",data,4)[0]
    if n>1_000_000 or n>(len(data)-8)//7:raise ValueError("invalid count")
    off=8;rows=[]
    for _ in range(n):
        if len(data)-off<6:raise ValueError("truncated")
        id,length=struct.unpack_from(">IH",data,off);off+=6
        if not 0<length<=4096 or off+length>len(data):raise ValueError("invalid size")
        try:key=data[off:off+length].decode()
        except UnicodeError as e:raise ValueError("invalid UTF8") from e
        off+=length;rows.append((id,key))
    if off!=len(data):raise ValueError("trailing data")
    encode(rows);return dict(rows)
def scan(jars):
    result=[]
    for jar in jars:
        with zipfile.ZipFile(jar) as z:
            namespaces=collections.Counter()
            counts=collections.Counter()
            for name in z.namelist():
                m=re.fullmatch(r'assets/([a-z0-9_]+)/blockstates/([a-z0-9_/.-]+)\.json',name)
                if not m:continue
                namespaces[m[1]]+=1
                obj=json.loads(z.read(name))
                if "variants" in obj:counts["variant_files"]+=1
                if "multipart" in obj:counts["multipart_files"]+=1
                if "variants" not in obj and "multipart" not in obj:counts["other_files"]+=1
            result.append({"jar":jar.name,"blockstate_files_by_namespace":dict(namespaces),"categories":dict(counts)})
    return result
if __name__=="__main__":
    p=argparse.ArgumentParser();p.add_argument("jars",nargs="+",type=pathlib.Path);a=p.parse_args()
    print(json.dumps({"kind":"asset declaration inventory, NOT runtime state IDs","jars":scan(a.jars)},indent=2))
