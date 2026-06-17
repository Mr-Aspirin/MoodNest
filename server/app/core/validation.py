"""将 Pydantic RequestValidationError 的英文校验消息翻译为中文。"""

from fastapi import Request
from fastapi.responses import JSONResponse

# ── 字段名中文映射 ──────────────────────────────────────────────
FIELD_NAMES_ZH: dict[str, str] = {
    "email": "邮箱",
    "password": "密码",
    "display_name": "昵称",
    "content": "内容",
    "mood_score": "心情评分",
    "emotion_tags": "情绪标签",
    "hour": "小时",
    "minute": "分钟",
    "label": "标签",
    "summary": "摘要",
}

AUTH_REQUIRED_MESSAGES: dict[str, str] = {
    "email": "请输入邮箱地址。",
    "password": "请输入密码。",
    "display_name": "请输入昵称。",
}

# ── 校验错误类型 → 中文模板 ────────────────────────────────────
_ERROR_TEMPLATES: dict[str, str] = {
    "missing": "{field}为必填项。",
    "string_too_short": "{field}至少需要 {min_length} 个字符。",
    "string_too_long": "{field}最多不能超过 {max_length} 个字符。",
    "too_short": "{field}至少需要 {min_length} 项。",
    "too_long": "{field}最多不能超过 {max_length} 项。",
    "int_greater_than": "{field}必须大于 {gt}。",
    "int_less_than": "{field}必须小于 {lt}。",
    "greater_than": "{field}必须大于 {gt}。",
    "less_than": "{field}必须小于 {lt}。",
    "value_error": "{field}格式不正确。",
    "url_parsing": "{field}格式不正确。",
}


def _translate_error(err: dict) -> str:
    """将单条 Pydantic 校验错误翻译为中文。"""
    err_type = err.get("type", "")
    ctx = err.get("ctx", {})

    # 从 loc 中提取字段名（取最后一个路径段）
    loc = err.get("loc", [])
    field_key = str(loc[-1]) if loc else ""
    field_name = FIELD_NAMES_ZH.get(field_key, field_key or "输入")

    if err_type == "missing" and field_key in AUTH_REQUIRED_MESSAGES:
        return AUTH_REQUIRED_MESSAGES[field_key]

    # 邮箱格式特殊处理
    msg_en = err.get("msg", "")
    if field_key == "email" and err_type in ("value_error", "url_parsing"):
        if any("一" <= c <= "鿿" for c in msg_en):
            return msg_en
        return "请输入正确的邮箱地址。"

    template = _ERROR_TEMPLATES.get(err_type)
    if template:
        return template.format(field=field_name, **ctx)

    # 兜底：如果原消息已经是中文则直接用，否则返回通用提示
    if msg_en and any("一" <= c <= "鿿" for c in msg_en):
        return msg_en
    return f"{field_name}格式不正确。"


async def validation_exception_handler(_request: Request, exc) -> JSONResponse:
    """FastAPI 异常处理器：将 422 校验错误翻译为中文后返回。"""
    errors = exc.errors() if hasattr(exc, "errors") else []
    detail = [_translate_error(e) for e in errors]
    # 多条错误取第一条展示（客户端通常一次只显示一条）
    message = detail[0] if detail else "请求参数不正确。"
    return JSONResponse(
        status_code=422,
        content={"detail": message},
    )
