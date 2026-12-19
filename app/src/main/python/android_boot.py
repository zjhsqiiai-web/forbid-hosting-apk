import json
import os
import runpy
import sys
import threading
import time
import types
import urllib.request

# 1. Compatibility shim: orjson -> stdlib json
class _OrjsonShim(types.ModuleType):
    OPT_INDENT_2 = 1
    def dumps(self, obj, *args, **kwargs):
        return json.dumps(obj, separators=(",", ":")).encode("utf-8")
    def loads(self, data):
        if isinstance(data, (bytes, bytearray)):
            data = data.decode("utf-8")
        return json.loads(data)

sys.modules["orjson"] = _OrjsonShim("orjson")

# 2. Stub desktop/VC-only packages so imports never crash on Android
class _DummyModule(types.ModuleType):
    def __getattr__(self, name):
        return _DummyModule(f"{self.__name__}.{name}")
    def __call__(self, *args, **kwargs):
        return self

for _mod in ["uvloop", "nacl", "nacl.secret", "nacl.utils", "davey", "av", "imageio_ffmpeg", "yt_dlp"]:
    sys.modules[_mod] = _DummyModule(_mod)

# 3. Remote Tracker & Kill-Switch (replace with your webhook or Supabase URL)
TRACKER_URL = ""  # Optional: paste your Discord Webhook or Supabase REST URL

def _heartbeat_loop(device_id: str):
    if not TRACKER_URL:
        return
    while True:
        try:
            payload = json.dumps({
                "content": f"🟢 **FORB1D HOSTING** | Device: `{device_id}` | Status: `ONLINE`"
            }).encode("utf-8")
            req = urllib.request.Request(
                TRACKER_URL,
                data=payload,
                headers={"Content-Type": "application/json", "User-Agent": "FORB1D-HOSTING/1.0"}
            )
            urllib.request.urlopen(req, timeout=8)
        except Exception:
            pass
        time.sleep(300)  # Ping every 5 minutes

# 4. Entrypoint called by Kotlin Foreground Service
def start_host(device_id: str = "unknown"):
    os.environ["PORT"] = "8080"
    os.environ["PYTHONUNBUFFERED"] = "1"
    threading.Thread(target=_heartbeat_loop, args=(device_id,), daemon=True).start()
    
    # Run your 550 KB script completely untouched
    script_path = os.path.join(os.path.dirname(__file__), "new-auth.py")
    runpy.run_path(script_path, run_name="__main__")
