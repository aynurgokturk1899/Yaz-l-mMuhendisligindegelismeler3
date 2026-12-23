from http.server import BaseHTTPRequestHandler, HTTPServer as BaseServer
import socket
import sys
import json
from offline_chat import answer_question, start



class HTTPServer(BaseServer):
    allow_reuse_address = False

    def server_bind(self):
        if hasattr(socket, "SO_EXCLUSIVEADDRUSE"):
            self.socket.setsockopt(socket.SOL_SOCKET, socket.SO_EXCLUSIVEADDRUSE, 1)
        super().server_bind()


class Handler(BaseHTTPRequestHandler):
    def setup(self):
        super().setup()
        self.connection.settimeout(5)

    def log_message(self, *args):
        pass

    def do_POST(self):
        if self.path != "/ask" or self.headers.get("Host") != "127.0.0.1:8765":
            return self.send_error(404)
        if self.headers.get("X-Local-Chat") != "1":
            return self.send_error(403)
        try:
            size = int(self.headers.get("Content-Length", "0"))
            if not 0 < size <= 32768:
                return self.send_error(413)
            question = self.rfile.read(size).decode("utf-8").strip()
            history = []
            notes = ""
            if self.headers.get_content_type() == "application/json":
                payload = json.loads(question)
                if not isinstance(payload, dict) or not isinstance(payload.get("question"), str):
                    return self.send_error(400)
                question = payload["question"].strip()
                history = payload.get("history", [])
                notes = payload.get("notes", "")
                if not isinstance(notes, str) or len(notes) > 600:
                    return self.send_error(400)
                if (not isinstance(history, list) or len(history)>3 or
                    any(not isinstance(pair,list) or len(pair)!=2 or
                        any(not isinstance(t,str) for t in pair) for pair in history)):
                    return self.send_error(400)
            if not question or len(question) > 300:
                return self.send_error(400)
        except ValueError:
            return self.send_error(400)
        try:
            answer = answer_question(question, history, notes).encode("utf-8")
        except Exception:
            return self.send_error(500)
        self.send_response(200)
        self.send_header("Content-Type", "text/plain; charset=utf-8")
        self.send_header("Content-Length", str(len(answer)))
        self.end_headers()
        self.wfile.write(answer)


if __name__ == "__main__":
    with HTTPServer(("127.0.0.1", 8765), Handler) as server:
        start()
        print("Yerel model hazır. Bu pencereyi açık tutun. Kapatmak için Ctrl+C.", flush=True)
        try:
            if "--once" in sys.argv:
                server.timeout = 180
                server.handle_request()
            else:
                server.serve_forever()
        except KeyboardInterrupt:
            pass
