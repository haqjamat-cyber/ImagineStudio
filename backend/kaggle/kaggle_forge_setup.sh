#!/bin/bash
git clone https://github.com/lllyasviel/stable-diffusion-webui-forge.git /kaggle/working/forge
cd /kaggle/working/forge

mkdir -p models/Stable-diffusion models/ESRGAN
wget -O models/Stable-diffusion/sdxl_base.safetensors \
  "https://huggingface.co/stabilityai/stable-diffusion-xl-base-1.0/resolve/main/sd_xl_base_1.0.safetensors"

wget -O models/ESRGAN/RealESRGAN_x4plus.pth \
  "https://github.com/xinntao/Real-ESRGAN/releases/download/v0.1.0/RealESRGAN_x4plus.pth"

wget -q https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-linux-amd64 -O cloudflared
chmod +x cloudflared

./cloudflared tunnel --url http://127.0.0.1:7860 &
python launch.py --api --cors-allow-origins="*" --listen --port 7860 --xformers
