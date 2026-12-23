import requests, pathlib
root = pathlib.Path(__file__).parent / "base"
root.mkdir(exist_ok=True)
url = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct/"
rev = requests.get(url+"raw/main/config.json",timeout=30).headers.get("x-repo-commit","main")
for name in ["config.json","tokenizer_config.json","tokenizer.json","generation_config.json","vocab.json","merges.txt","model.safetensors"]:
    dest=root/name
    if dest.exists(): continue
    print(name,flush=True)
    with requests.get(url+"resolve/"+rev+"/"+name,stream=True,timeout=90) as r:
        r.raise_for_status()
        with dest.with_suffix(".tmp").open("wb") as f:
            for chunk in r.iter_content(1048576): f.write(chunk)
        f.close()
        dest.with_suffix(".tmp").replace(dest)
