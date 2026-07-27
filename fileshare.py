import os
import http.server
import socketserver

# 要共享的目录路径
DIRECTORY = "/Users/huaji/Documents/trae_projects/geetest/share"
# 挂起的端口
PORT = 8080

class Handler(http.server.SimpleHTTPRequestHandler):
    def __init__(self, *args, **kwargs):
        # 初始化时指定服务的目录
        super().__init__(*args, directory=DIRECTORY, **kwargs)

# 确保共享目录存在
if not os.path.exists(DIRECTORY):
    os.makedirs(DIRECTORY)

# 启动服务器
with socketserver.TCPServer(("", PORT), Handler) as httpd:
    print(f"服务器已启动！")
    print(f"共享目录: {DIRECTORY}")
    print(f"请在浏览器中访问: http://127.0.0.1:{PORT}")
    print(f"如果在同一局域网内，请使用 Mac 的内网 IP 访问，例如: http://192.168.x.x:{PORT}")
    
    try:
        httpd.serve_forever()
    except KeyboardInterrupt:
        print("\n服务器已停止。")