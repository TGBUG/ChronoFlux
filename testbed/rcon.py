import socket, struct, sys, time

class Rcon:
    def __init__(self, host='127.0.0.1', port=25575, password='chrono'):
        self.sock = socket.create_connection((host, port), timeout=10)
        self.sock.settimeout(10)
        self.req = 0
        self._send(3, password)
        rid, typ, body = self._recv()
        if typ != 2 or rid == -1:
            raise RuntimeError('auth failed: %r' % ((rid, typ, body),))

    def _send(self, typ, body):
        self.req += 1
        payload = struct.pack('<ii', self.req, typ) + body.encode('utf-8') + b'\x00\x00'
        self.sock.sendall(struct.pack('<i', len(payload)) + payload)

    def _recv(self):
        raw = self._read(4)
        (length,) = struct.unpack('<i', raw)
        data = self._read(length)
        rid, typ = struct.unpack('<ii', data[:8])
        body = data[8:-2].decode('utf-8', 'replace')
        return rid, typ, body

    def _read(self, n):
        buf = b''
        while len(buf) < n:
            chunk = self.sock.recv(n - len(buf))
            if not chunk:
                raise RuntimeError('connection closed')
            buf += chunk
        return buf

    def cmd(self, command):
        self._send(2, command)
        rid, typ, body = self._recv()
        return body

    def close(self):
        self.sock.close()

if __name__ == '__main__':
    r = Rcon()
    for c in sys.argv[1:]:
        out = r.cmd(c)
        print('>>> ' + c)
        print(out)
    r.close()
