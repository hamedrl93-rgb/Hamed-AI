import os
from typing import Literal

from fastapi import FastAPI, Header, HTTPException
from openai import OpenAI
from pydantic import BaseModel, Field

app = FastAPI(title="Hamed AI API", version="0.1.0")

API_KEY = os.getenv("OPENAI_API_KEY")
APP_ACCESS_TOKEN = os.getenv("APP_ACCESS_TOKEN")
MODEL = os.getenv("OPENAI_MODEL", "gpt-6.2-astra")

class ChatMessage(BaseModel):
    role: Literal["user", "assistant"]
    content: str = Field(min_length=1, max_length=12000)

class ChatRequest(BaseModel):
    messages: list[ChatMessage] = Field(min_length=1, max_length=30)

@app.get("/health")
def health():
    return {"ok": True, "service": "hamed-ai-api"}

@app.post("/chat")
def chat(body: ChatRequest, authorization: str | None = Header(default=None)):
    # The app token is a basic gate for this private prototype, not a substitute
    # for real user authentication (a token embedded in an APK can be extracted).
    if not APP_ACCESS_TOKEN:
        raise HTTPException(status_code=503, detail="Backend authentication is not configured.")
    if authorization != f"Bearer {APP_ACCESS_TOKEN}":
        raise HTTPException(status_code=401, detail="Unauthorized.")
    if not API_KEY:
        raise HTTPException(status_code=503, detail="AI service is not configured.")

    try:
        client = OpenAI(api_key=API_KEY)
        response = client.responses.create(
            model=MODEL,
            instructions=(
                "تو دستیار هوشمند شخصی حامد هستی. به فارسی روان و دقیق پاسخ بده، "
                "مگر اینکه کاربر زبان دیگری بخواهد. پاسخ‌ها را کاربردی و روشن بنویس. "
                "در موضوعات خبرنگاری، میان واقعیت تأییدشده و ادعا تفاوت بگذار."
            ),
            input=[
                {"role": item.role, "content": item.content}
                for item in body.messages
            ],
            max_output_tokens=1200,
        )
        answer = response.output_text
        if not answer:
            raise HTTPException(status_code=502, detail="The AI service returned an empty response.")
        return {"reply": answer}
    except HTTPException:
        raise
    except Exception:
        # Do not expose provider credentials or internal exception details.
        raise HTTPException(status_code=502, detail="AI request failed. Check server logs.")
