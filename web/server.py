"""Локальный учебный сайт. Запуск из терминала — python3 server.py."""
import json
import os
import sqlite3
import sys
import webbrowser
from pathlib import Path
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from accounts import authenticate

ROOT = Path(__file__).resolve().parent
DATABASE = Path(os.environ.get("LOCALAPPDATA", Path.home() / "Library" / "Application Support" if sys.platform == "darwin" else Path.home() / ".local" / "share")) / "Orbita-Web" / "orbita.db"


class Site(SimpleHTTPRequestHandler):
    def __init__(self, *args):
        super().__init__(*args, directory=str(ROOT / "static"))

    def end_headers(self):
        self.send_header("Cache-Control", "no-store")
        self.send_header("X-Frame-Options", "DENY")
        super().end_headers()

    def do_POST(self):
        host = f"127.0.0.1:{self.server.server_port}"
        if (self.headers.get("Host") != host or self.headers.get("Origin") != "http://" + host
                or self.headers.get_content_type() != "application/json"):
            return self.send_error(403)
        if self.path not in ("/register", "/login"):
            return self.send_error(404)
        try:
            size = int(self.headers.get("Content-Length", "0"))
            if not 0 < size <= 16384:
                return self.send_error(413)
            data = json.loads(self.rfile.read(size))
            if not isinstance(data, dict) or not all(isinstance(v, str) and len(v) <= 254 for v in data.values()):
                return self.send_error(400)
            data = {k: v if k in ("password", "repeat") else v.strip() for k,v in data.items()}
            user, errors = authenticate(DATABASE, data, self.path == "/register")
        except (ValueError, RecursionError):
            return self.send_error(400)
        except (sqlite3.Error, OSError):
            return self.send_error(500)
        body = json.dumps({"name": user.get("name"), "errors": errors}).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)


if __name__ == "__main__":
    with ThreadingHTTPServer(("127.0.0.1", 0), Site) as server:
        url = f"http://127.0.0.1:{server.server_port}/"
        print(url, flush=True)
        if "--no-browser" not in sys.argv:
            webbrowser.open(url)
        try:
            server.serve_forever()
        except KeyboardInterrupt:
            pass
