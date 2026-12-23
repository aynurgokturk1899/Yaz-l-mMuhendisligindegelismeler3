from pathlib import Path
import requests, hashlib, zipfile, io
root=Path(__file__).parent/'runtime'/'llama'
data=requests.get('https://api.github.com/repos/ggml-org/llama.cpp/releases/tags/b13385',timeout=30).json()
asset=next(x for x in data['assets'] if x['name'].endswith('win-cpu-x64.zip'))
print(asset['name'],asset['digest'],flush=True)
res=requests.get(asset['browser_download_url'],timeout=90)
res.raise_for_status()
if 'sha256:'+hashlib.sha256(res.content).hexdigest()!=asset['digest']: raise ValueError('SHA256')
zipfile.ZipFile(io.BytesIO(res.content)).extractall(root)
print(next(root.rglob('llama-server.exe')))
