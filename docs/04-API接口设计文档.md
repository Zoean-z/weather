# 天气查询系统 —— API 接口设计文档

> **文档版本**：v1.0  
> **包含内容**：1. 外部天气 Web Service 接口规范；2. 自建后端 RESTful API 规范；3. 大模型 Prompt 与输出协议  

---

## 第一部分：外部天气 Web Service 接口（和风天气 QWeather）

> **说明**：客户端通过 Retrofit 调用和风天气 REST API（开发版免费，需在 [QWeather 控制台](https://console.qweather.com) 申请 Key）。实际请求需在 Header 中携带 `X-QW-Api-Key: <YOUR_API_KEY>`（或按新旧版本要求传递 `key` 查询参数）。

### 1.1 城市搜索接口
- **用途**：用户在“添加城市”页面搜索城市名称，获取 `city_id` 与经纬度。
- **Method & URL**：`GET https://{geo_host}/geo/v2/city/lookup`
- **Query 参数**：
  - `location`（必填）：城市名或拼音，如 `北京` / `beijing`
  - `range`（可选）：国家范围，默认 `cn`
  - `number`（可选）：返回数量，默认 `10`
- **响应示例（精简）**：
```json
{
  "code": "200",
  "location": [
    {
      "name": "北京",
      "id": "101010100",
      "lat": "39.90499",
      "lon": "116.40529",
      "adm2": "北京",
      "adm1": "北京市",
      "country": "中国"
    }
  ]
}
```

### 1.2 实时天气接口
- **Method & URL**：`GET https://{api_host}/v7/weather/now`
- **Query 参数**：`location={city_id}`（如 `101010100`）
- **响应示例（精简）**：
```json
{
  "code": "200",
  "updateTime": "2026-12-09T10:10+08:00",
  "now": {
    "obsTime": "2026-12-09T10:00+08:00",
    "temp": "6",
    "feelsLike": "3",
    "icon": "100",
    "text": "晴",
    "windDir": "西北风",
    "windScale": "3",
    "humidity": "32",
    "precip": "0.0",
    "pressure": "1025",
    "vis": "20"
  }
}
```

### 1.3 未来 24 小时逐小时预报
- **Method & URL**：`GET https://{api_host}/v7/weather/24h`
- **Query 参数**：`location={city_id}`
- **核心返回字段**：`hourly[]` 数组，包含 `fxTime`、`temp`、`icon`、`text`、`humidity`、`pop`（降水概率）。

### 1.4 未来 7 天逐日预报
- **Method & URL**：`GET https://{api_host}/v7/weather/7d`
- **Query 参数**：`location={city_id}`
- **核心返回字段**：`daily[]` 数组，包含 `fxDate`、`tempMax`、`tempMin`、`iconDay`、`textDay`、`textNight`、`humidity`、`sunrise`、`sunset`、`uvIndex`。

### 1.5 实时空气质量与气象灾害预警（创新功能）
- **空气质量**：`GET https://{api_host}/v7/air/now?location={city_id}` -> 返回 `now.aqi`、`now.category`、`now.pm2p5`。
- **灾害预警**：`GET https://{api_host}/v7/warning/now?location={city_id}` -> 返回 `warning[]`（`title`、`level`、`typeName`、`text`）。

---

## 第二部分：自建后端 RESTful API 规范（FastAPI）

### 2.1 通用约定
- **Base URL**：局域网联调 `http://<电脑局域网IP>:8000/api/v1`（Android 模拟器访问本机为 `http://10.0.2.2:8000/api/v1`）
- **鉴权方式**：需要登录的接口在 Header 中携带 `Authorization: Bearer <access_token>`
- **统一响应格式**：
```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```
- **通用业务状态码**：

| code | 含义 | 说明 |
| :--- | :--- | :--- |
| `200` | 成功 | 请求正常处理 |
| `400` | 参数错误 | 字段缺失、图片格式不支持、文件超限等 |
| `401` | 未授权 | Token 缺失、无效或已过期 |
| `403` | 无权限 | 如尝试删除他人上传的实景图片 |
| `404` | 资源不存在 | 城市实景图片不存在 |
| `500` | 服务器内部错误 | 服务端异常 |

---

### 2.2 用户认证模块（`/api/v1/auth`）

#### 1) 用户注册
- **Endpoint**：`POST /api/v1/auth/register`
- **Request Body (`application/json`)**：
```json
{
  "username": "zhangsan",
  "password": "Password123",
  "nickname": "爱拍天空的小张"
}
```
- **Response**：
```json
{
  "code": 200,
  "message": "注册成功",
  "data": {
    "user_id": 1,
    "username": "zhangsan",
    "nickname": "爱拍天空的小张",
    "access_token": "eyJhbGciOiJIUzI1NiIs..."
  }
}
```

#### 2) 用户登录
- **Endpoint**：`POST /api/v1/auth/login`
- **Request Body**：`{ "username": "zhangsan", "password": "Password123" }`
- **Response**：同注册接口，返回用户信息与 JWT `access_token`。

---

### 2.3 城市实景图片共享模块（`/api/v1/photos`）

#### 1) 上传城市实景图片（需鉴权）
- **Endpoint**：`POST /api/v1/photos/upload`
- **Content-Type**：`multipart/form-data`
- **Form Fields**：
  - `file`（必填）：图片文件（支持 `.jpg` / `.jpeg` / `.png` / `.webp`，最大 5MB）
  - `city_id`（必填）：城市 ID，如 `101010100`
  - `city_name`（必填）：城市名称，如 `北京`
  - `description`（可选）：实景文字描述，不超过 140 字
  - `weather_tag`（可选）：天气标签，如 `晴`、`小雨`
  - `temp_snapshot`（可选）：拍摄时温度，如 `6℃`
- **Response**：
```json
{
  "code": 200,
  "message": "上传成功",
  "data": {
    "id": 102,
    "city_id": "101010100",
    "city_name": "北京",
    "image_url": "/uploads/20261209_a1b2c3d4.jpg",
    "description": "操场蓝天白云，风有点大！",
    "weather_tag": "晴",
    "temp_snapshot": "6℃",
    "author_nickname": "爱拍天空的小张",
    "like_count": 0,
    "is_liked": false,
    "created_at": 1796782500000
  }
}
```

#### 2) 查询某城市的实景图片列表（免鉴权，携带 Token 时可返回 `is_liked`）
- **Endpoint**：`GET /api/v1/photos`
- **Query 参数**：
  - `city_id`（必填）：目标城市 ID
  - `page`（可选，默认 `1`）：页码
  - `page_size`（可选，默认 `20`，最大 `50`）：每页条数
- **Response**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 12,
    "page": 1,
    "page_size": 20,
    "items": [
      {
        "id": 102,
        "city_id": "101010100",
        "city_name": "北京",
        "image_url": "/uploads/20261209_a1b2c3d4.jpg",
        "description": "操场蓝天白云，风有点大！",
        "weather_tag": "晴",
        "temp_snapshot": "6℃",
        "author_id": 1,
        "author_nickname": "爱拍天空的小张",
        "like_count": 5,
        "is_liked": true,
        "created_at": 1796782500000
      }
    ]
  }
}
```

#### 3) 点赞 / 取消点赞实景图片（需鉴权）
- **Endpoint**：`POST /api/v1/photos/{photo_id}/like`
- **Response**：`{ "code": 200, "message": "ok", "data": { "photo_id": 102, "is_liked": true, "like_count": 6 } }`

#### 4) 删除自己发布的实景图片（需鉴权）
- **Endpoint**：`DELETE /api/v1/photos/{photo_id}`
- **Response**：`{ "code": 200, "message": "删除成功", "data": null }`

---

### 2.4 大语言模型智能生活建议模块（`/api/v1/ai`）

#### 获取天气智能生活建议
- **Endpoint**：`POST /api/v1/ai/advice`
- **Request Body (`application/json`)**：
```json
{
  "city_name": "北京",
  "temp": "6",
  "feels_like": "3",
  "weather_text": "晴",
  "humidity": "32",
  "wind_dir": "西北风",
  "wind_scale": "3",
  "aqi_category": "优",
  "today_max": "8",
  "today_min": "-3",
  "tomorrow_summary": "多云，-2℃~7℃",
  "preference": "大学生日常通勤，怕冷"
}
```
- **Response**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "dressing": "当前气温6℃但体感仅3℃且有3级西北风，建议穿加绒卫衣搭配防风羽绒服，早晚零下需戴围巾。",
    "travel": "今日天气晴朗、能见度极佳且无降水，适合步行或骑行通勤，注意防风保暖。",
    "sport": "空气质量优，午后气温较高时适合进行30分钟慢跑或快走，运动前充分热身。",
    "summary": "晴冷有风温差大，防风保暖别着凉！",
    "model_name": "deepseek-chat",
    "is_fallback": false
  }
}
```

---

## 第三部分：大语言模型 Prompt 规范与降级策略

### 3.1 System Prompt 模板（服务端封装）
```text
你是一位专业、亲切的气象生活助手。请根据用户提供的实时天气、温差、风力、湿度、空气质量及个人偏好，给出实用、简明、有温度的生活建议。
要求：
1. 必须严格返回合法的 JSON 对象，不要包含任何 Markdown 代码块标记或多余解释。
2. JSON 字段固定为：dressing（穿衣建议，40~70字）、travel（出行建议，30~60字）、sport（运动建议，30~60字）、summary（一句话贴心提示，20字以内）。
```

### 3.2 容错与降级机制
当外部大模型 API 出现超时（> 12s）、额度不足或网络异常时，后端自动切换至**基于气象规则的本地建议生成器**，仍返回完全相同结构的 JSON（并标记 `"is_fallback": true`, `"model_name": "local_rule_engine"`），确保客户端 UI 展示稳定、答辩演示零崩溃。
