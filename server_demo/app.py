import time
import hmac
import requests
import json
import hashlib
import os
from flask import Flask, request, jsonify

app = Flask(__name__)

# 极验配置字典
GEE_GUARD_CONFIG = {
    # Android
    "YOUR_GEEGUARD_ANDROID_ID": "YOUR_GEEGUARD_ANDROID_KEY",
    # iOS
    "YOUR_GEEGUARD_IOS_ID": "YOUR_GEEGUARD_IOS_KEY"
}

GT4_CONFIG = {
    # Android
    "YOUR_GT4_ANDROID_ID": "YOUR_GT4_ANDROID_KEY",
    # iOS
    "YOUR_GT4_IOS_ID": "YOUR_GT4_IOS_KEY"
}

DB_FILE = 'data.json'

def load_db():
    if not os.path.exists(DB_FILE):
        return {"users": {}}
    with open(DB_FILE, 'r', encoding='utf-8') as f:
        try: return json.load(f)
        except: return {"users": {}}

def save_db(data):
    with open(DB_FILE, 'w', encoding='utf-8') as f:
        json.dump(data, f, ensure_ascii=False, indent=4)

def hmac_sha256(msg, private_key):
    return hmac.new(private_key.encode(), msg.encode(), digestmod='SHA256').hexdigest()

def verify_gt4(data):
    lot_number = data.get('lot_number')
    captcha_output = data.get('captcha_output')
    pass_token = data.get('pass_token')
    gen_time = data.get('gen_time')
    captcha_id = data.get('captcha_id')
    
    # 为了兼容旧版没有传 captcha_id 的情况，默认使用 Android ID
    if not captcha_id:
        captcha_id = "YOUR_GT4_ANDROID_ID"
        
    gt4_key = GT4_CONFIG.get(captcha_id)
    if not gt4_key:
        print("未知的 captcha_id:", captcha_id)
        return False
    
    if not all([lot_number, captcha_output, pass_token, gen_time]):
        return False
        
    sign_token = hmac_sha256(lot_number, gt4_key)
    query = {
        "lot_number": lot_number,
        "captcha_output": captcha_output,
        "pass_token": pass_token,
        "gen_time": gen_time,
        "sign_token": sign_token,
        "captcha_id": captcha_id
    }
    try:
        resp = requests.post("https://gcaptcha4.geetest.com/validate", data=query, timeout=5)
        return resp.json().get('result') == 'success'
    except requests.exceptions.RequestException as e:
        print("GT4二次校验服务异常，启动离线降级模式，放行请求:", e)
        return True
    except Exception as e:
        print("GT4验证异常:", e)
        return False

def check_device_risk(gee_token, ip, username, app_id=None):
    if not gee_token:
        return None
        
    if not app_id:
        app_id = "YOUR_GEEGUARD_ANDROID_ID"
        
    private_key = GEE_GUARD_CONFIG.get(app_id)
    if not private_key:
        return {"status": "error", "msg": "未知的 app_id"}
        
    now_time = int(time.time())
    msg = app_id + str(now_time)
    query_data = {
        "app_id": app_id,
        "sign_token": hmac_sha256(msg, private_key),
        "gen_time": now_time,
        "attr": {
            "user_ip": ip,
            "op_timestamp": now_time * 1000,
            "user_id": username or "unknown",
            "user_id_type": 2
        },
        "gee_token": gee_token
    }
    try:
        resp = requests.post("https://riskct.geetest.com/g2/api/v1.1/token_query", json=query_data, timeout=5)
        return resp.json()
    except requests.exceptions.RequestException as e:
        print("设备验服务异常，启动离线降级模式，放行请求:", e)
        return {"status": "success", "data": {"risk_level": "pass"}}
    except Exception as e:
        return {"status": "error", "msg": str(e)}

@app.route('/', methods=['GET'])
def index():
    return jsonify({"status": "ok", "msg": "Geetest Demo Server is running!"})

# 保留原有的单独验证接口
@app.route('/verify', methods=['POST'])
def verify_geetoken():
    data = request.get_json(force=True, silent=True)
    if not data or 'gee_token' not in data:
        return jsonify({"status": "error", "msg": "gee_token is required or invalid json"}), 400
    app_id = data.get('app_id')
    result = check_device_risk(data['gee_token'], request.remote_addr, "test_user_id", app_id)
    return jsonify(result)

# 统一的真实场景请求处理（拦截机器+拦截高风险设备）
def process_request(data, ip, action_func):
    # 1. 拦截机器脚本：强制验证 GT4 行为验证
    if not verify_gt4(data):
        return jsonify({"status": "error", "msg": "行为验证码校验失败，拒绝机器请求"}), 400
        
    username = data.get('username')
    gee_token = data.get('gee_token')
    app_id = data.get('app_id')
    
    # 2. 拦截高风险设备：强制验证 GeeGuard 设备验
    risk_result = check_device_risk(gee_token, ip, username, app_id)
    if risk_result and risk_result.get("data", {}).get("risk_level") == "reject":
        # 设备高风险，直接阻断
        return jsonify({"status": "error", "msg": "设备高风险，拒绝操作", "risk_data": risk_result}), 403
        
    # 3. 正常业务逻辑
    return action_func(data, risk_result)

@app.route('/register', methods=['POST'])
def register():
    data = request.get_json(force=True, silent=True) or {}
    def do_register(d, risk):
        username = d.get('username')
        password = d.get('password')
        if not username or not password:
            return jsonify({"status": "error", "msg": "用户名或密码不能为空", "risk_data": risk}), 400
            
        db = load_db()
        if username in db["users"]:
            return jsonify({"status": "error", "msg": "用户名已存在", "risk_data": risk}), 400
            
        pwd_hash = hashlib.md5(password.encode()).hexdigest()
        db["users"][username] = {"password": pwd_hash, "checkin_count": 0}
        save_db(db)
        return jsonify({"status": "success", "msg": "注册成功", "risk_data": risk})
        
    return process_request(data, request.remote_addr, do_register)

@app.route('/login', methods=['POST'])
def login():
    data = request.get_json(force=True, silent=True) or {}
    def do_login(d, risk):
        username = d.get('username')
        pwd_hash = hashlib.md5((d.get('password') or "").encode()).hexdigest()
        
        db = load_db()
        user_info = db["users"].get(username)
        
        if user_info and user_info["password"] == pwd_hash:
            return jsonify({"status": "success", "msg": "登录成功", "risk_data": risk})
        else:
            return jsonify({"status": "error", "msg": "用户名或密码错误", "risk_data": risk}), 400
            
    return process_request(data, request.remote_addr, do_login)

@app.route('/checkin', methods=['POST'])
def checkin():
    data = request.get_json(force=True, silent=True) or {}
    def do_checkin(d, risk):
        username = d.get('username')
        db = load_db()
        
        if username in db["users"]:
            db["users"][username]["checkin_count"] += 1
            new_count = db["users"][username]["checkin_count"]
            save_db(db)
            return jsonify({"status": "success", "msg": f"签到成功，已签到 {new_count} 次", "risk_data": risk})
        else:
            return jsonify({"status": "error", "msg": "用户不存在，请先注册", "risk_data": risk}), 400
            
    return process_request(data, request.remote_addr, do_checkin)

if __name__ == '__main__':
    print("服务器启动，监听 0.0.0.0:28591...")
    app.run(host='0.0.0.0', port=28591)