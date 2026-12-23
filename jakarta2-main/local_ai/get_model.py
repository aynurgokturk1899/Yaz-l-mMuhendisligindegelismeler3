from pathlib import Path
import requests,hashlib
root=Path(__file__).parent/'runtime'
root.mkdir(exist_ok=True)
repo='unsloth/Qwen3-4B-Instruct-2507-GGUF'
name='Qwen3-4B-Instruct-2507-Q4_K_M.gguf'
data=requests.get('https://huggingface.co/api/models/'+repo+'?blobs=true',timeout=30).json()
entry=next(x for x in data['siblings'] if x['rfilename']==name)
digest=entry['lfs']['sha256']
print(entry['size'],digest,flush=True)
dest=root/'qwen.gguf'
tmp=root/'qwen.part'
if not dest.exists():
    with requests.get('https://huggingface.co/'+repo+'/resolve/'+data['sha']+'/'+name,stream=True,timeout=90) as res:
        res.raise_for_status()
        with tmp.open('wb') as f:
            for chunk in res.iter_content(1048576):
                f.write(chunk)
                if f.tell()%(256*1048576)==0: print(f.tell(),flush=True)
    with tmp.open('rb') as f:
        if hashlib.file_digest(f,'sha256').hexdigest()!=digest: raise ValueError('SHA256')
    tmp.rename(dest)
